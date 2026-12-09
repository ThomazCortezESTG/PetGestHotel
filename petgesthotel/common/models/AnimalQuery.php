<?php

namespace common\models;

use yii\db\ActiveQuery;

/**
 * Query do Animal que esconde os animais arquivados (soft delete).
 *
 * O filtro é aplicado no prepare(), por isso um ->where() posterior não o apaga.
 * Não se aplica a relações (ex.: $bookingAnimalQuarto->animal), para que reservas,
 * faturas e histórico continuem a mostrar o animal mesmo depois de arquivado.
 *
 * @see Animal
 */
class AnimalQuery extends ActiveQuery
{
    /** Se true, inclui os animais arquivados. */
    public bool $withDeleted = false;

    /**
     * Inclui os animais arquivados nos resultados.
     */
    public function withDeleted(): static
    {
        $this->withDeleted = true;
        return $this;
    }

    public function prepare($builder)
    {
        // o parent devolve uma cópia: o filtro não fica na query original
        $query = parent::prepare($builder);

        if (!$this->withDeleted && $this->link === null) {
            [, $alias] = $this->getTableNameAndAlias();
            $query->andWhere([$alias . '.deleted_at' => null]);
        }

        return $query;
    }
}
