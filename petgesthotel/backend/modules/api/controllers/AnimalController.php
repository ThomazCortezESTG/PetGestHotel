<?php

declare(strict_types=1);

namespace backend\modules\api\controllers;

use backend\modules\api\models\Animal;
use common\components\PetStorage;
use common\models\AnimalDocumento;
use frontend\models\PetFicheirosForm;
use Yii;
use yii\data\ActiveDataProvider;
use backend\modules\api\Module;
use yii\rest\ActiveController;
use yii\web\NotFoundHttpException;
use yii\web\Response;
use yii\web\ServerErrorHttpException;
use yii\web\UploadedFile;

/**
 * Animais do utilizador autenticado. Nunca mostra nem altera animais de outras pessoas
 * (o id de um animal alheio dá 404, como no front-office).
 *
 * GET    api/animais                         -> lista (aceita ?expand=documentos)
 * GET    api/animais/{id}                    -> um animal (aceita ?expand=documentos)
 * POST   api/animais                         -> criar
 * PUT    api/animais/{id}                    -> editar
 * DELETE api/animais/{id}                    -> remover (arquiva se já tiver reservas, como no site)
 * GET    api/animais/{id}/documentos         -> master-detail: o animal e os seus documentos de vacinas
 * GET    api/animais/{id}/documentos/{doc}   -> ficheiro do documento (PDF ou imagem)
 * GET    api/animais/{id}/foto               -> fotografia do animal
 * POST   api/animais/{id}/foto               -> trocar a fotografia (multipart, campo "foto") -> o animal
 * DELETE api/animais/{id}/foto               -> tirar a fotografia -> o animal
 * POST   api/animais/{id}/documentos         -> juntar documentos (multipart, campo "documentos" ou "documentos[]")
 *                                               -> 201, igual ao GET {id}/documentos
 * DELETE api/animais/{id}/documentos/{doc}   -> remover um documento -> 204
 *
 * Os ficheiros seguem as regras do site (PetFicheirosForm e PetStorage): fotografia JPG, PNG ou WebP,
 * documentos em PDF ou imagem, no máximo 5 por animal. Erros: 422 [{"field": "...", "message": "..."}].
 */
class AnimalController extends ActiveController
{
    public $modelClass = Animal::class;

    public function behaviors(): array
    {
        $behaviors = parent::behaviors();
        $behaviors['authenticator'] = [
            'class' => \yii\filters\auth\HttpBearerAuth::class,
        ];
        return $behaviors;
    }

    protected function verbs(): array
    {
        return parent::verbs() + [
            'documentos' => ['GET', 'HEAD'],
            'documento' => ['GET', 'HEAD'],
            'foto' => ['GET', 'HEAD'],
            'enviar-foto' => ['POST'],
            'remover-foto' => ['DELETE'],
            'enviar-documentos' => ['POST'],
            'remover-documento' => ['DELETE'],
        ];
    }

    public function actions(): array
    {
        $actions = parent::actions();
        // apagar tem uma regra própria (reservas), ver actionDelete
        unset($actions['delete']);

        $actions['index']['prepareDataProvider'] = fn () => new ActiveDataProvider([
            'query' => Animal::find()
                ->with(['racaPrincipal', 'racaSecundaria'])
                ->where(['id_user' => Yii::$app->user->id])
                ->orderBy(['nome' => SORT_ASC]),
            'pagination' => false,
        ]);

        return $actions;
    }

    /**
     * Chamado pelas ações view/update do ActiveController: só o dono tem acesso.
     */
    public function checkAccess($action, $model = null, $params = []): void
    {
        if ($model !== null && (int) $model->id_user !== (int) Yii::$app->user->id) {
            throw new NotFoundHttpException('Este animal não existe ou não está registado na sua conta.');
        }
    }

    /**
     * Igual ao "Remover" do site: um animal que já esteve numa reserva é arquivado
     * (as reservas e as faturas precisam dele), os outros são apagados de vez.
     * Em ambos os casos deixa de aparecer na lista.
     */
    public function actionDelete($id): void
    {
        $model = $this->findAnimal($id);
        $model->removerOuArquivar();

        Yii::$app->getResponse()->setStatusCode(204);
    }

    /**
     * Master-detail: dados do animal + lista dos documentos de vacinas.
     */
    public function actionDocumentos($id): array
    {
        $model = $this->findAnimal($id);

        return [
            'animal' => $model,
            'documentos' => array_map([Animal::class, 'documentoData'], $model->documentos),
        ];
    }

    public function actionDocumento($id, $doc): Response
    {
        $model = $this->findAnimal($id);
        $documento = AnimalDocumento::findOne(['id' => $doc, 'id_animal' => $model->id]);
        $path = $documento ? PetStorage::path($documento->ficheiro) : null;
        if ($path === null || !is_file($path)) {
            throw new NotFoundHttpException('Este documento não existe.');
        }

        return $this->enviarFicheiro($path, $documento->nome_original, $documento->mime);
    }

    public function actionFoto($id): Response
    {
        $model = $this->findAnimal($id);
        $path = PetStorage::path($model->foto);
        if ($path === null || !is_file($path)) {
            throw new NotFoundHttpException('Este animal não tem fotografia.');
        }

        return $this->enviarFicheiro($path, $model->foto, str_ends_with($model->foto, '.webp') ? 'image/webp' : 'image/jpeg');
    }

    public function actionEnviarFoto($id): Animal|PetFicheirosForm
    {
        $model = $this->findAnimal($id);
        $ficheiros = new PetFicheirosForm($model);
        $ficheiros->foto = UploadedFile::getInstanceByName('foto');
        if ($ficheiros->foto === null) {
            $ficheiros->addError('foto', 'Não recebemos a fotografia. Tente outra vez.');
            return $ficheiros;
        }
        return $this->aplicar($model, $ficheiros) ?? $model;
    }

    public function actionRemoverFoto($id): Animal|PetFicheirosForm
    {
        $model = $this->findAnimal($id);
        $ficheiros = new PetFicheirosForm($model);
        $ficheiros->removerFoto = true;
        return $this->aplicar($model, $ficheiros) ?? $model;
    }

    public function actionEnviarDocumentos($id): array|PetFicheirosForm
    {
        $model = $this->findAnimal($id);
        $ficheiros = new PetFicheirosForm($model);
        $ficheiros->documentos = array_values(array_filter(
            UploadedFile::getInstancesByName('documentos'),
            static fn (UploadedFile $f) => $f->error !== UPLOAD_ERR_NO_FILE
        ));
        if ($ficheiros->documentos === []) {
            $ficheiros->addError('documentos', 'Não recebemos nenhum documento. Tente outra vez.');
            return $ficheiros;
        }
        $erro = $this->aplicar($model, $ficheiros);
        if ($erro !== null) {
            return $erro;
        }

        Yii::$app->response->setStatusCode(201);
        return $this->actionDocumentos($model->id);
    }

    public function actionRemoverDocumento($id, $doc): void
    {
        $model = $this->findAnimal($id);
        if (!AnimalDocumento::find()->where(['id' => $doc, 'id_animal' => $model->id])->exists()) {
            throw new NotFoundHttpException('Este documento não existe.');
        }
        $ficheiros = new PetFicheirosForm($model);
        $ficheiros->removerDocs = [(int) $doc];
        if ($this->aplicar($model, $ficheiros) !== null) {
            throw new ServerErrorHttpException('Não foi possível remover o documento.');
        }

        Yii::$app->getResponse()->setStatusCode(204);
    }

    /**
     * Valida e grava as mudanças de ficheiros numa transação, como o PetController do site.
     * Devolve null se correu bem, ou o formulário com os erros (o serializer do Yii responde 422).
     */
    private function aplicar(Animal $model, PetFicheirosForm $ficheiros): ?PetFicheirosForm
    {
        if (!$ficheiros->validate()) {
            return $ficheiros;
        }
        $tx = Yii::$app->db->beginTransaction();
        try {
            $ficheiros->apply();
            $tx->commit();
        } catch (\RuntimeException $e) {
            $tx->rollBack();
            $ficheiros->afterRollback();
            $ficheiros->addError($ficheiros->documentos !== [] ? 'documentos' : 'foto', $e->getMessage());
            return $ficheiros;
        } catch (\Throwable $e) {
            $tx->rollBack();
            $ficheiros->afterRollback();
            throw $e;
        }
        $ficheiros->afterCommit();
        return null;
    }

    private function findAnimal($id): Animal
    {
        $model = Animal::find()
            ->with(['racaPrincipal', 'racaSecundaria'])
            ->where(['id' => $id, 'id_user' => Yii::$app->user->id])
            ->one();
        if ($model === null) {
            throw new NotFoundHttpException('Este animal não existe ou não está registado na sua conta.');
        }
        return $model;
    }

    private function enviarFicheiro(string $path, string $nome, string $mime): Response
    {
        $response = Yii::$app->response;
        $response->headers->set('Cache-Control', 'private, max-age=86400');
        $response->headers->set('X-Content-Type-Options', 'nosniff');

        return $response->sendFile($path, $nome, ['mimeType' => $mime, 'inline' => true]);
    }
}
