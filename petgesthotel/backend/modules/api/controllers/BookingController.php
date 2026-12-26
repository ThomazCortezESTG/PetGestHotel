<?php

namespace backend\modules\api\controllers;

use common\models\Animal;
use common\models\Booking;
use common\models\BookingAnimalQuarto;
use common\models\BookingAnimalServico;
use common\models\Quarto;
use Yii;
use yii\data\ActiveDataProvider;
use yii\filters\AccessControl;
use yii\filters\auth\HttpBearerAuth;
use yii\rest\ActiveController;
use yii\web\BadRequestHttpException;
use yii\web\ConflictHttpException;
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
                [
                    'allow' => true,
                    'actions' => ['delete'],
                    'roles' => ['cancelOwnBooking'],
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

        return [
            'id' => (int) $booking->id,
            'id_user' => (int) $booking->id_user,
            'datainicio' => $booking->datainicio,
            'datafim' => $booking->datafim,
            'preco' => (float) $booking->preco,
            'status' => $booking->status,
            'status_label' => $booking->getStatusLabel(),
            'motivo_rejeicao' => $booking->motivo_rejeicao,
            'pode_cancelar' => $booking->podeSerCanceladaPeloCliente(),
            'animais' => $booking->toArray(['animais'])['animais'],
        ];
    }

    /**
     * POST api/bookings e PUT api/bookings/{id} recebem o mesmo corpo:
     * {"datainicio": "AAAA-MM-DD", "datafim": "AAAA-MM-DD",
     *  "animais": [{"id_animal", "id_quarto", "servicos": [ids], "datainicio"?, "datafim"?}]}
     *
     * As datas dentro de um animal são opcionais (só quando ele não fica a estadia toda).
     * Dados inválidos: 422 [{"field": "...", "message": "..."}], como no resto da API.
     */
    public function actionCreate()
    {
        $booking = new Booking([
            'id_user' => Yii::$app->user->id,
            'status' => Booking::STATUS_PENDENTE,
        ]);
        return $this->guardar($booking);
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

    /**
     * PUT api/bookings/{id}: só enquanto está pendente.
     * A lista "animais" substitui a que estava: um animal que não venha no pedido sai da reserva.
     */
    public function actionUpdate($id)
    {
        $booking = Booking::findOne(['id' => (int) $id, 'id_user' => Yii::$app->user->id]);

        if (!$booking) {
            throw new NotFoundHttpException('Reserva não encontrada.');
        }
        if (!$booking->podeSerEditadaPeloCliente()) {
            throw new BadRequestHttpException('Apenas reservas pendentes podem ser editadas.');
        }
        return $this->guardar($booking);
    }

    /**
     * Valida e grava a reserva com as mesmas regras do site (frontend BookingController::guardar):
     * o animal não pode ter outra reserva nesses dias e tem de haver lugar no quarto.
     * Devolve a reserva gravada, ou os erros (422) sem gravar nada.
     */
    private function guardar(Booking $booking)
    {
        $nova = $booking->isNewRecord;
        $body = Yii::$app->request->getBodyParams();

        if (empty($body['datainicio']) || empty($body['datafim']) || empty($body['animais']) || !is_array($body['animais'])) {
            throw new BadRequestHttpException('Campos obrigatórios em falta: datainicio, datafim ou animais.');
        }
        if (!self::dataValida($body['datainicio']) || !self::dataValida($body['datafim'])) {
            return $this->invalido('datainicio', 'As datas têm de estar no formato AAAA-MM-DD.');
        }

        $booking->datainicio = $body['datainicio'];
        $booking->datafim = $body['datafim'];
        if (!$booking->validate()) {
            return $booking; // o serializer do Yii responde 422 com o erro de cada campo
        }

        $transaction = Yii::$app->db->beginTransaction();
        try {
            $erro = $this->gravarComAnimais($booking, $body['animais'], $nova);
            if ($erro !== null) {
                $transaction->rollBack();
                return $erro;
            }
            $transaction->commit();
        } catch (\Throwable $e) {
            $transaction->rollBack();
            Yii::error($e, __METHOD__);
            throw new ServerErrorHttpException('Não foi possível guardar a reserva. Tente novamente.');
        }

        Yii::$app->response->statusCode = $nova ? 201 : 200;
        return Booking::findOne($booking->id);
    }

    /** A parte de guardar() que corre dentro da transação. Devolve null se correu bem, ou os erros. */
    private function gravarComAnimais(Booking $booking, array $itens, bool $nova): ?array
    {
        $linhas = [];
        foreach ($itens as $item) {
            $idAnimal = (int) ($item['id_animal'] ?? 0);
            if (isset($linhas[$idAnimal])) {
                return $this->invalido('animais', 'O mesmo animal aparece duas vezes na reserva.');
            }
            $linhas[$idAnimal] = [
                'quarto' => (int) ($item['id_quarto'] ?? 0),
                'servicos' => array_unique(array_map('intval', (array) ($item['servicos'] ?? []))),
                'inicio' => ($item['datainicio'] ?? null) ?: $booking->datainicio,
                'fim' => ($item['datafim'] ?? null) ?: $booking->datafim,
            ];
        }

        // tranca os animais (os novos e os que já lá estavam): dois pedidos ao mesmo tempo esperam um pelo outro
        $antigos = $nova ? [] : BookingAnimalQuarto::find()
            ->select(['id_animal', 'id'])->where(['id_booking' => $booking->id])->indexBy('id')->column();
        Booking::bloquearAnimais(array_merge(array_keys($linhas), $antigos));

        // o hotel pode ter respondido enquanto o cliente editava
        if (!$nova && Booking::find()->select('status')->where(['id' => $booking->id])->scalar() !== Booking::STATUS_PENDENTE) {
            return $this->invalido('status', 'O hotel já respondeu a esta reserva, por isso já não pode ser alterada.');
        }

        $nomes = Animal::find()->select(['nome', 'id'])
            ->where(['id' => array_keys($linhas), 'id_user' => Yii::$app->user->id])
            ->indexBy('id')->column();

        $datas = [];
        $pedidos = [];
        foreach ($linhas as $idAnimal => $l) {
            if (!isset($nomes[$idAnimal])) {
                return $this->invalido('animais', 'Um dos animais não existe ou não é seu.');
            }
            if (!self::dataValida($l['inicio']) || !self::dataValida($l['fim']) || $l['fim'] <= $l['inicio']
                || $l['inicio'] < $booking->datainicio || $l['fim'] > $booking->datafim) {
                return $this->invalido('animais', 'As datas de ' . $nomes[$idAnimal] . ' têm de ficar dentro das datas da reserva.');
            }
            $datas[$idAnimal] = [$l['inicio'], $l['fim']];
            $pedidos[] = [$l['quarto'], $l['inicio'], $l['fim']];
        }

        $ignorar = $nova ? null : (int) $booking->id;
        if ($conflitos = Booking::sobreposicoes($datas, $ignorar)) {
            return $this->invalido('animais', implode(' ', $conflitos));
        }
        if ($semLugar = Quarto::semLugar($pedidos, $ignorar)) {
            return $this->invalido('id_quarto', $semLugar . ' Escolha outro quarto ou outras datas.');
        }

        if (!$booking->save(false)) {
            throw new \RuntimeException('A reserva não foi gravada.');
        }

        // apaga as linhas antigas e volta a criá-las (os serviços primeiro, por causa da chave estrangeira)
        if ($antigos !== []) {
            BookingAnimalServico::deleteAll(['id_booking_animal' => array_keys($antigos)]);
            BookingAnimalQuarto::deleteAll(['id_booking' => $booking->id]);
        }
        foreach ($linhas as $idAnimal => $l) {
            $proprias = $l['inicio'] !== $booking->datainicio || $l['fim'] !== $booking->datafim;
            $baQuarto = new BookingAnimalQuarto([
                'id_booking' => $booking->id,
                'id_animal' => $idAnimal,
                'id_quarto' => $l['quarto'],
                'datainicio' => $proprias ? $l['inicio'] : null,
                'datafim' => $proprias ? $l['fim'] : null,
            ]);
            if (!$baQuarto->save()) {
                return $this->invalido('id_quarto', 'Escolha um quarto válido.');
            }
            foreach ($l['servicos'] as $idServico) {
                $baServico = new BookingAnimalServico([
                    'id_booking_animal' => $baQuarto->id,
                    'id_servico' => $idServico,
                ]);
                if (!$baServico->save()) {
                    return $this->invalido('servicos', 'Um dos serviços escolhidos já não existe.');
                }
            }
        }
        $booking->calcularPreco();
        return null;
    }

    /** Resposta 422 no formato que o Yii usa para erros de validação (e que a app sabe ler). */
    private function invalido(string $campo, string $mensagem): array
    {
        Yii::$app->response->statusCode = 422;
        return [['field' => $campo, 'message' => $mensagem]];
    }

    private static function dataValida($data): bool
    {
        if (!is_string($data)) {
            return false;
        }
        $d = \DateTimeImmutable::createFromFormat('!Y-m-d', $data);
        return $d !== false && $d->format('Y-m-d') === $data;
    }

    /**
     * DELETE api/bookings/{id}: apaga de vez um pedido a que o hotel ainda não respondeu (204).
     * Depois da resposta a reserva tem conversa e histórico: já só se pode cancelar (409).
     */
    public function actionDelete($id): void
    {
        $booking = Booking::findOne(['id' => (int) $id, 'id_user' => Yii::$app->user->id]);
        if (!$booking) {
            throw new NotFoundHttpException('Esta reserva não existe ou não é sua.');
        }

        $transaction = Yii::$app->db->beginTransaction();
        try {
            // tranca os animais e volta a ler o estado: o hotel pode estar a aceitar neste momento
            Booking::bloquearAnimais(array_map(static fn ($l) => (int) $l->id_animal, $booking->bookingAnimalQuartos));
            $booking->refresh();
            if ($booking->status !== Booking::STATUS_PENDENTE) {
                throw new ConflictHttpException('O hotel já respondeu a esta reserva, por isso não pode ser apagada.');
            }
            if ($booking->delete() === false) {
                throw new ServerErrorHttpException('Não foi possível apagar a reserva. Tente novamente.');
            }
            $transaction->commit();
        } catch (\Throwable $e) {
            $transaction->rollBack();
            throw $e;
        }

        Yii::$app->response->statusCode = 204;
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