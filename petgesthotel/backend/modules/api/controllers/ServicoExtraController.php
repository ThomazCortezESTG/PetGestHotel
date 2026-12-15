<?php

namespace backend\modules\api\controllers;

use common\models\ServicosExtras;
use yii\data\ActiveDataProvider;

class ServicoExtraController extends \yii\rest\ActiveController
{
    public $modelClass = ServicosExtras::class;

    public function actions(): array
    {
        $actions = parent::actions();
        // apagar tem uma regra própria (reservas), ver actionDelete
        unset($actions['delete']);

        $actions['index']['prepareDataProvider'] = fn () => new ActiveDataProvider([
            'query' => ServicosExtras::find()
                ->orderBy(['id' => SORT_ASC]),
            'pagination' => false,
        ]);

        return $actions;
    }
}
