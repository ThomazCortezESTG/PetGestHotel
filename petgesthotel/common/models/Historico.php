<?php

declare(strict_types=1);

namespace common\models;

use Yii;
use yii\db\ActiveRecord;

/**
 * Diário da estadia: o que aconteceu a um animal durante a estadia (comeu, passeou, tomou a medicação...).
 * Os colaboradores registam no back-office; o dono vê na sua página inicial e recebe uma notificação.
 *
 * Cada linha é de um animal numa reserva (booking_animal_quarto), por isso só existe enquanto ele está no hotel.
 *
 * @property int $id
 * @property string $tipo uma das constantes TIPO_*
 * @property string|null $descricao nota opcional (ex.: "comeu metade", "tomou o comprimido com patê")
 * @property string $data_hora
 * @property int $id_booking_animal
 * @property int|null $id_colaborador quem registou
 *
 * @property BookingAnimalQuarto $bookingAnimal
 * @property User|null $colaborador
 */
class Historico extends ActiveRecord
{
    public const TIPO_REFEICAO = 'refeicao';
    public const TIPO_MEDICACAO = 'medicacao';
    public const TIPO_PASSEIO = 'passeio';
    public const TIPO_BRINCADEIRA = 'brincadeira';
    public const TIPO_BANHO = 'banho';
    public const TIPO_DORMIR = 'dormir';
    public const TIPO_OUTRO = 'outro';

    public static function tableName()
    {
        return 'historico';
    }

    /**
     * Para cada tipo: o botão do back-office, a frase para o dono e o ícone (Font Awesome no back-office).
     * A ordem é a dos botões.
     */
    public static function tipos(): array
    {
        return [
            self::TIPO_REFEICAO => ['label' => 'Refeição', 'frase' => 'comeu', 'icone' => 'fa-utensils', 'emoji' => '🍽️'],
            self::TIPO_PASSEIO => ['label' => 'Passeio', 'frase' => 'foi passear', 'icone' => 'fa-walking', 'emoji' => '🦮'],
            self::TIPO_BRINCADEIRA => ['label' => 'Brincadeira', 'frase' => 'esteve a brincar', 'icone' => 'fa-baseball-ball', 'emoji' => '🎾'],
            self::TIPO_MEDICACAO => ['label' => 'Medicação', 'frase' => 'tomou a medicação', 'icone' => 'fa-pills', 'emoji' => '💊'],
            self::TIPO_BANHO => ['label' => 'Banho', 'frase' => 'tomou banho', 'icone' => 'fa-bath', 'emoji' => '🛁'],
            self::TIPO_DORMIR => ['label' => 'A dormir', 'frase' => 'foi dormir', 'icone' => 'fa-moon', 'emoji' => '😴'],
            self::TIPO_OUTRO => ['label' => 'Outro', 'frase' => 'tem novidades', 'icone' => 'fa-paw', 'emoji' => '🐾'],
        ];
    }

    public function rules()
    {
        return [
            [['tipo', 'id_booking_animal'], 'required'],
            ['tipo', 'in', 'range' => array_keys(self::tipos())],
            [['descricao'], 'trim'],
            [['descricao'], 'default', 'value' => null],
            [['descricao'], 'string', 'max' => 255],
            // "Outro" sem nota não diz nada ao dono
            ['descricao', 'required', 'when' => fn () => $this->tipo === self::TIPO_OUTRO, 'message' => 'Escreva o que aconteceu.'],
            [['data_hora'], 'safe'],
            [['id_booking_animal', 'id_colaborador'], 'integer'],
            [['id_booking_animal'], 'exist', 'skipOnError' => true, 'targetClass' => BookingAnimalQuarto::class, 'targetAttribute' => ['id_booking_animal' => 'id']],
            ['id_booking_animal', 'validarEstadiaEmCurso'],
            ['tipo', 'validarRepetido'],
        ];
    }

    /** Segundos em que um registo igual (mesmo animal, tipo e nota) conta como repetido (duplo clique, reenvio). */
    public const JANELA_REPETIDO = 30;

    /** Evita o mesmo registo duas vezes seguidas (duplo clique no botão, reenvio do formulário, app a repetir o pedido). */
    public function validarRepetido(string $attribute): void
    {
        if (!$this->isNewRecord) {
            return;
        }
        $repetido = self::find()
            ->where([
                'id_booking_animal' => $this->id_booking_animal,
                'tipo' => $this->tipo,
                'descricao' => $this->descricao,
            ])
            ->andWhere(['>=', 'data_hora', date('Y-m-d H:i:s', time() - self::JANELA_REPETIDO)])
            ->exists();
        if ($repetido) {
            $this->addError($attribute, 'Este registo já foi feito agora mesmo.');
        }
    }

    /** Só se regista o diário enquanto o animal está no hotel (check-in feito, sem check-out). */
    public function validarEstadiaEmCurso(string $attribute): void
    {
        $status = $this->bookingAnimal?->booking?->status;
        if ($status !== Booking::STATUS_EM_CURSO) {
            $this->addError($attribute, 'Só pode registar atividades durante a estadia (depois do check-in).');
        }
    }

    public function attributeLabels()
    {
        return [
            'id' => 'ID',
            'tipo' => 'Atividade',
            'descricao' => 'Nota',
            'data_hora' => 'Data e hora',
            'id_booking_animal' => 'Animal',
            'id_colaborador' => 'Registado por',
        ];
    }

    public function getBookingAnimal()
    {
        return $this->hasOne(BookingAnimalQuarto::class, ['id' => 'id_booking_animal']);
    }

    public function getColaborador()
    {
        return $this->hasOne(User::class, ['id' => 'id_colaborador']);
    }

    public function getTipoLabel(): string
    {
        return self::tipos()[$this->tipo]['label'] ?? 'Outro';
    }

    public function getIcone(): string
    {
        return self::tipos()[$this->tipo]['icone'] ?? 'fa-paw';
    }

    public function getEmoji(): string
    {
        return self::tipos()[$this->tipo]['emoji'] ?? '🐾';
    }

    /**
     * Hora local ("12:30"). data_hora está guardada na hora local do servidor (date()), por isso passa-se
     * pelo timestamp: o formatter trata strings sem fuso como UTC.
     */
    public function getHora(): string
    {
        return Yii::$app->formatter->asTime(strtotime((string) $this->data_hora), 'HH:mm');
    }

    /** Frase para o dono: "Luna foi passear às 10:15 (no pinhal)". */
    public function frase(?string $nomeAnimal = null): string
    {
        $nome = $nomeAnimal ?? $this->bookingAnimal?->animal?->nome ?? 'O seu animal';
        $hora = $this->getHora();
        $frase = $nome . ' ' . (self::tipos()[$this->tipo]['frase'] ?? 'tem novidades') . ' às ' . $hora;
        if ($this->descricao !== null && $this->descricao !== '') {
            $frase .= $this->tipo === self::TIPO_OUTRO ? ': ' . $this->descricao : ' (' . $this->descricao . ')';
        }
        return $frase;
    }

    /**
     * Um registo novo é validado e gravado com a linha do animal bloqueada (SELECT ... FOR UPDATE):
     * assim dois pedidos ao mesmo tempo (duplo clique) não passam os dois em validarRepetido().
     */
    public function save($runValidation = true, $attributeNames = null)
    {
        if (!$this->isNewRecord || static::getDb()->getTransaction() !== null) {
            return parent::save($runValidation, $attributeNames);
        }
        $transaction = static::getDb()->beginTransaction();
        try {
            static::getDb()
                ->createCommand('SELECT id FROM {{%booking_animal_quarto}} WHERE id = :id FOR UPDATE', [':id' => (int) $this->id_booking_animal])
                ->queryScalar();
            $ok = parent::save($runValidation, $attributeNames);
            $ok ? $transaction->commit() : $transaction->rollBack();
            return $ok;
        } catch (\Throwable $e) {
            $transaction->rollBack();
            throw $e;
        }
    }

    public function beforeSave($insert)
    {
        if (!parent::beforeSave($insert)) {
            return false;
        }
        if ($insert && empty($this->data_hora)) {
            $this->data_hora = date('Y-m-d H:i:s');
        }
        return true;
    }

    public function afterSave($insert, $changedAttributes)
    {
        parent::afterSave($insert, $changedAttributes);
        if ($insert) {
            Notificacao::novaAtividade($this);
        }
    }

    /**
     * A última atividade de cada tipo, por animal da reserva: [id_booking_animal => [tipo => Historico]].
     * Serve para "Última refeição às 12:30" sem ir buscar o diário todo.
     *
     * @param int[] $idsBookingAnimal
     */
    public static function ultimasPorTipo(array $idsBookingAnimal): array
    {
        if ($idsBookingAnimal === []) {
            return [];
        }
        $ultimos = self::find()
            ->select(['id' => 'MAX(id)'])
            ->where(['id_booking_animal' => $idsBookingAnimal])
            ->groupBy(['id_booking_animal', 'tipo'])
            ->column();

        $res = [];
        foreach (self::find()->where(['id' => $ultimos])->all() as $h) {
            $res[(int) $h->id_booking_animal][$h->tipo] = $h;
        }
        return $res;
    }

    /**
     * O diário de um dia (por omissão, hoje), mais recente primeiro.
     *
     * @param int[] $idsBookingAnimal
     * @return self[]
     */
    public static function doDia(array $idsBookingAnimal, ?string $dia = null): array
    {
        if ($idsBookingAnimal === []) {
            return [];
        }
        $dia ??= date('Y-m-d');
        return self::find()
            ->with(['bookingAnimal.animal', 'colaborador.userProfile'])
            ->where(['id_booking_animal' => $idsBookingAnimal])
            ->andWhere(['between', 'data_hora', $dia . ' 00:00:00', $dia . ' 23:59:59'])
            ->orderBy(['data_hora' => SORT_DESC, 'id' => SORT_DESC])
            ->all();
    }
}
