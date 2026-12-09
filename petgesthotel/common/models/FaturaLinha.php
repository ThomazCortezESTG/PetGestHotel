<?php

declare(strict_types=1);

namespace common\models;

use yii\db\ActiveRecord;

/**
 * Linha de uma fatura (alojamento de um animal ou um serviço extra), com o preço da altura da emissão.
 *
 * @property int $id
 * @property int $id_fatura
 * @property string $descricao
 * @property int $quantidade
 * @property string $preco_unitario
 * @property string $total
 *
 * @property Fatura $fatura
 */
class FaturaLinha extends ActiveRecord
{
    public static function tableName(): string
    {
        return '{{%fatura_linha}}';
    }

    public function rules(): array
    {
        return [
            [['id_fatura', 'descricao', 'preco_unitario', 'total'], 'required'],
            [['id_fatura', 'quantidade'], 'integer'],
            [['preco_unitario', 'total'], 'number'],
            [['descricao'], 'string', 'max' => 255],
        ];
    }

    public function getFatura()
    {
        return $this->hasOne(Fatura::class, ['id' => 'id_fatura']);
    }
}
