<?php

declare(strict_types=1);

namespace common\models;

use Yii;
use yii\db\ActiveRecord;
use yii\db\IntegrityException;

/**
 * Fatura-recibo de uma reserva (uma por reserva). Emite-se com Fatura::emitir() quando a reserva é paga.
 *
 * Tudo o que aparece na fatura é copiado no momento da emissão (dados do cliente, descrições e preços das
 * linhas). A fatura não se altera depois de emitida: não há update nem delete no site.
 *
 * Os preços do hotel já incluem IVA: o subtotal (base) e o IVA calculam-se a partir do total.
 *
 * Nota: é um documento de demonstração. Uma fatura com valor fiscal em Portugal exige software
 * certificado pela AT (assinatura, ATCUD, código QR), por isso o documento diz "sem valor fiscal".
 *
 * @property int $id
 * @property string $serie
 * @property int $ano
 * @property int $numero
 * @property int $id_booking
 * @property int $id_user
 * @property string $data_emissao
 * @property string $cliente_nome
 * @property string|null $cliente_email
 * @property string|null $cliente_nif
 * @property string|null $cliente_morada
 * @property string $subtotal
 * @property string $taxa_iva
 * @property string $valor_iva
 * @property string $total
 * @property string $metodo_pagamento
 * @property string|null $referencia_pagamento
 * @property int|null $emitida_por
 *
 * @property Booking $booking
 * @property User $user
 * @property User|null $emissor
 * @property FaturaLinha[] $linhas
 * @property-read string $numeroCompleto
 */
class Fatura extends ActiveRecord
{
    public const SERIE = 'FR';

    // pagamentos registados no hotel (o Stripe acrescenta-se depois como mais um método)
    public const METODO_NUMERARIO = 'numerario';
    public const METODO_MULTIBANCO = 'multibanco';
    public const METODO_MBWAY = 'mbway';
    public const METODO_TRANSFERENCIA = 'transferencia';
    // pagamento online pelo cliente (common\components\Stripe); não aparece na lista do back-office
    public const METODO_STRIPE = 'stripe';

    public static function tableName(): string
    {
        return '{{%fatura}}';
    }

    /** Métodos de pagamento e o texto que aparece na fatura. */
    public static function metodos(): array
    {
        return [
            self::METODO_MULTIBANCO => 'Cartão (terminal Multibanco)',
            self::METODO_MBWAY => 'MB WAY',
            self::METODO_NUMERARIO => 'Numerário',
            self::METODO_TRANSFERENCIA => 'Transferência bancária',
        ];
    }

    public function getMetodoLabel(): string
    {
        if ($this->metodo_pagamento === self::METODO_STRIPE) {
            // o Checkout pode oferecer cartão, MB WAY, etc. (definido no painel do Stripe)
            return 'Pagamento online (Stripe)';
        }
        return self::metodos()[$this->metodo_pagamento] ?? (string) $this->metodo_pagamento;
    }

    /** "FR 2026/12" */
    public function getNumeroCompleto(): string
    {
        return $this->serie . ' ' . $this->ano . '/' . $this->numero;
    }

    public function getBooking()
    {
        return $this->hasOne(Booking::class, ['id' => 'id_booking']);
    }

    public function getUser()
    {
        return $this->hasOne(User::class, ['id' => 'id_user']);
    }

    public function getEmissor()
    {
        return $this->hasOne(User::class, ['id' => 'emitida_por']);
    }

    public function getLinhas()
    {
        return $this->hasMany(FaturaLinha::class, ['id_fatura' => 'id'])->orderBy(['id' => SORT_ASC]);
    }

    /** Taxa de IVA (%) aplicada às faturas novas (parâmetro "fatura.taxaIva"). */
    public static function taxaIva(): float
    {
        return (float) (Yii::$app->params['fatura.taxaIva'] ?? 23);
    }

    /**
     * Linhas da fatura a partir da reserva: o alojamento de cada animal (preço do quarto × noites)
     * e os serviços extra. Os mesmos cálculos de Booking::calcularPreco().
     *
     * @return array[] [['descricao' => ..., 'quantidade' => ..., 'preco_unitario' => ..., 'total' => ...], ...]
     */
    public static function linhasDaReserva(Booking $booking): array
    {
        $fmt = Yii::$app->formatter;
        $linhas = [];
        foreach ($booking->bookingAnimalQuartos as $l) {
            $l->populateRelation('booking', $booking);
            $nome = $l->animal->nome ?? 'Animal';
            $noites = $l->getNoites();
            $preco = round((float) ($l->quarto->preco ?? 0), 2);
            $linhas[] = [
                'descricao' => 'Alojamento ' . $nome . ' · Quarto ' . ucfirst((string) ($l->quarto->categoria ?? ''))
                    . ' (' . $fmt->asDate($l->getEntrada(), 'dd/MM/yyyy') . ' a ' . $fmt->asDate($l->getSaida(), 'dd/MM/yyyy') . ')',
                'quantidade' => $noites,
                'preco_unitario' => $preco,
                'total' => round($preco * $noites, 2),
            ];
            foreach ($l->servicos as $s) {
                $p = round((float) $s->preco, 2);
                $linhas[] = [
                    'descricao' => $s->nome . ' · ' . $nome,
                    'quantidade' => 1,
                    'preco_unitario' => $p,
                    'total' => $p,
                ];
            }
        }
        return $linhas;
    }

    /**
     * Emite a fatura-recibo de uma reserva paga.
     *
     * @param string $metodo uma das constantes METODO_*
     * @param int|null $emitidaPor colaborador que registou o pagamento (null = pagamento online)
     * @param string|null $referencia referência do pagamento (ex.: id da sessão do Stripe)
     * @return self|string a fatura, ou a mensagem de erro para mostrar
     */
    public static function emitir(Booking $booking, string $metodo, ?int $emitidaPor = null, ?string $referencia = null): self|string
    {
        if (!$booking->podeSerPaga()) {
            return $booking->fatura !== null
                ? 'Esta reserva já está paga (fatura ' . $booking->fatura->numeroCompleto . ').'
                : 'Uma reserva ' . mb_strtolower($booking->getStatusLabel()) . ' não pode ser paga.';
        }

        $linhas = self::linhasDaReserva($booking);
        if ($linhas === []) {
            return 'A reserva não tem animais nem quartos para faturar.';
        }
        // fatura-se o preço da reserva: se os preços dos quartos ou serviços mudaram depois do pedido,
        // uma linha de acerto faz bater certo com o valor que o cliente viu ao reservar
        $total = round(array_sum(array_column($linhas, 'total')), 2);
        if ($booking->preco !== null && abs((float) $booking->preco - $total) >= 0.01) {
            $acerto = round((float) $booking->preco - $total, 2);
            $linhas[] = ['descricao' => 'Acerto ao preço da reserva', 'quantidade' => 1, 'preco_unitario' => $acerto, 'total' => $acerto];
            $total = round((float) $booking->preco, 2);
        }
        $taxa = self::taxaIva();
        $subtotal = round($total / (1 + $taxa / 100), 2);

        $cliente = $booking->user;
        $perfil = $cliente->userProfile;

        $db = self::getDb();
        $tx = $db->beginTransaction();
        try {
            $ano = (int) date('Y');
            // FOR UPDATE: dois pagamentos ao mesmo tempo não ficam com o mesmo número
            $ultimo = (int) $db->createCommand(
                'SELECT COALESCE(MAX(numero), 0) FROM ' . self::tableName() . ' WHERE serie = :s AND ano = :a FOR UPDATE',
                [':s' => self::SERIE, ':a' => $ano]
            )->queryScalar();

            $f = new self([
                'serie' => self::SERIE,
                'ano' => $ano,
                'numero' => $ultimo + 1,
                'id_booking' => $booking->id,
                'id_user' => $booking->id_user,
                'data_emissao' => date('Y-m-d H:i:s'),
                'cliente_nome' => trim((string) ($perfil->nome ?? '')) ?: (string) $cliente->username,
                'cliente_email' => $cliente->email,
                'cliente_nif' => trim((string) ($perfil->n_contribuinte ?? '')) ?: null,
                'cliente_morada' => trim((string) ($perfil->morada ?? '')) ?: null,
                'subtotal' => $subtotal,
                'taxa_iva' => $taxa,
                'valor_iva' => round($total - $subtotal, 2),
                'total' => $total,
                'metodo_pagamento' => $metodo,
                'referencia_pagamento' => $referencia,
                'emitida_por' => $emitidaPor,
            ]);
            if (!$f->save()) {
                $tx->rollBack();
                $erros = $f->getFirstErrors();
                return reset($erros) ?: 'Não foi possível emitir a fatura.';
            }
            foreach ($linhas as $l) {
                (new FaturaLinha($l + ['id_fatura' => $f->id]))->save(false);
            }
            $tx->commit();
        } catch (IntegrityException $e) {
            // índice único em id_booking: alguém pagou esta reserva entretanto
            $tx->rollBack();
            return 'Esta reserva já foi paga.';
        } catch (\Throwable $e) {
            $tx->rollBack();
            throw $e;
        }

        $booking->populateRelation('fatura', $f);
        Notificacao::pagamentoRecebido($f);
        return $f;
    }

    public function rules(): array
    {
        return [
            [['serie', 'ano', 'numero', 'id_booking', 'id_user', 'data_emissao', 'cliente_nome', 'subtotal', 'taxa_iva', 'valor_iva', 'total', 'metodo_pagamento'], 'required'],
            [['ano', 'numero', 'id_booking', 'id_user', 'emitida_por'], 'integer'],
            [['subtotal', 'taxa_iva', 'valor_iva', 'total'], 'number'],
            [['metodo_pagamento'], 'in', 'range' => array_merge(array_keys(self::metodos()), [self::METODO_STRIPE])],
            [['cliente_nome', 'cliente_email', 'cliente_morada', 'referencia_pagamento'], 'string', 'max' => 255],
            [['cliente_nif'], 'string', 'max' => 20],
            [['id_booking'], 'unique', 'message' => 'Esta reserva já foi paga.'],
        ];
    }

    public function attributeLabels(): array
    {
        return [
            'numero' => 'Número',
            'data_emissao' => 'Data',
            'cliente_nome' => 'Cliente',
            'cliente_nif' => 'NIF',
            'total' => 'Total',
            'metodo_pagamento' => 'Pagamento',
        ];
    }
}
