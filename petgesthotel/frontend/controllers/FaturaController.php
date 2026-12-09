<?php

declare(strict_types=1);

namespace frontend\controllers;

use common\models\Fatura;
use Yii;
use yii\filters\AccessControl;
use yii\helpers\Url;
use yii\web\Controller;
use yii\web\NotFoundHttpException;

/**
 * Faturas do cliente: a lista na área de cliente e o documento de cada uma (para imprimir ou guardar em PDF).
 * Só se veem as faturas do próprio cliente (findModel filtra por id_user).
 */
class FaturaController extends Controller
{
    public $layout = 'landing';

    public function behaviors(): array
    {
        return [
            'access' => [
                'class' => AccessControl::class,
                'rules' => [
                    ['allow' => true, 'roles' => ['viewInvoice']],
                ],
            ],
        ];
    }

    public function actionIndex(): string
    {
        $faturas = Fatura::find()
            ->with(['booking.bookingAnimalQuartos.animal'])
            ->where(['id_user' => Yii::$app->user->id])
            ->orderBy(['data_emissao' => SORT_DESC, 'id' => SORT_DESC])
            ->all();

        return $this->render('index', ['faturas' => $faturas]);
    }

    public function actionView(int $id): string
    {
        return $this->renderPartial('@common/views/fatura/documento', [
            'fatura' => $this->findModel($id),
            'voltar' => Url::to(['index']),
        ]);
    }

    private function findModel(int $id): Fatura
    {
        $fatura = Fatura::find()
            ->with('linhas')
            ->where(['id' => $id, 'id_user' => Yii::$app->user->id])
            ->one();
        if ($fatura === null) {
            throw new NotFoundHttpException('Esta fatura não existe.');
        }
        return $fatura;
    }
}
