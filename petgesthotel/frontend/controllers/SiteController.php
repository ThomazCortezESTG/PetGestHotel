<?php

declare(strict_types=1);

namespace frontend\controllers;

use common\models\Animal;
use common\models\Booking;
use common\models\LoginForm;
use common\models\Notificacao;
use frontend\models\ContactForm;
use frontend\models\PasswordResetRequestForm;
use frontend\models\ResendVerificationEmailForm;
use frontend\models\ResetPasswordForm;
use frontend\models\SignupForm;
use frontend\models\VerifyEmailForm;
use Yii;
use yii\base\InvalidArgumentException;
use yii\captcha\CaptchaAction;
use yii\filters\AccessControl;
use yii\filters\VerbFilter;
use yii\mail\MailerInterface;
use yii\web\BadRequestHttpException;
use yii\web\Controller;
use yii\web\ErrorAction;
use yii\web\Response;
use common\models\Avaliacao;

/**
 * Site controller
 */
class SiteController extends Controller
{
    public function __construct(
        $id,
        $module,
        private readonly MailerInterface $mailer,
        $config = [],
    ) {
        parent::__construct($id, $module, $config);
    }

    /**
     * {@inheritdoc}
     */
    public function behaviors(): array
    {
        return [
            'access' => [
                'class' => AccessControl::class,
                'only' => ['logout', 'signup'],
                'rules' => [
                    [
                        'actions' => ['signup'],
                        'allow' => true,
                        'roles' => ['?'],
                    ],
                    [
                        'actions' => ['logout'],
                        'allow' => true,
                        'roles' => ['@'],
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
            'captcha' => [
                'class' => CaptchaAction::class,
                'fixedVerifyCode' => YII_ENV_TEST ? 'testme' : null,
            ],
        ];
    }

    /**
     * Displays homepage.
     *
     * @return string
     */
    public function actionIndex(): string
    {
        $this->layout = 'landing';
        $user = Yii::$app->user;
        // o cliente com sessão tem a sua página inicial; visitantes e equipa veem a landing
        if (!$user->isGuest && !$user->can('accessBackend')) {
            return $this->render('home', $this->dadosHome((int) $user->id));
        }
        return $this->render('index', $this->dadosLanding());
    }

    /**
     * Apresentação do hotel (serviços, como funciona, a app, perguntas) para quem já tem conta:
     * a página inicial do cliente é a área pessoal, por isso os links do menu vêm para aqui.
     */
    public function actionHotel(): string|Response
    {
        if (Yii::$app->user->isGuest) {
            return $this->redirect(['index']); // para o visitante, a landing já é isto
        }
        $this->layout = 'landing';
        return $this->render('index', $this->dadosLanding());
    }

    /**
     * Avaliações visíveis para a landing page.
     */
    private function dadosLanding(): array
    {
        $query = Avaliacao::find()
            ->with(['user.userProfile'])
            ->where(['visivel' => true])
            ->orderBy(['created_at' => SORT_DESC]);

        return [
            'avaliacoes' => (clone $query)->limit(3)->all(),
            'totalAvaliacoes' => (int) $query->count(),
            'mediaAvaliacoes' => Avaliacao::mediaGeral(),
        ];
    }
    /**
     * Apresentação do hotel (serviços, como funciona, a app, perguntas) para quem já tem conta:
     * a página inicial do cliente é a área pessoal, por isso os links do menu vêm para aqui.
     */

    /**
     * Lugares livres por quarto entre duas datas (RF-FO-06 / RF-AM-13). Público: serve o formulário
     * de reserva e pode servir a app. GET entrada=AAAA-MM-DD, saida=AAAA-MM-DD, ignorar=id (opcional).
     *
     * Resposta: {"entrada": "...", "saida": "...", "quartos": [{"id", "categoria", "preco", "livres"}]}
     */
    public function actionDisponibilidade(string $entrada = '', string $saida = '', ?int $ignorar = null): Response
    {
        $res = Yii::$app->response;
        $res->format = Response::FORMAT_JSON;
        $valida = static fn (string $d): bool => (bool) preg_match('/^\d{4}-\d{2}-\d{2}$/', $d) && strtotime($d) !== false;
        if (!$valida($entrada) || !$valida($saida) || $saida <= $entrada) {
            $res->statusCode = 422;
            $res->data = ['erro' => 'Indique a entrada e a saída (AAAA-MM-DD), com a saída depois da entrada.'];
            return $res;
        }
        if ((new \DateTimeImmutable($entrada))->diff(new \DateTimeImmutable($saida))->days > 366) {
            $res->statusCode = 422;
            $res->data = ['erro' => 'A estadia não pode ter mais de um ano.'];
            return $res;
        }
        // só se pode descontar uma reserva própria (ao alterar um pedido)
        if ($ignorar !== null && (Yii::$app->user->isGuest || !Booking::find()->where(['id' => $ignorar, 'id_user' => Yii::$app->user->id])->exists())) {
            $ignorar = null;
        }

        $livres = \common\models\Quarto::lugaresLivres($entrada, $saida, $ignorar);
        $quartos = [];
        foreach (\common\models\Quarto::find()->orderBy(['preco' => SORT_ASC])->all() as $q) {
            $quartos[] = [
                'id' => (int) $q->id,
                'categoria' => $q->getNome(),
                'preco' => (float) $q->preco,
                'livres' => $livres[(int) $q->id] ?? 0,
            ];
        }
        $res->data = ['entrada' => $entrada, 'saida' => $saida, 'quartos' => $quartos];
        return $res;
    }

    /**
     * Página inicial do cliente: estadias a decorrer (com o diário de hoje), a próxima reserva,
     * as últimas notificações e os animais.
     */
    private function dadosHome(int $id): array
    {
        $identity = Yii::$app->user->identity;
        $comLinhas = ['bookingAnimalQuartos.animal.racaPrincipal', 'bookingAnimalQuartos.quarto', 'conversa.colaborador.userProfile'];

        $emCurso = Booking::find()
            ->with($comLinhas)
            ->where(['id_user' => $id, 'status' => Booking::STATUS_EM_CURSO])
            ->orderBy(['datainicio' => SORT_ASC])
            ->all();

        $proxima = Booking::find()
            ->with($comLinhas)
            ->where(['id_user' => $id, 'status' => [Booking::STATUS_PENDENTE, Booking::STATUS_CONFIRMADA]])
            ->andWhere(['>=', 'datafim', date('Y-m-d')])
            ->orderBy(['datainicio' => SORT_ASC])
            ->one();

        return [
            'user' => $identity,
            'profile' => $identity->userProfile,
            'animais' => Animal::find()->with('racaPrincipal')->where(['id_user' => $id])->orderBy(['nome' => SORT_ASC])->all(),
            'emCurso' => $emCurso,
            'proxima' => $proxima,
            'notificacoes' => Notificacao::recentes($id, 5),
            'temReservas' => Booking::find()->where(['id_user' => $id])->exists(),
        ];
    }

    /**
     * Logs in a user.
     *
     * @return string|Response
     */
    public function actionLogin(): string|Response
    {
        $this->layout = 'auth';

        if (!Yii::$app->user->isGuest) {
            return $this->goHome();
        }

        $model = new LoginForm();

        if ($model->load(Yii::$app->request->post()) && $model->login()) {
            // Cliente sem perfil completo vai primeiro preenchê-lo (requisito: redirecionar para a criação do perfil após o registo)
            $profile = Yii::$app->user->identity->userProfile;
            if (!Yii::$app->user->can('accessBackend') && ($profile === null || !$profile->isComplete())) {
                Yii::$app->session->setFlash('info', 'Bem-vindo! Falta só completar o seu perfil.');
                return $this->redirect(['/perfil/update']);
            }
            // volta para onde ia (ex.: a reserva pedida na landing, com as datas); senão, a página inicial
            return $this->goBack();
        }

        $model->password = '';

        return $this->render('login', [
            'model' => $model,
        ]);
    }

    /**
     * Logs out the current user.
     *
     * @return Response
     */
    public function actionLogout(): Response
    {
        Yii::$app->user->logout();

        return $this->goHome();
    }

    /**
     * Displays contact page.
     *
     * @return string|Response
     */
    public function actionContact(): string|Response
    {
        $this->layout = 'landing';
        $model = new ContactForm();

        if ($model->load(Yii::$app->request->post()) && $model->validate()) {
            $sent = $model->sendEmail(
                $this->mailer,
                Yii::$app->params['adminEmail'],
                Yii::$app->params['senderEmail'],
                Yii::$app->params['senderName'],
            );

            if ($sent) {
                Yii::$app->session->setFlash('success', 'Obrigado pela mensagem! Vamos responder para o seu email o mais depressa possível.');
            } else {
                Yii::$app->session->setFlash('error', 'Não foi possível enviar a mensagem. Tente novamente ou ligue-nos.');
            }

            return $this->refresh();
        }

        return $this->render('contact', [
            'model' => $model,
        ]);
    }

    /**
     * Displays about page.
     *
     * @return string
     */
    public function actionAbout(): string
    {
        $this->layout = 'landing';
        return $this->render('about');
    }

    /**
     * Signs user up.
     *
     * @return string|Response
     */
    public function actionSignup(): string|Response
    {
        $this->layout = 'auth';

        $model = new SignupForm();

        if ($model->load(Yii::$app->request->post())) {
            $signed = $model->signup(
                $this->mailer,
                Yii::$app->params['supportEmail'],
                Yii::$app->name,
            );

            if ($signed) {
                Yii::$app->session->setFlash('success', 'Obrigado por se registar! Verifique a sua caixa de correio para confirmar o e-mail.');
                return $this->redirect(['site/login']);
            }

            // a conta foi criada, mas o e-mail falhou: sem isto o utilizador ficava preso em "nome já usado"
            if ($signed === false) {
                Yii::$app->session->setFlash('error', 'Não foi possível enviar o e-mail de confirmação. Tente reenviá-lo aqui.');
                return $this->redirect(['site/resend-verification-email']);
            }
        }

        return $this->render('signup', [
            'model' => $model,
        ]);
    }

    /**
     * Requests password reset.
     *
     * @return string|Response
     */
    public function actionRequestPasswordReset(): string|Response
    {
        $this->layout = 'auth';

        $model = new PasswordResetRequestForm();

        if ($model->load(Yii::$app->request->post()) && $model->validate()) {
            // a mensagem é sempre a mesma, para não revelar se o e-mail tem conta
            $model->sendEmail(
                $this->mailer,
                Yii::$app->params['supportEmail'],
                Yii::$app->name,
            );

            Yii::$app->session->setFlash('success', 'Se existir uma conta com este e-mail, vai receber as instruções para recuperar a password.');

            return $this->redirect(['site/login']);
        }

        return $this->render('requestPasswordResetToken', [
            'model' => $model,
        ]);
    }

    /**
     * Resets password.
     *
     * @param string $token
     * @return string|Response
     * @throws BadRequestHttpException
     */
    public function actionResetPassword(string $token): string|Response
    {
        $this->layout = 'auth';

        try {
            $model = new ResetPasswordForm($token);
        } catch (InvalidArgumentException $e) {
            throw new BadRequestHttpException($e->getMessage());
        }

        if ($model->load(Yii::$app->request->post()) && $model->validate() && $model->resetPassword()) {
            Yii::$app->session->setFlash('success', 'A nova password foi guardada.');

            return $this->redirect(['site/login']);
        }

        return $this->render('resetPassword', [
            'model' => $model,
        ]);
    }

    /**
     * Verify email address
     *
     * @param string $token
     * @return Response
     * @throws BadRequestHttpException
     */
    public function actionVerifyEmail(string $token): Response
    {
        try {
            $model = new VerifyEmailForm($token);
        } catch (InvalidArgumentException $e) {
            throw new BadRequestHttpException($e->getMessage());
        }

        if ($model->verifyEmail()) {
            $model->sendWelcomeEmail($this->mailer, Yii::$app->params['supportEmail'], Yii::$app->name);
            Yii::$app->session->setFlash('success', 'O seu e-mail foi confirmado!');
            return $this->redirect(['site/login']);
        }

        Yii::$app->session->setFlash('error', 'Não foi possível confirmar a sua conta com este link.');
        return $this->goHome();
    }

    /**
     * Resend verification email
     *
     * @return string|Response
     */
    public function actionResendVerificationEmail(): string|Response
    {
        $this->layout = 'auth';

        $model = new ResendVerificationEmailForm();

        if ($model->load(Yii::$app->request->post()) && $model->validate()) {
            // a mensagem é sempre a mesma, para não revelar se o e-mail tem conta
            $model->sendEmail(
                $this->mailer,
                Yii::$app->params['supportEmail'],
                Yii::$app->name,
            );

            Yii::$app->session->setFlash('success', 'Se existir uma conta por confirmar com este e-mail, vai receber um novo link de confirmação.');

            return $this->redirect(['site/login']);
        }

        return $this->render('resendVerificationEmail', [
            'model' => $model,
        ]);
    }
}
