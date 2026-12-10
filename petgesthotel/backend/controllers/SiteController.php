<?php

declare(strict_types=1);

namespace backend\controllers;

use common\models\LoginForm;
use Yii;
use yii\filters\AccessControl;
use yii\filters\VerbFilter;
use yii\web\Controller;
use yii\web\ErrorAction;
use yii\web\Response;
use common\models\Avaliacao;

/**
 * Site controller
 */
class SiteController extends Controller
{
    /**
     * {@inheritdoc}
     */
    public function behaviors(): array
    {
        return [
            'access' => [
                'class' => AccessControl::class,
                'rules' => [
                    [
                        'actions' => ['login', 'error'],
                        'allow' => true,
                    ],
                    [
                        'actions' => ['logout', 'index', 'contact', 'notificacao'],
                        'allow' => true,
                        'roles' => ['accessBackend'],
                    ],
                ],
            ],
            'verbs' => [
                'class' => VerbFilter::class,
                'actions' => [
                    'logout' => ['post'],
                ],
            ],
        ];
    }

    /**
     * {@inheritdoc}
     */
    public function actions(): array
    {
        return [
            'error' => [
                'class' => ErrorAction::class,
            ],
        ];
    }

    /**
     * Displays homepage.
     *
     * @return string
     */
    public function actionIndex()
    {
        $avaliacoes = Avaliacao::find()
            ->with(['user'])
            ->where(['visivel' => true])
            ->orderBy(['created_at' => SORT_DESC])
            ->limit(6)
            ->all();

        $totalAvaliacoes = (int) Avaliacao::find()->where(['visivel' => true])->count();
        $mediaAvaliacoes = Avaliacao::mediaGeral();

        return $this->render('index', [
            'avaliacoes' => $avaliacoes,
            'totalAvaliacoes' => $totalAvaliacoes,
            'mediaAvaliacoes' => $mediaAvaliacoes,
        ]);
    }

    /**
     * Displays contact and support page.
     *
     * @return string
     */
    public function actionContact()
    {
        return $this->render('contact');
    }

    public function actionNotificacao(int $id)
    {
        $n = \common\models\Notificacao::findOne(['id' => $id, 'id_user' => Yii::$app->user->id]);
        if ($n !== null) {
            $n->lida = true;
            $n->save(false, ['lida']);
            return $this->redirect($n->url() ?? ['index']);
        }
        return $this->redirect(['index']);
    }

    /**
     * Login action.
     *
     * @return string|Response
     */
    public function actionLogin(): string|Response
    {
        if (!Yii::$app->user->isGuest) {
            return $this->goHome();
        }

        $this->layout = 'blank';

        $model = new LoginForm();
        if ($model->load(Yii::$app->request->post()) && $model->login()) {
            if (!Yii::$app->user->can('accessBackend')) {
                Yii::$app->user->logout();
                return $this->redirect(Yii::$app->params['frontendUrl']);
            }
            return $this->goBack();
        }

        $model->password = '';

        return $this->render('login', [
            'model' => $model,
        ]);
    }

    /**
     * Logout action.
     *
     * @return Response
     */
    public function actionLogout(): Response
    {
        Yii::$app->user->logout();

        return $this->goHome();
    }
}
