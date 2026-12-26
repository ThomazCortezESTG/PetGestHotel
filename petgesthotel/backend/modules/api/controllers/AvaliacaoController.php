<?php

declare(strict_types=1);

namespace backend\modules\api\controllers;

use backend\modules\api\Module;
use common\models\Avaliacao;
use common\models\Booking;
use Yii;
use yii\data\ActiveDataProvider;
use yii\filters\AccessControl;
use yii\rest\ActiveController;
use yii\web\ConflictHttpException;
use yii\web\NotFoundHttpException;
use yii\web\ServerErrorHttpException;

/**
 * Avaliações que o cliente faz às suas estadias (as mesmas do site). Só mostra e altera as do próprio.
 *
 * GET    api/avaliacoes        -> as minhas avaliações, da mais recente para a mais antiga
 * GET    api/avaliacoes/{id}
 * POST   api/avaliacoes        -> {"id_booking": 17, "classificacao": 5, "comentario": "..."}
 * PUT    api/avaliacoes/{id}   -> {"classificacao": 4, "comentario": "..."}
 * DELETE api/avaliacoes/{id}
 *
 * Só se avalia uma reserva concluída, e uma vez. O "visivel" é do hotel: no pedido é ignorado.
 */
class AvaliacaoController extends ActiveController
{
    public $modelClass = Avaliacao::class;

    public function behaviors(): array
    {
        $behaviors = parent::behaviors();
        $behaviors['authenticator'] = Module::authenticator();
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
        unset($actions['create'], $actions['update'], $actions['delete']);

        $actions['index']['prepareDataProvider'] = fn () => new ActiveDataProvider([
            'query' => Avaliacao::find()
                ->where(['id_user' => Yii::$app->user->id])
                ->orderBy(['created_at' => SORT_DESC, 'id' => SORT_DESC]),
            'pagination' => false,
        ]);

        return $actions;
    }

    /** Chamado pela ação view do ActiveController: só o autor tem acesso. */
    public function checkAccess($action, $model = null, $params = []): void
    {
        if ($model !== null && (int) $model->id_user !== (int) Yii::$app->user->id) {
            throw new NotFoundHttpException('Esta avaliação não existe ou não é sua.');
        }
    }

    public function actionCreate(): Avaliacao
    {
        $idBooking = Yii::$app->request->getBodyParam('id_booking');
        $model = new Avaliacao(['id_user' => Yii::$app->user->id]);

        $booking = is_scalar($idBooking)
            ? Booking::findOne(['id' => (int) $idBooking, 'id_user' => Yii::$app->user->id])
            : null;
        if ($booking === null) {
            $model->addError('id_booking', 'Esta reserva não existe ou não é sua.');
            return $model; // o serializer do Yii responde 422
        }
        if (!$booking->podeSerAvaliada()) {
            $model->addError('id_booking', $booking->avaliacao !== null
                ? 'Esta reserva já foi avaliada.'
                : 'Só pode avaliar uma reserva depois de concluída.');
            return $model;
        }

        $model->id_booking = $booking->id;
        if ($this->gravar($model)) {
            Yii::$app->response->statusCode = 201;
        }
        return $model;
    }

    public function actionUpdate($id): Avaliacao
    {
        $model = $this->findAvaliacao($id);
        $this->gravar($model);
        return $model;
    }

    public function actionDelete($id): void
    {
        $model = $this->findAvaliacao($id);
        // senão bastava apagar e voltar a avaliar para o comentário reaparecer no site
        if (!$model->visivel) {
            throw new ConflictHttpException('Esta avaliação foi ocultada pelo hotel e não pode ser apagada.');
        }
        if ($model->delete() === false) {
            throw new ServerErrorHttpException('Não foi possível apagar a avaliação. Tente novamente.');
        }
        Yii::$app->response->statusCode = 204;
    }

    /** Só estes dois campos vêm do cliente. Devolve false se os dados forem inválidos. */
    private function gravar(Avaliacao $model): bool
    {
        $body = Yii::$app->request->getBodyParams();
        foreach (['classificacao', 'comentario'] as $campo) {
            if (is_array($body) && array_key_exists($campo, $body)) {
                $model->$campo = $body[$campo];
            }
        }
        if ($model->save()) {
            $model->refresh(); // para a resposta levar os tipos e valores da base de dados
            return true;
        }
        if (!$model->hasErrors()) {
            throw new ServerErrorHttpException('Não foi possível guardar a avaliação. Tente novamente.');
        }
        return false;
    }

    private function findAvaliacao($id): Avaliacao
    {
        $model = Avaliacao::findOne(['id' => (int) $id, 'id_user' => Yii::$app->user->id]);
        if ($model === null) {
            throw new NotFoundHttpException('Esta avaliação não existe ou não é sua.');
        }
        return $model;
    }
}
