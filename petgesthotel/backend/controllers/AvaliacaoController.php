<?php

namespace backend\controllers;

use common\models\Avaliacao;
use Yii;
use yii\filters\AccessControl;
use yii\filters\VerbFilter;
use yii\web\Controller;
use yii\web\NotFoundHttpException;

class AvaliacaoController extends Controller
{
    public function behaviors()
    {
        return [
            'access' => [
                'class' => AccessControl::class,
                'rules' => [
                    [
                        'allow' => true,
                        'roles' => ['admin'],
                    ],
                ],
            ],
            'verbs' => [
                'class' => VerbFilter::class,
                'actions' => [
                    'toggle-visivel' => ['POST'],
                    'delete' => ['POST'],
                ],
            ],
        ];
    }

    public function actionIndex()
    {
        $avaliacoes = Avaliacao::find()
            ->with(['user', 'booking'])
            ->orderBy(['created_at' => SORT_DESC])
            ->all();

        $totalAvaliacoes = count($avaliacoes);
        $mediaAvaliacoes = $totalAvaliacoes > 0
            ? (float) (array_sum(array_map(static fn (Avaliacao $a) => (int) $a->classificacao, $avaliacoes)) / $totalAvaliacoes)
            : 0.0;

        return $this->render('index', [
            'avaliacoes' => $avaliacoes,
            'totalAvaliacoes' => $totalAvaliacoes,
            'mediaAvaliacoes' => $mediaAvaliacoes,
        ]);
    }

    public function actionToggleVisivel($id)
    {
        $model = $this->findModel((int) $id);
        $model->visivel = !$model->visivel;
        $model->save(false, ['visivel', 'updated_at']);

        Yii::$app->session->setFlash(
            'success',
            $model->visivel ? 'A avaliação voltou a ficar visível no site.' : 'A avaliação foi ocultada do site público.'
        );

        return $this->redirect(Yii::$app->request->referrer ?: ['site/index']);
    }

    public function actionDelete($id)
    {
        $this->findModel((int) $id)->delete();
        Yii::$app->session->setFlash('success', 'Avaliação eliminada com sucesso.');

        return $this->redirect(Yii::$app->request->referrer ?: ['site/index']);
    }

    protected function findModel(int $id): Avaliacao
    {
        $model = Avaliacao::findOne($id);
        if ($model === null) {
            throw new NotFoundHttpException('Avaliação não encontrada.');
        }
        return $model;
    }
}