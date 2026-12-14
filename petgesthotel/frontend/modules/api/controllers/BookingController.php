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
    private const STATUS_ATIVOS = ['pendente', 'confirmada'];
    public function actions(): array
    {
        $actions = parent::actions();
        unset($actions['create'], $actions['update'], $actions['delete']);

        $actions['index']['prepareDataProvider'] = fn () => new ActiveDataProvider([
            'query' => Booking::find()->where(['id_user' => Yii::$app->user->id]),
        ]);

        return $actions;
    }

    /** GET /api/booking/ativas */
    public function actionAtivas()
    {
        return new ActiveDataProvider([
            'query' => Booking::find()
                ->where(['id_user' => Yii::$app->user->id])
                ->andWhere(['status' => self::STATUS_ATIVOS])
                ->orderBy(['datainicio' => SORT_ASC]),
            'pagination' => false,
        ]);
    }

    /** GET /api/booking/passadas */
    public function actionPassadas()
    {
        return new ActiveDataProvider([
            'query' => Booking::find()
                ->where(['id_user' => Yii::$app->user->id])
                ->andWhere(['not in', 'status', self::STATUS_ATIVOS])
                ->orderBy(['datainicio' => SORT_DESC]),
            'pagination' => false,
        ]);
    }
}
