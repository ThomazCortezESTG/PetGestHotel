<?php

declare(strict_types=1);

namespace backend\modules\api\controllers;

use backend\modules\api\models\RegisterForm;
use common\models\User;
use common\models\UserProfile;
use frontend\models\PasswordResetRequestForm;
use Yii;
use yii\filters\auth\HttpBearerAuth;
use yii\rest\Controller;
use yii\web\BadRequestHttpException;
use yii\web\UnauthorizedHttpException;

/**
 * Autenticação da app móvel.
 *
 * POST api/auth/register {"username", "email", "password", "password_repeat"} -> 201 {"token": "...", "user": {...}}
 *                        (dados inválidos: 422 [{"field": "...", "message": "..."}])
 * POST api/auth/login   {"username": "...", "password": "..."}  -> {"token": "...", "user": {...}}
 * POST api/auth/forgot-password {"email": "..."}               -> {"message": "..."} (envia o e-mail de recuperação)
 *                        (e-mail inválido: 422 [{"field": "email", "message": "..."}])
 * POST api/auth/logout  (com token)                              -> invalida o token
 * GET  api/auth/me      (com token)                              -> dados do utilizador autenticado
 * PUT  api/auth/me      (com token) {"nome", "telefone", "n_contribuinte", "data_nascimento", "morada"}
 *                        -> dados atualizados (mesmas regras do perfil no site; inválido: 422)
 */
class AuthController extends Controller
{
    public function behaviors(): array
    {
        $behaviors = parent::behaviors();
        $behaviors['authenticator'] = [
            'class' => HttpBearerAuth::class,
            'except' => ['login', 'register', 'forgot-password'],
        ];
        return $behaviors;
    }

    protected function verbs(): array
    {
        return [
            'register' => ['POST'],
            'login' => ['POST'],
            'forgot-password' => ['POST'],
            'logout' => ['POST'],
            'me' => ['GET'],
            'update-me' => ['PUT', 'PATCH'],
        ];
    }

    /**
     * Cria uma conta de cliente já ativa e devolve o token, para a app entrar logo.
     * Com erros de validação devolve o próprio formulário: o serializer do Yii
     * transforma-o em 422 com a lista de erros por campo.
     */
    public function actionRegister(): array|RegisterForm
    {
        $form = new RegisterForm();
        $form->load(Yii::$app->request->getBodyParams(), '');

        $user = $form->register();
        if ($user === null) {
            return $form;
        }

        Yii::$app->response->setStatusCode(201);
        return [
            'token' => $user->access_token,
            'user' => $this->userData($user),
        ];
    }

    /**
     * Aceita o nome de utilizador ou o e-mail no campo "username".
     */
    public function actionLogin(): array
    {
        $body = Yii::$app->request->getBodyParams();
        $login = trim((string) ($body['username'] ?? ''));
        $password = (string) ($body['password'] ?? '');
        if ($login === '' || $password === '') {
            throw new BadRequestHttpException('Indique o nome de utilizador (ou e-mail) e a palavra-passe.');
        }

        $user = User::findByUsernameOrEmail($login);
        if ($user === null || !$user->validatePassword($password)) {
            throw new UnauthorizedHttpException('Nome de utilizador ou palavra-passe incorretos.');
        }

        // Reutiliza o token se já existir, para não terminar a sessão noutro telemóvel
        if (empty($user->access_token)) {
            $user->generateAccessToken();
            $user->save(false, ['access_token']);
        }

        return [
            'token' => $user->access_token,
            'user' => $this->userData($user),
        ];
    }

    /**
     * Envia o e-mail com o link para escolher uma password nova, tal como o
     * "Esqueceu-se da password?" do site (o link abre a página do frontend).
     * A resposta é sempre a mesma, exista ou não conta com esse e-mail, para a API
     * não servir para descobrir que e-mails estão registados.
     */
    public function actionForgotPassword(): array|PasswordResetRequestForm
    {
        $form = new PasswordResetRequestForm();
        $form->load(Yii::$app->request->getBodyParams(), '');
        if (!$form->validate()) {
            return $form;
        }

        $form->sendEmail(Yii::$app->mailer, Yii::$app->params['supportEmail'], Yii::$app->name);

        return [
            'message' => 'Se existir uma conta com este e-mail, vai receber as instruções para recuperar a password.',
        ];
    }

    /**
     * Invalida o token: a app tem de fazer login outra vez (em todos os dispositivos).
     */
    public function actionLogout(): array
    {
        /** @var User $user */
        $user = Yii::$app->user->identity;
        $user->access_token = null;
        $user->save(false, ['access_token']);

        return ['ok' => true];
    }

    public function actionMe(): array
    {
        /** @var User $user */
        $user = Yii::$app->user->identity;
        return $this->userData($user);
    }

    /**
     * Cria (primeira vez) ou edita o perfil, com as mesmas regras do PerfilController do site.
     * O e-mail e o nome de utilizador não se mudam aqui.
     */
    public function actionUpdateMe(): array|UserProfile
    {
        /** @var User $user */
        $user = Yii::$app->user->identity;
        $profile = $user->userProfile ?? new UserProfile(['user_id' => $user->id]);
        $profile->scenario = UserProfile::SCENARIO_CLIENTE;

        // só estes campos: o user_id e o avatar nunca vêm do pedido
        $dados = array_intersect_key(
            Yii::$app->request->getBodyParams(),
            array_flip(['nome', 'telefone', 'n_contribuinte', 'data_nascimento', 'morada'])
        );
        // a app manda "" num campo vazio: na BD fica NULL, como no site
        $profile->setAttributes(array_map(static fn ($v) => $v === '' ? null : $v, $dados));
        $profile->user_id = $user->id;

        if (!$profile->save()) {
            return $profile; // o serializer transforma-o em 422 com os erros por campo
        }

        $user->populateRelation('userProfile', $profile);
        return $this->userData($user);
    }

    private function userData(User $user): array
    {
        $profile = $user->userProfile;
        return [
            'id' => $user->id,
            'username' => $user->username,
            'email' => $user->email,
            'nome' => $profile?->nome,
            'telefone' => $profile?->telefone,
            'morada' => $profile?->morada,
            'n_contribuinte' => $profile?->n_contribuinte,
            'data_nascimento' => $profile?->data_nascimento,
            // sem nome e telefone o site não deixa reservar
            'perfil_completo' => $profile !== null && $profile->isComplete(),
            // tópico MQTT das notificações deste utilizador (ver api/notificacoes)
            'mqtt_topic' => \common\models\Notificacao::topico($user->id),
        ];
    }
}
