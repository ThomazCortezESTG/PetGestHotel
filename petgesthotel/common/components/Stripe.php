<?php

declare(strict_types=1);

namespace common\components;

use common\models\Booking;
use common\models\Fatura;
use Yii;

/**
 * Pagamento online com o Stripe Checkout (página de pagamento alojada pelo Stripe).
 *
 * Fluxo:
 *  1. criarSessao(): o site pede ao Stripe uma sessão de pagamento com o preço da reserva e guarda o id
 *     na reserva (booking.stripe_session_id). O cliente é redirecionado para a página do Stripe.
 *  2. O cliente paga no Stripe (o site nunca vê os dados do cartão) e volta ao success_url.
 *  3. sincronizar(): o site pergunta ao Stripe se a sessão foi mesmo paga, confirma que é desta reserva
 *     e deste valor, e só então emite a fatura. Não se confia no regresso ao site (qualquer pessoa pode
 *     abrir o success_url), só na resposta da API do Stripe.
 *
 * Não usa webhooks (no WAMP/localhost o Stripe não consegue chamar o nosso servidor): se o cliente fechar
 * o separador antes de voltar, o pagamento é confirmado da próxima vez que a reserva for aberta.
 *
 * Fala com a API REST do Stripe por cURL (2 pedidos: criar e consultar sessões), sem SDK.
 *
 * Configuração em common/config/params-local.php (fora do git):
 *   'stripe.secretKey' => 'sk_test_...',
 */
class Stripe
{
    private const API = 'https://api.stripe.com/v1/';

    public static function configurado(): bool
    {
        return self::chave() !== '';
    }

    private static function chave(): string
    {
        return trim((string) (Yii::$app->params['stripe.secretKey'] ?? ''));
    }

    /** Valor em cêntimos, como o Stripe usa (93,00 € => 9300). */
    public static function centimos($valor): int
    {
        return (int) round((float) $valor * 100);
    }

    /**
     * URL de pagamento para a reserva: reaproveita a sessão aberta (mesmo valor) ou cria uma nova.
     *
     * @param string $sucesso URL de regresso depois de pagar; o Stripe troca {CHECKOUT_SESSION_ID} pelo id
     * @param string $cancelar URL se o cliente desistir
     * @throws \RuntimeException se o Stripe não responder ou recusar o pedido
     */
    public static function urlPagamento(Booking $booking, string $sucesso, string $cancelar): string
    {
        if ($booking->stripe_session_id) {
            $s = self::pedido('GET', 'checkout/sessions/' . rawurlencode($booking->stripe_session_id));
            if (($s['status'] ?? '') === 'open' && (int) ($s['amount_total'] ?? 0) === self::centimos($booking->preco)) {
                return (string) $s['url'];
            }
        }

        $fmt = Yii::$app->formatter;
        $nomes = array_map(static fn ($a) => $a->nome, $booking->animais);
        $s = self::pedido('POST', 'checkout/sessions', [
            'mode' => 'payment',
            'locale' => 'pt',
            'client_reference_id' => (string) $booking->id,
            'customer_email' => $booking->user->email,
            'metadata' => ['booking_id' => (string) $booking->id],
            'line_items' => [[
                'quantity' => 1,
                'price_data' => [
                    'currency' => 'eur',
                    'unit_amount' => self::centimos($booking->preco),
                    'product_data' => [
                        'name' => 'Estadia' . ($nomes ? ' de ' . implode(', ', $nomes) : '') . ' · Reserva #' . $booking->id,
                        'description' => $fmt->asDate($booking->datainicio, 'd MMM') . ' a ' . $fmt->asDate($booking->datafim, 'd MMM yyyy')
                            . ' · ' . $booking->noites . ($booking->noites === 1 ? ' noite' : ' noites'),
                    ],
                ],
            ]],
            'success_url' => $sucesso,
            'cancel_url' => $cancelar,
        ]);

        $booking->stripe_session_id = (string) $s['id'];
        $booking->save(false, ['stripe_session_id']);
        return (string) $s['url'];
    }

    /**
     * Se a última sessão de pagamento da reserva foi paga, emite a fatura (só uma vez).
     *
     * @return Fatura|string|null a fatura emitida, uma mensagem de erro, ou null se não há nada pago
     */
    public static function sincronizar(Booking $booking): Fatura|string|null
    {
        if ($booking->fatura !== null || !$booking->stripe_session_id || !self::configurado()) {
            return null;
        }
        try {
            $s = self::pedido('GET', 'checkout/sessions/' . rawurlencode($booking->stripe_session_id));
        } catch (\RuntimeException $e) {
            Yii::warning('Stripe: ' . $e->getMessage(), __METHOD__);
            return null;
        }
        if (($s['payment_status'] ?? '') !== 'paid') {
            return null;
        }
        // a sessão tem de ser desta reserva e do valor certo
        if (($s['client_reference_id'] ?? '') !== (string) $booking->id
            || strtolower((string) ($s['currency'] ?? '')) !== 'eur'
            || (int) ($s['amount_total'] ?? 0) !== self::centimos($booking->preco)) {
            Yii::error('Stripe: sessão ' . $booking->stripe_session_id . ' não corresponde à reserva #' . $booking->id, __METHOD__);
            return 'O pagamento recebido não corresponde a esta reserva. Contacte o hotel.';
        }
        $referencia = is_string($s['payment_intent'] ?? null) ? $s['payment_intent'] : (string) $s['id'];
        return Fatura::emitir($booking, Fatura::METODO_STRIPE, null, $referencia);
    }

    /**
     * Pedido à API do Stripe. Devolve o JSON da resposta como array.
     *
     * @throws \RuntimeException
     */
    private static function pedido(string $metodo, string $caminho, array $dados = []): array
    {
        if (!self::configurado()) {
            throw new \RuntimeException('O pagamento online não está configurado (stripe.secretKey).');
        }
        $c = curl_init(self::API . $caminho);
        $opcoes = [
            CURLOPT_RETURNTRANSFER => true,
            CURLOPT_HTTPHEADER => ['Authorization: Bearer ' . self::chave()],
            CURLOPT_CONNECTTIMEOUT => 10,
            CURLOPT_TIMEOUT => 30,
        ];
        if ($metodo === 'POST') {
            $opcoes[CURLOPT_POST] = true;
            // o Stripe recebe formulários: line_items[0][price_data][currency]=eur ...
            $opcoes[CURLOPT_POSTFIELDS] = http_build_query($dados);
        }
        // O PHP do WAMP não traz certificados de CA: usa os do Windows (num servidor Linux usa os do sistema)
        if (PHP_OS_FAMILY === 'Windows' && ini_get('curl.cainfo') === '' && defined('CURLSSLOPT_NATIVE_CA')) {
            $opcoes[CURLOPT_SSL_OPTIONS] = CURLSSLOPT_NATIVE_CA;
        }
        curl_setopt_array($c, $opcoes);
        $corpo = curl_exec($c);
        $codigo = (int) curl_getinfo($c, CURLINFO_HTTP_CODE);
        $erro = curl_error($c);
        curl_close($c);

        if ($corpo === false) {
            throw new \RuntimeException('Sem ligação ao Stripe: ' . $erro);
        }
        $json = json_decode((string) $corpo, true);
        if ($codigo >= 400 || !is_array($json)) {
            throw new \RuntimeException('Stripe (' . $codigo . '): ' . ($json['error']['message'] ?? 'resposta inválida'));
        }
        return $json;
    }
}
