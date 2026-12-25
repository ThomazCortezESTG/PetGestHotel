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
                    'actions' => ['create', 'update', 'cancelar'],
                    'roles' => ['createBooking'],
                ],
            ],
        ];
        return $behaviors;
    }

    public function actions(): array
    {
        $actions = parent::actions();
        unset($actions['view'], $actions['create'], $actions['update'], $actions['delete']);

        $actions['index']['prepareDataProvider'] = fn () => new ActiveDataProvider([
            'query' => Booking::find()
                ->with('animais')
                ->where(['id_user' => Yii::$app->user->id]),
        ]);

        return $actions;
    }

    public function actionView($id)
    {
        $userId = Yii::$app->user->id;
        $booking = Booking::findOne(['id' => (int) $id, 'id_user' => $userId]);

        if (!$booking) {
            throw new NotFoundHttpException('Esta reserva não existe ou não é sua.');
        }

        $baQuartos = BookingAnimalQuarto::find()
            ->where(['id_booking' => $booking->id])
            ->all();

        $animais = [];
        foreach ($baQuartos as $baq) {
            $animal = Animal::findOne($baq->id_animal);
            $servicosIds = BookingAnimalServico::find()
                ->select('id_servico')
                ->where(['id_booking_animal' => $baq->id])
                ->column();

            $animais[] = [
                'id_animal' => (int) $baq->id_animal,
                'nome' => $animal ? $animal->nome : null,
                'id_quarto' => (int) $baq->id_quarto,
                'servicos' => array_map('intval', $servicosIds),
            ];
        }

        return [
            'id' => (int) $booking->id,
            'id_user' => (int) $booking->id_user,
            'datainicio' => $booking->datainicio,
            'datafim' => $booking->datafim,
            'preco' => (float) $booking->preco,
            'status' => $booking->status,
            'motivo_rejeicao' => $booking->motivo_rejeicao,
            'animais' => $animais,
        ];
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
            $booking->calcularPreco();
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

    public function actionUpdate($id)
    {
        $userId = Yii::$app->user->id;
        $booking = Booking::findOne(['id' => $id, 'id_user' => $userId]);

        if (!$booking) {
            throw new \yii\web\NotFoundHttpException('Reserva não encontrada.');
        }

        if ($booking->status !== Booking::STATUS_PENDENTE) {
            throw new BadRequestHttpException('Apenas reservas pendentes podem ser editadas.');
        }

        $body = Yii::$app->request->getBodyParams();

        if (empty($body['datainicio']) || empty($body['datafim']) || empty($body['animais'])) {
            throw new BadRequestHttpException('Campos obrigatórios em falta: datainicio, datafim ou animais.');
        }

        $transaction = Yii::$app->db->beginTransaction();

        try {
            $booking->datainicio = $body['datainicio'];
            $booking->datafim = $body['datafim'];

            if (!$booking->save()) {
                $transaction->rollBack();
                Yii::$app->response->statusCode = 422;
                return ['errors' => $booking->getErrors()];
            }

            // Apagar serviços e quartos/animais antigos desta reserva
            $baQuartosAntigos = BookingAnimalQuarto::find()
                ->select('id')
                ->where(['id_booking' => $booking->id])
                ->column();

            if (!empty($baQuartosAntigos)) {
                BookingAnimalServico::deleteAll(['id_booking_animal' => $baQuartosAntigos]);
                BookingAnimalQuarto::deleteAll(['id_booking' => $booking->id]);
            }

            // Inserir novamente os animais, quartos e serviços enviados
            foreach ($body['animais'] as $item) {
                $idAnimal = (int) ($item['id_animal'] ?? 0);
                $idQuarto = (int) ($item['id_quarto'] ?? 0);

                $animalExiste = Animal::find()
                    ->where(['id' => $idAnimal, 'id_user' => $userId])
                    ->exists();

                if (!$animalExiste) {
                    throw new BadRequestHttpException("O animal ID {$idAnimal} não é válido ou não pertence ao utilizador.");
                }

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
            $booking->calcularPreco();
            $transaction->commit();
            Yii::$app->response->statusCode = 200;
            return $booking;

        } catch (\Throwable $e) {
            $transaction->rollBack();
            if ($e instanceof BadRequestHttpException) {
                throw $e;
            }
            throw new ServerErrorHttpException('Erro ao atualizar reserva: ' . $e->getMessage());
        }
    }

    /** POST api/bookings/{id}/cancelar */
    public function actionCancelar($id)
    {
        $booking = Booking::findOne(['id' => $id, 'id_user' => Yii::$app->user->id]);

        if (!$booking) {
            throw new NotFoundHttpException('Reserva não encontrada.');
        }

        if (!$booking->cancelar()) {
            $erros = $booking->getFirstErrors();
            $msg = reset($erros) ?: 'Não foi possível cancelar a reserva.';
            throw new BadRequestHttpException($msg);
        }

        Yii::$app->response->statusCode = 200;
        return $booking;
    }
}