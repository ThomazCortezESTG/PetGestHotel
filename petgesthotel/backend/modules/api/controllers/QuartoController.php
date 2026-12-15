<?php

namespace backend\modules\api\controllers;

use common\models\Quarto;
use yii\data\ActiveDataProvider;

class QuartoController extends \yii\rest\ActiveController
{
    public $modelClass = Quarto::class;

    public function actions(): array
    {
        $actions = parent::actions();
        // apagar tem uma regra própria (reservas), ver actionDelete
        unset($actions['delete']);

        $actions['index']['prepareDataProvider'] = fn () => new ActiveDataProvider([
            'query' => Quarto::find()
                ->orderBy(['id' => SORT_ASC]),
            'pagination' => false,
        ]);

        return $actions;
    }

}
