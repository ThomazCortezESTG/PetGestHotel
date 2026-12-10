<?php

namespace common\models;

use yii\behaviors\TimestampBehavior;
use yii\db\ActiveRecord;

/**
 * @property int $id
 * @property int $id_booking
 * @property int $id_user
 * @property int $classificacao
 * @property string|null $comentario
 * @property bool $visivel
 * @property int $created_at
 * @property int $updated_at
 *
 * @property Booking $booking
 * @property User $user
 */
class Avaliacao extends ActiveRecord
{
    public static function tableName()
    {
        return 'avaliacao';
    }

    public function behaviors()
    {
        return [
            TimestampBehavior::class,
        ];
    }

    public function rules()
    {
        return [
            [['id_booking', 'id_user', 'classificacao'], 'required'],
            [['id_booking', 'id_user', 'classificacao', 'created_at', 'updated_at'], 'integer'],
            [['classificacao'], 'integer', 'min' => 1, 'max' => 5, 'tooSmall' => 'Escolha entre 1 e 5 estrelas.', 'tooBig' => 'Escolha entre 1 e 5 estrelas.'],
            [['comentario'], 'trim'],
            [['comentario'], 'string', 'max' => 1000],
            [['visivel'], 'boolean'],
            [['visivel'], 'default', 'value' => true],
            [['id_booking'], 'unique', 'message' => 'Esta reserva já foi avaliada.'],
            [['id_booking'], 'exist', 'skipOnError' => true, 'targetClass' => Booking::class, 'targetAttribute' => ['id_booking' => 'id']],
            [['id_user'], 'exist', 'skipOnError' => true, 'targetClass' => User::class, 'targetAttribute' => ['id_user' => 'id']],
        ];
    }

    public function attributeLabels()
    {
        return [
            'id' => 'ID',
            'id_booking' => 'Reserva',
            'id_user' => 'Cliente',
            'classificacao' => 'Classificação',
            'comentario' => 'Comentário',
            'visivel' => 'Visível',
            'created_at' => 'Data',
        ];
    }

    public function getBooking()
    {
        return $this->hasOne(Booking::class, ['id' => 'id_booking']);
    }

    public function getUser()
    {
        return $this->hasOne(User::class, ['id' => 'id_user']);
    }

    /**
     * Média geral das avaliações visíveis (ex.: 4.7).
     */
    public static function mediaGeral(): float
    {
        $media = self::find()->where(['visivel' => true])->average('classificacao');
        return $media !== null ? round((float) $media, 1) : 0.0;
    }
}
