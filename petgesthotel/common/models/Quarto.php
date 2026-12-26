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

    public const TIER_STANDARD = '1';
    public const TIER_DELUXE = '2';

    /**
     * O que o cliente vê de cada tipo de quarto ao reservar (a BD só guarda categoria, tier e preço).
     * Fotos por espécie, em frontend/web/ (4:3, WebP). Ver foto().
     */
    public static function apresentacoes(): array
    {
        return [
            self::TIER_STANDARD => [
                'nome' => 'Standard',
                'resumo' => 'Box individual',
                'texto' => 'Um espaço só dele na sala comum, com cama, manta e água fresca, sempre perto da equipa.',
                'inclui' => ['Box individual com cama e manta', 'Na sala comum, perto da equipa', 'Limpeza todos os dias'],
                'fotos' => [
                    'cao' => ['images/quartos/standard-cao.webp', 'Cão borzoi deitado numa box individual de madeira, com cama, manta e taça de água, na sala comum'],
                    'gato' => ['images/quartos/standard-gato.webp', 'Gato malhado sentado numa box individual de madeira, com almofada, manta e arranhador, na zona dos gatos'],
                ],
            ],
            self::TIER_DELUXE => [
                'nome' => 'Deluxe',
                'resumo' => 'Quarto privado',
                'texto' => 'Um quarto só para ele, com cama grande, luz natural e mais sossego. Bom para estadias longas ou animais mais ansiosos.',
                'inclui' => ['Quarto privado com janela', 'Cama grande, manta e brinquedos', 'Mais sossego, longe do movimento'],
                'fotos' => [
                    'cao' => ['images/servicos/alojamento.jpg', 'Cão borzoi deitado numa cama grande, num quarto com janela e plantas'],
                    'gato' => ['images/quartos/deluxe-gato.webp', 'Gato ragdoll deitado numa cama grande ao sol, num quarto com janela, plantas e torre de arranhar'],
                ],
            ],
        ];
    }

    /** Apresentação deste quarto (ver apresentacoes()); um quarto de outro tier fica só com o nome. */
    public function getApresentacao(): array
    {
        return self::apresentacoes()[(string) $this->tier] ?? [
            'nome' => ucfirst((string) $this->categoria),
            'resumo' => null,
            'texto' => null,
            'inclui' => [],
            'fotos' => [],
        ];
    }

    /**
     * Foto deste quarto para a espécie do animal ("Cão", "Gato" ou null): [caminho em frontend/web, alt].
     * Se ainda não houver foto dessa espécie, usa a da outra; sem nenhuma, null.
     */
    public function foto(?string $especie): ?array
    {
        $fotos = $this->getApresentacao()['fotos'];
        $chave = $especie === 'Gato' ? 'gato' : 'cao';
        $ordem = array_merge(isset($fotos[$chave]) ? [$fotos[$chave]] : [], array_values(array_diff_key($fotos, [$chave => true])));
        foreach ($ordem as $f) {
            if (is_file(Yii::getAlias('@frontend/web/' . $f[0]))) {
                return $f;
            }
        }
        return null;
    }

    /** Nome a mostrar ("Standard", "Deluxe"), independente de como a categoria está escrita na BD. */
    public function getNome(): string
    {
        return $this->getApresentacao()['nome'];
    }

    /** Na API vai também o nome a mostrar ("Standard"), para a app dizer o mesmo que o site. */
    public function fields()
    {
        return array_merge(parent::fields(), ['nome' => 'nome']);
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
                    return 'Não há lugar no quarto ' . $q->getNome() . ' na noite de '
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
