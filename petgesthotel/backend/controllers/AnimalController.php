<?php

namespace backend\controllers;

use common\components\PetStorage;
use common\models\Animal;
use backend\models\AnimalSearch;
use Yii;
use yii\web\Controller;
use yii\web\NotFoundHttpException;
use yii\web\Response;
use yii\filters\VerbFilter;
use yii\filters\AccessControl;

/**
 * AnimalController implements the CRUD actions for Animal model.
 */
class AnimalController extends Controller
{
    /**
     * @inheritDoc
     */
    public function behaviors()
    {
        return array_merge(
            parent::behaviors(),
            [
                'access' => [
                    'class' => AccessControl::class,
                    'rules' => [
                        ['allow' => true, 'actions' => ['index', 'view', 'foto'], 'roles' => ['viewAnimal']],
                        // não há permissão própria para gerir animais no backend: só o admin
                        ['allow' => true, 'actions' => ['create', 'update', 'delete'], 'roles' => ['admin']],
                    ],
                ],
                'verbs' => [
                    'class' => VerbFilter::className(),
                    'actions' => [
                        'delete' => ['POST'],
                    ],
                ],
            ]
        );
    }

    /**
     * Lists all Animal models.
     *
     * @return string
     */
    public function actionIndex()
    {
        $searchModel = new AnimalSearch();
        $dataProvider = $searchModel->search($this->request->queryParams);

        return $this->render('index', [
            'searchModel' => $searchModel,
            'dataProvider' => $dataProvider,
        ]);
    }

    /**
     * Displays a single Animal model.
     * @param int $id ID
     * @return string
     * @throws NotFoundHttpException if the model cannot be found
     */
    public function actionView($id)
    {
        return $this->render('view', [
            'model' => $this->findModel($id),
        ]);
    }

    /**
     * Fotografia do animal (os ficheiros ficam fora da pasta pública).
     */
    public function actionFoto($id): Response
    {
        $model = $this->findModel($id);
        $path = PetStorage::path($model->foto);
        if ($path === null || !is_file($path)) {
            throw new NotFoundHttpException('Este animal não tem fotografia.');
        }

        $response = Yii::$app->response;
        $response->headers->set('Cache-Control', 'private, max-age=86400');
        $response->headers->set('X-Content-Type-Options', 'nosniff');

        return $this->enviarFicheiro($path, $model->foto, str_ends_with($model->foto, '.webp') ? 'image/webp' : 'image/jpeg');
    }

    private function enviarFicheiro(string $path, string $nome, string $mime): Response
    {
        $response = Yii::$app->response;
        // dados privados: o browser pode guardar, mas nenhum proxy pelo caminho
        $response->headers->set('Cache-Control', 'private, max-age=86400');
        $response->headers->set('X-Content-Type-Options', 'nosniff');
        $response->headers->set('Content-Security-Policy', "default-src 'none'; img-src 'self'; style-src 'unsafe-inline'; sandbox");

        return $response->sendFile($path, $nome, ['mimeType' => $mime, 'inline' => true]);
    }
    /**
     * Creates a new Animal model.
     * If creation is successful, the browser will be redirected to the 'view' page.
     * The trigger of DB refuses to INSERT and the error appears on the form.
     * @return string|\yii\web\Response
     */
    public function actionCreate()
    {
        $model = new Animal();

        if ($this->request->isPost) {
            try {
                if ($model->load($this->request->post()) && $model->save()) {
                    return $this->redirect(['view', 'id' => $model->id]);
                }
            } catch (\yii\db\Exception $e) {
                // SQLSTATE 45000 = recusado pelo trigger (SIGNAL): mostra a mensagem dele
                if (($e->errorInfo[0] ?? null) !== '45000') {
                    throw $e;
                }
                Yii::$app->session->setFlash('error', $e->errorInfo[2]);
            }
        } else {
            $model->loadDefaultValues();
        }

        return $this->render('create', [
            'model' => $model,
        ]);
    }

    /**
     * Updates an existing Animal model.
     * If update is successful, the browser will be redirected to the 'view' page.
     * @param int $id ID
     * @return string|\yii\web\Response
     * @throws NotFoundHttpException if the model cannot be found
     */
    public function actionUpdate($id)
    {
        $model = $this->findModel($id);

        if ($this->request->isPost && $model->load($this->request->post()) && $model->save()) {
            return $this->redirect(['view', 'id' => $model->id]);
        }

        return $this->render('update', [
            'model' => $model,
        ]);
    }

    /**
     * Deletes an existing Animal model.
     * If deletion is successful, the browser will be redirected to the 'index' page.
     * @param int $id ID
     * @return \yii\web\Response
     * @throws NotFoundHttpException if the model cannot be found
     */
    public function actionDelete($id)
    {
        $this->findModel($id)->delete();

        return $this->redirect(['index']);
    }

    /**
     * Finds the Animal model based on its primary key value.
     * If the model is not found, a 404 HTTP exception will be thrown.
     * @param int $id ID
     * @return Animal the loaded model
     * @throws NotFoundHttpException if the model cannot be found
     */
    protected function findModel($id)
    {
        if (($model = Animal::findOne(['id' => $id])) !== null) {
            return $model;
        }

        throw new NotFoundHttpException('The requested page does not exist.');
    }
}
