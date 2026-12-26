<?php

namespace backend\modules\api\controllers;

use common\models\Quarto;
use backend\modules\api\Module;
use yii\data\ActiveDataProvider;
use yii\rest\ActiveController;

/**
 * Quartos (só leitura): quem os cria e altera é a equipa do hotel, no back-office.
 *
 * GET api/quartos
 * GET api/quartos/{id}
 */
class QuartoController extends ActiveController
{
    public $modelClass = Quarto::class;

    public function behaviors(): array
    {
        $behaviors = parent::behaviors();
        $behaviors['authenticator'] = Module::authenticator();
        return $behaviors;
    }

    public function actions(): array
    {
        $actions = parent::actions();
        // não basta tirá-las das rotas: api/<controlador>/create continuava a funcionar
        unset($actions['create'], $actions['update'], $actions['delete']);

        $actions['index']['prepareDataProvider'] = fn () => new ActiveDataProvider([
            'query' => Quarto::find()
                ->orderBy(['id' => SORT_ASC]),
            'pagination' => false,
        ]);

        return $actions;
    }

}
