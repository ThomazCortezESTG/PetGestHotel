<?php

namespace backend\modules\api\controllers;

use common\models\Animal;
use common\models\Booking;
use common\models\BookingAnimal;
use common\models\BookingAnimalQuarto;
use common\models\BookingAnimalServico;
use Yii;
use yii\data\ActiveDataProvider;
use yii\filters\AccessControl;
use yii\filters\auth\HttpBearerAuth;
use yii\rest\ActiveController;
use yii\web\BadRequestHttpException;
use yii\web\NotFoundHttpException;
use yii\web\ServerErrorHttpException;

class BookingController extends ActiveController
{
    public $modelClass = Booking::class;

    private const STATUS_ATIVOS = [
        Booking::STATUS_PENDENTE,
        Booking::STATUS_CONFIRMADA,
        Booking::STATUS_EM_CURSO,
    ];

    public function behaviors(): array
    {
        $behaviors = parent::behaviors();
        $behaviors['authenticator'] = ['class' => HttpBearerAuth::class];
        $behaviors['access'] = [
            'class' => AccessControl::class,
            'rules' => [
                [
                    'allow' => true,
                    'actions' => ['index', 'view', 'ativas', 'passadas'],
                    'roles' => ['viewOwnBooking'],
                ],
                [
                    'allow' => true,
                    'actions' => ['create'],
                    'roles' => ['createBooking'],
                ],
            ],
        ];
        return $behaviors;
    }

    public function actions(): array
    {
        $actions = parent::actions();
        unset($actions['create'], $actions['update'], $actions['delete']);

        $actions['index']['prepareDataProvider'] = fn () => new ActiveDataProvider([
            'query' => Booking::find()
                ->with('animais')
                ->where(['id_user' => Yii::$app->user->id]),
        ]);

        return $actions;
    }

    /** POST api/bookings */
    public function actionCreate()
    {
        $body = Yii::$app->request->getBodyParams();
        $userId = Yii::$app->user->id;

        if (empty($body['datainicio']) || empty($body['datafim']) || empty($body['animais'])) {
            throw new BadRequestHttpException('Campos obrigatórios em falta: datainicio, datafim ou animais.');
        }

        $transaction = Yii::$app->db->beginTransaction();

        try {
            $booking = new Booking();
            $booking->id_user = $userId;
            $booking->datainicio = $body['datainicio'];
            $booking->datafim = $body['datafim'];
            $booking->preco = $body['preco'] ?? 0; // Ou calcula o preço aqui no servidor
            $booking->status = Booking::STATUS_PENDENTE;

            if (!$booking->save()) {
                $transaction->rollBack();
                Yii::$app->response->statusCode = 422;
                return ['errors' => $booking->getErrors()];
            }

            foreach ($body['animais'] as $item) {
                $idAnimal = (int) ($item['id_animal'] ?? 0);
                $idQuarto = (int) ($item['id_quarto'] ?? 0);

                $animalExiste = Animal::find()
                    ->where(['id' => $idAnimal, 'id_user' => $userId])
                    ->exists();

                if (!$animalExiste) {
                    throw new BadRequestHttpException("O animal ID {$idAnimal} não é válido ou não pertence ao utilizador.");
                }

                //booking_animal_quarto
                $baQuarto = new BookingAnimalQuarto();
                $baQuarto->id_booking = $booking->id;
                $baQuarto->id_animal = $idAnimal;
                $baQuarto->id_quarto = $idQuarto;
                $baQuarto->datainicio = $booking->datainicio;
                $baQuarto->datafim = $booking->datafim;

                if (!$baQuarto->save()) {
                    $transaction->rollBack();
                    Yii::$app->response->statusCode = 422;
                    return ['errors' => $baQuarto->getErrors()];
                }

                if (!empty($item['servicos']) && is_array($item['servicos'])) {
                    foreach ($item['servicos'] as $idServico) {
                        $baServico = new BookingAnimalServico();
                        $baServico->id_booking_animal = $baQuarto->id;
                        $baServico->id_servico = (int) $idServico;

                        if (!$baServico->save()) {
                            $transaction->rollBack();
                            Yii::$app->response->statusCode = 422;
                            return ['errors' => $baServico->getErrors()];
                        }
                    }
                }
            }

            $transaction->commit();
            Yii::$app->response->statusCode = 201;
            return $booking;

        } catch (\Throwable $e) {
            $transaction->rollBack();
            if ($e instanceof BadRequestHttpException) {
                throw $e;
            }
            throw new ServerErrorHttpException('Erro ao criar reserva: ' . $e->getMessage());
        }
    }

    /** GET api/bookings/ativas */
    public function actionAtivas()
    {
        return new ActiveDataProvider([
            'query' => Booking::find()
                ->with('animais')
                ->where(['id_user' => Yii::$app->user->id])
                ->andWhere(['status' => self::STATUS_ATIVOS])
                ->orderBy(['datainicio' => SORT_ASC]),
            'pagination' => false,
        ]);
    }

    /** GET api/bookings/passadas */
    public function actionPassadas()
    {
        return new ActiveDataProvider([
            'query' => Booking::find()
                ->with('animais')
                ->where(['id_user' => Yii::$app->user->id])
                ->andWhere(['not in', 'status', self::STATUS_ATIVOS])
                ->orderBy(['datainicio' => SORT_DESC]),
            'pagination' => false,
        ]);
    }

    public function checkAccess($action, $model = null, $params = []): void
    {
        if ($model !== null && (int) $model->id_user !== (int) Yii::$app->user->id) {
            throw new NotFoundHttpException('Esta reserva não existe ou não é sua.');
        }
    }
}