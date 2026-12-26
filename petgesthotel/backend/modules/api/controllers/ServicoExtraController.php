<?php

namespace backend\modules\api\controllers;

use common\models\ServicosExtras;
use backend\modules\api\Module;
use yii\data\ActiveDataProvider;
use yii\rest\ActiveController;

/**
 * Serviços extra (só leitura): quem os cria e altera é a equipa do hotel, no back-office.
 *
 * GET api/servicos-extras
 * GET api/servicos-extras/{id}
 */
class ServicoExtraController extends ActiveController
{
    public $modelClass = ServicosExtras::class;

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
            'query' => ServicosExtras::find()
                ->orderBy(['id' => SORT_ASC]),
            'pagination' => false,
        ]);

        return $actions;
    }
}
