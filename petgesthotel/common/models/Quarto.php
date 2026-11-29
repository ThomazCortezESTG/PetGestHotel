<?php

namespace common\models;

use Yii;

/**
 * This is the model class for table "quarto".
 *
 * @property int $id
 * @property string $categoria
 * @property int $capacidade
 * @property string|null $tier
 * @property float $preco
 *
 * @property BookingAnimalQuarto[] $bookingAnimalQuartos
 */
class Quarto extends \yii\db\ActiveRecord
{


    /**
     * {@inheritdoc}
     */
    public static function tableName()
    {
        return 'quarto';
    }

    /**
     * {@inheritdoc}
     */
    public function rules()
    {
        return [
            [['tier'], 'default', 'value' => null],
            [['preco'], 'default', 'value' => 0.00],
            [['categoria', 'capacidade'], 'required'],
            [['capacidade'], 'integer'],
            [['preco'], 'number'],
            [['categoria', 'tier'], 'string', 'max' => 50],
        ];
    }

    /**
     * {@inheritdoc}
     */
    public function attributeLabels()
    {
        return [
            'id' => 'ID',
            'categoria' => 'Categoria',
            'capacidade' => 'Capacidade',
            'tier' => 'Tier',
            'preco' => 'Preco',
        ];
    }

    /**
     * Gets query for [[BookingAnimalQuartos]].
     *
     * @return \yii\db\ActiveQuery
     */
    public function getBookingAnimalQuartos()
    {
        return $this->hasMany(BookingAnimalQuarto::class, ['id_quarto' => 'id']);
    }

    /**
     * Estados que ocupam lugar. Os pedidos pendentes não contam (o hotel ainda pode recusar);
     * a capacidade volta a ser verificada quando o hotel aceita (Booking::confirmar).
     */
    public const ESTADOS_OCUPAM = [Booking::STATUS_CONFIRMADA, Booking::STATUS_EM_CURSO];

    /**
     * Lugares ocupados por noite: [id_quarto => ['AAAA-MM-DD' => n]], só para as noites de [$entrada, $saida[.
     * Cada animal ocupa um lugar nas noites da sua estadia (datas próprias ou as da reserva); a noite da saída fica livre.
     *
     * @param int|null $ignorar reserva que não conta (a própria, ao alterar ou aceitar)
     */
    public static function ocupacaoPorNoite(string $entrada, string $saida, ?int $ignorar = null): array
    {
        $linhas = (new \yii\db\Query())
            ->select([
                'baq.id_quarto',
                'entrada' => 'COALESCE(baq.datainicio, b.datainicio)',
                'saida' => 'COALESCE(baq.datafim, b.datafim)',
            ])
            ->from(['baq' => BookingAnimalQuarto::tableName()])
            ->innerJoin(['b' => Booking::tableName()], 'b.id = baq.id_booking')
            ->where(['b.status' => self::ESTADOS_OCUPAM])
            ->andWhere('COALESCE(baq.datainicio, b.datainicio) < :saida AND COALESCE(baq.datafim, b.datafim) > :entrada', [
                ':entrada' => $entrada,
                ':saida' => $saida,
            ])
            ->andFilterWhere(['<>', 'b.id', $ignorar])
            ->all();

        $ocupacao = [];
        foreach ($linhas as $l) {
            foreach (self::noites(max($l['entrada'], $entrada), min($l['saida'], $saida)) as $noite) {
                $ocupacao[(int) $l['id_quarto']][$noite] = ($ocupacao[(int) $l['id_quarto']][$noite] ?? 0) + 1;
            }
        }
        return $ocupacao;
    }

    /**
     * Lugares livres em TODAS as noites do intervalo (o mínimo), por quarto: [id_quarto => n].
     */
    public static function lugaresLivres(string $entrada, string $saida, ?int $ignorar = null): array
    {
        $ocupacao = self::ocupacaoPorNoite($entrada, $saida, $ignorar);
        $livres = [];
        foreach (self::find()->all() as $q) {
            $noites = $ocupacao[(int) $q->id] ?? [];
            $max = $noites === [] ? 0 : max($noites);
            $livres[(int) $q->id] = max(0, (int) $q->capacidade - $max);
        }
        return $livres;
    }

    /**
     * Verifica se há lugar para um conjunto de estadias (uma por animal).
     *
     * @param array $pedidos lista de [id_quarto, entrada, saida]
     * @return string|null a mensagem de erro, ou null se há lugar
     */
    public static function semLugar(array $pedidos, ?int $ignorar = null): ?string
    {
        if ($pedidos === []) {
            return null;
        }
        $entrada = min(array_column($pedidos, 1));
        $saida = max(array_column($pedidos, 2));
        $ocupacao = self::ocupacaoPorNoite($entrada, $saida, $ignorar);
        $quartos = self::find()->indexBy('id')->all();

        // junta os animais do pedido à ocupação, noite a noite (e guarda as noites que o pedido usa)
        $usadas = [];
        foreach ($pedidos as [$idQuarto, $e, $s]) {
            foreach (self::noites($e, $s) as $noite) {
                $ocupacao[(int) $idQuarto][$noite] = ($ocupacao[(int) $idQuarto][$noite] ?? 0) + 1;
                $usadas[(int) $idQuarto][$noite] = true;
            }
        }
        // só conta o que o pedido usa: um excesso antigo noutras noites não bloqueia este pedido
        foreach ($usadas as $idQuarto => $noites) {
            $q = $quartos[$idQuarto] ?? null;
            if ($q === null) {
                continue;
            }
            foreach (array_keys($noites) as $noite) {
                $n = $ocupacao[$idQuarto][$noite];
                if ($n > (int) $q->capacidade) {
                    return 'Não há lugar no quarto ' . ucfirst($q->categoria) . ' na noite de '
                        . rtrim(Yii::$app->formatter->asDate($noite, 'd MMM'), '.') . '.';
                }
            }
        }
        return null;
    }

    /** As noites de uma estadia: de $entrada até à véspera de $saida (AAAA-MM-DD). */
    private static function noites(string $entrada, string $saida): array
    {
        $noites = [];
        for ($d = new \DateTimeImmutable($entrada), $fim = new \DateTimeImmutable($saida); $d < $fim; $d = $d->modify('+1 day')) {
            $noites[] = $d->format('Y-m-d');
        }
        return $noites;
    }
}
