<?php

namespace frontend\modules\api\controllers;

use common\models\Booking;
use Yii;
use yii\data\ActiveDataProvider;
use yii\filters\AccessControl;
use yii\filters\auth\HttpBearerAuth;
use yii\rest\ActiveController;
use yii\web\NotFoundHttpException;

class BookingController extends ActiveController
{
    public $modelClass = Booking::class;

    public function behaviors(): array
    {
        $behaviors = parent::behaviors();
        $behaviors['authenticator'] = ['class' => HttpBearerAuth::class];
        $behaviors['access'] = [
            'class' => AccessControl::class,
            'rules' => [
                ['allow' => true, 'roles' => ['viewOwnBooking']],
            ],
        ];
        return $behaviors;
    }

    public function actions(): array
    {
        $actions = parent::actions();
        // criar/editar/apagar reservas passa pelo site (preços, pagamento): aqui só leitura
        unset($actions['create'], $actions['update'], $actions['delete']);

        // a lista só traz as reservas do utilizador autenticado
        $actions['index']['prepareDataProvider'] = fn () => new ActiveDataProvider([
            'query' => Booking::find()->where(['id_user' => Yii::$app->user->id]),
        ]);

        return $actions;
    }

    /** O "view" de uma reserva de outra pessoa dá 404 (não revela que existe). */
    public function checkAccess($action, $model = null, $params = []): void
    {
        if ($model !== null && (int) $model->id_user !== (int) Yii::$app->user->id) {
            throw new NotFoundHttpException('Esta reserva não existe ou não é sua.');
        }
    }
}
