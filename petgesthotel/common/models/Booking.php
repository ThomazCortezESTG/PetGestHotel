<?php

namespace common\models;

use common\components\ChatStorage;
use Yii;

/**
 * This is the model class for table "booking".
 *
 * Ciclo de vida (constantes STATUS_*):
 *   pendente ──> confirmada ──> em_curso ──> concluida
 *       │             │
 *       └> rejeitada  └> cancelada
 *
 * Quando passa a "confirmada" (por confirmar() ou por qualquer save que mude o estado),
 * abre-se a conversa do chat com o cliente (ver afterSave e common\models\Conversa).
 * ATENÇÃO: se voltarem a gerar este modelo com o Gii, mantenham a parte do chat (marcada abaixo).
 *
 * @property int $id
 * @property string $datainicio
 * @property string $datafim
 * @property float|null $preco
 * @property string|null $status
 * @property string|null $motivo_rejeicao preenchido pelo hotel ao rejeitar
 * @property int $id_user
 * @property string|null $stripe_session_id última sessão de pagamento online (ver common\components\Stripe)
 *
 * @property BookingAnimalQuarto[] $bookingAnimalQuartos
 * @property User $user
 * @property Animal[] $animais
 * @property Conversa|null $conversa
 * @property Fatura|null $fatura
 * @property-read int $noites
 */
class Booking extends \yii\db\ActiveRecord
{
    public const STATUS_PENDENTE = 'pendente';     // pedido do cliente, à espera do hotel
    public const STATUS_CONFIRMADA = 'confirmada'; // aceite por um colaborador (abre o chat)
    public const STATUS_EM_CURSO = 'em_curso';     // check-in feito: o animal está no hotel
    public const STATUS_CONCLUIDA = 'concluida';   // check-out feito
    public const STATUS_REJEITADA = 'rejeitada';   // recusada pelo hotel
    public const STATUS_CANCELADA = 'cancelada';   // cancelada pelo cliente

    /**
     * {@inheritdoc}
     */
    public static function tableName()
    {
        return 'booking';
    }

    /**
     * Estados e o texto que se mostra ao utilizador.
     */
    public static function statusLabels(): array
    {
        return [
            self::STATUS_PENDENTE => 'Pendente',
            self::STATUS_CONFIRMADA => 'Confirmada',
            self::STATUS_EM_CURSO => 'Em curso',
            self::STATUS_CONCLUIDA => 'Concluída',
            self::STATUS_REJEITADA => 'Rejeitada',
            self::STATUS_CANCELADA => 'Cancelada',
        ];
    }

    public function getStatusLabel(): string
    {
        return self::statusLabels()[$this->status] ?? (string) $this->status;
    }

    /**
     * {@inheritdoc}
     */
    public function rules()
    {
        return [
            [['preco'], 'default', 'value' => null],
            [['status'], 'default', 'value' => self::STATUS_PENDENTE],
            [['datainicio', 'datafim', 'id_user'], 'required'],
            [['datainicio', 'datafim'], 'safe'],
            [['preco'], 'number'],
            [['id_user'], 'integer'],
            [['status'], 'string', 'max' => 30],
            [['status'], 'in', 'range' => array_keys(self::statusLabels())],

            // A data de início tem de ser hoje ou posterior
            ['datainicio', 'compare', 'compareValue' => date('Y-m-d'), 'operator' => '>=', 'type' => 'string',
                'message' => 'A data de início não pode ser anterior a hoje.'],

            ['datafim', 'compare', 'compareAttribute' => 'datainicio', 'operator' => '>', 'type' => 'string',
                'message' => 'A data de fim tem de ser posterior à data de início.'],
        ];
    }

    /**
     * {@inheritdoc}
     */
    public function attributeLabels()
    {
        return [
            'id' => 'ID',
            'datainicio' => 'Datainicio',
            'datafim' => 'Datafim',
            'preco' => 'Preco',
            'status' => 'Status',
            'id_user' => 'Id User',
        ];
    }

    /**
     * Gets query for [[BookingAnimalQuartos]].
     *
     * @return \yii\db\ActiveQuery
     */
    public function getBookingAnimalQuartos()
    {
        return $this->hasMany(BookingAnimalQuarto::class, ['id_booking' => 'id']);
    }

    /**
     * Gets query for [[User]].
     *
     * @return \yii\db\ActiveQuery
     */
    public function getUser()
    {
        return $this->hasOne(User::class, ['id' => 'id_user']);
    }

    /**
     * Preço = para cada animal, (preço do quarto × noites desse animal) + os serviços desse animal.
     * As noites de cada animal são as datas dele, ou as da reserva se não tiver datas próprias.
     */
    public function calcularPreco()
    {
        $linhas = BookingAnimalQuarto::find()
            ->with(['quarto', 'servicos'])
            ->where(['id_booking' => $this->id])
            ->all();

        $total = 0.0;
        foreach ($linhas as $l) {
            $l->populateRelation('booking', $this);
            $total += (float) ($l->quarto->preco ?? 0) * $l->getNoites();
            foreach ($l->servicos as $s) {
                $total += (float) $s->preco;
            }
        }

        $this->preco = $total;
        $this->save(false, ['preco']);
    }

    /**
     * Animais que já estão noutra reserva ativa (pendente, confirmada ou em curso) em dias que se sobrepõem.
     * O dia de saída fica livre: sair a dia 5 e entrar noutra estadia a dia 5 não é sobreposição.
     *
     * @param array $animais [id_animal => [entrada, saida]] (datas Y-m-d)
     * @param int|null $ignorar id da reserva a ignorar (a própria, ao editar ou aceitar)
     * @return array [id_animal => 'O Bobi já tem a reserva de 28 nov a 2 dez nesses dias.']
     */
    public static function sobreposicoes(array $animais, ?int $ignorar = null): array
    {
        if ($animais === []) {
            return [];
        }
        $linhas = (new \yii\db\Query())
            ->select([
                'baq.id_animal',
                'a.nome',
                'b.id',
                'entrada' => 'COALESCE(baq.datainicio, b.datainicio)',
                'saida' => 'COALESCE(baq.datafim, b.datafim)',
            ])
            ->from(['baq' => BookingAnimalQuarto::tableName()])
            ->innerJoin(['b' => self::tableName()], 'b.id = baq.id_booking')
            ->innerJoin(['a' => Animal::tableName()], 'a.id = baq.id_animal')
            ->where(['baq.id_animal' => array_keys($animais)])
            ->andWhere(['b.status' => [self::STATUS_PENDENTE, self::STATUS_CONFIRMADA, self::STATUS_EM_CURSO]])
            ->andFilterWhere(['<>', 'b.id', $ignorar])
            ->all();

        $fmt = Yii::$app->formatter;
        $conflitos = [];
        foreach ($linhas as $l) {
            [$entrada, $saida] = $animais[$l['id_animal']];
            if ($l['entrada'] < $saida && $l['saida'] > $entrada && !isset($conflitos[$l['id_animal']])) {
                $conflitos[$l['id_animal']] = $l['nome'] . ' já tem a reserva de '
                    . $fmt->asDate($l['entrada'], 'd MMM') . ' a ' . $fmt->asDate($l['saida'], 'd MMM')
                    . ' nesses dias.';
            }
        }
        return $conflitos;
    }

    /**
     * Sobreposições dos animais desta reserva com outras reservas ativas (usado ao aceitar no back-office).
     */
    public function sobreposicoesComOutras(): array
    {
        $animais = [];
        foreach ($this->bookingAnimalQuartos as $l) {
            $animais[$l->id_animal] = [$l->getEntrada(), $l->getSaida()];
        }
        return self::sobreposicoes($animais, $this->id);
    }

    /**
     * Tranca as linhas destes animais até ao fim da transação (SELECT ... FOR UPDATE).
     * Dois pedidos ao mesmo tempo para o mesmo animal (ex.: duplo clique em "Enviar") esperam um pelo outro,
     * por isso o segundo já vê a reserva do primeiro quando verifica as sobreposições.
     * Tem de ser chamado dentro de uma transação.
     */
    public static function bloquearAnimais(array $ids): void
    {
        $ids = array_values(array_unique(array_map('intval', $ids)));
        if ($ids === []) {
            return;
        }
        $db = Yii::$app->db;
        $q = (new \yii\db\Query())->select('id')->from(Animal::tableName())->where(['id' => $ids])->orderBy(['id' => SORT_ASC]);
        [$sql, $params] = $db->getQueryBuilder()->build($q);
        $db->createCommand($sql . ' FOR UPDATE', $params)->queryColumn();
    }

    /**
     * Animais desta reserva que ainda estão no hotel noutra reserva (em curso, sem check-out).
     *
     * @return array [id_animal => 'A Luna ainda está no hotel (reserva #17). Faça primeiro o check-out dessa estadia.']
     */
    public function animaisNoHotelNoutra(): array
    {
        $ids = array_map(static fn ($l) => (int) $l->id_animal, $this->bookingAnimalQuartos);
        if ($ids === []) {
            return [];
        }
        $linhas = (new \yii\db\Query())
            ->select(['baq.id_animal', 'a.nome', 'b.id'])
            ->from(['baq' => BookingAnimalQuarto::tableName()])
            ->innerJoin(['b' => self::tableName()], 'b.id = baq.id_booking')
            ->innerJoin(['a' => Animal::tableName()], 'a.id = baq.id_animal')
            ->where(['baq.id_animal' => $ids, 'b.status' => self::STATUS_EM_CURSO])
            ->andWhere(['<>', 'b.id', (int) $this->id])
            ->all();

        $noHotel = [];
        foreach ($linhas as $l) {
            $noHotel[$l['id_animal']] ??= $l['nome'] . ' ainda está no hotel (reserva #' . $l['id']
                . '). Faça primeiro o check-out dessa estadia.';
        }
        return $noHotel;
    }

    /**
     * Corre $passo numa transação com os animais da reserva trancados e o estado lido de novo da BD
     * (assim dois colaboradores a aceitar ou a fazer check-in ao mesmo tempo não passam os dois).
     */
    private function comAnimaisBloqueados(callable $passo): bool
    {
        $t = Yii::$app->db->beginTransaction();
        try {
            self::bloquearAnimais(array_map(static fn ($l) => (int) $l->id_animal, $this->bookingAnimalQuartos));
            $estado = self::find()->select('status')->where(['id' => $this->id])->scalar();
            if ($estado !== false) {
                $this->status = $estado;
                $this->setOldAttribute('status', $estado);
            }
            $ok = (bool) $passo();
            $ok ? $t->commit() : $t->rollBack();
            return $ok;
        } catch (\Throwable $e) {
            $t->rollBack();
            throw $e;
        }
    }

    // ===================================================================== chat (não apagar)

    /**
     * Animais da reserva (através de booking_animal_quarto).
     *
     * @return \yii\db\ActiveQuery
     */
    public function getAnimais()
    {
        return $this->hasMany(Animal::class, ['id' => 'id_animal'])
            ->via('bookingAnimalQuartos');
    }

    /**
     * Conversa do chat desta reserva (existe a partir da confirmação).
     *
     * @return \yii\db\ActiveQuery
     */
    public function getConversa()
    {
        return $this->hasOne(Conversa::class, ['id_booking' => 'id']);
    }

    /** Quem confirmou (só durante o save, para abrir a conversa com o responsável certo). */
    private ?int $confirmadaPor = null;

    /**
     * Mudanças de estado que o hotel pode fazer no back-office: [estado atual => [estados seguintes]].
     */
    public static function transicoes(): array
    {
        return [
            self::STATUS_PENDENTE => [self::STATUS_CONFIRMADA, self::STATUS_REJEITADA],
            self::STATUS_CONFIRMADA => [self::STATUS_EM_CURSO],
            self::STATUS_EM_CURSO => [self::STATUS_CONCLUIDA],
        ];
    }

    public function podePassarPara(string $estado): bool
    {
        return in_array($estado, self::transicoes()[$this->status] ?? [], true);
    }

    /**
     * Aceita a reserva. $idColaborador fica responsável pela conversa com o cliente
     * (por omissão, quem aceita; no back-office pode escolher-se outra pessoa).
     */
    public function confirmar(int $idColaborador): bool
    {
        if (!Conversa::podeSerResponsavel($idColaborador)) {
            $this->addError('status', 'O responsável tem de ser um colaborador ativo.');
            return false;
        }
        return $this->comAnimaisBloqueados(function () use ($idColaborador): bool {
            // o mesmo animal não pode estar em duas estadias ao mesmo tempo
            if ($conflitos = $this->sobreposicoesComOutras()) {
                $this->addError('status', 'Não pode aceitar: ' . implode(' ', $conflitos));
                return false;
            }
            // capacidade (RF-FO-06): os pendentes não ocupam lugar, por isso volta a verificar-se ao aceitar
            $pedidos = array_map(static fn ($l) => [(int) $l->id_quarto, $l->getEntrada(), $l->getSaida()], $this->bookingAnimalQuartos);
            if ($semLugar = Quarto::semLugar($pedidos, (int) $this->id)) {
                $this->addError('status', 'Não pode aceitar: ' . $semLugar);
                return false;
            }
            if (!$this->mudarEstado(self::STATUS_CONFIRMADA)) {
                return false;
            }
            $this->confirmadaPor = $idColaborador;
            return $this->save(false, ['status']);
        });
    }

    public function rejeitar(string $motivo): bool
    {
        if (!mb_check_encoding($motivo, 'UTF-8')) {
            $motivo = mb_convert_encoding($motivo, 'UTF-8', 'Windows-1252');
        }
        $motivo = trim($motivo);
        if ($motivo === '') {
            $this->addError('motivo_rejeicao', 'Indique ao cliente porque é que a reserva não pode ser aceite.');
            return false;
        }
        if (!$this->mudarEstado(self::STATUS_REJEITADA)) {
            return false;
        }
        $this->motivo_rejeicao = mb_substr($motivo, 0, 500);
        return $this->save(false, ['status', 'motivo_rejeicao']);
    }

    /** O cliente só pode alterar o pedido enquanto o hotel ainda não respondeu. */
    public function podeSerEditadaPeloCliente(): bool
    {
        return $this->status === self::STATUS_PENDENTE;
    }

    /**
     * O cliente pode cancelar até ao check-in, se ainda não pagou
     * (depois de paga, o cancelamento e o reembolso tratam-se com o hotel).
     */
    public function podeSerCanceladaPeloCliente(): bool
    {
        return in_array($this->status, [self::STATUS_PENDENTE, self::STATUS_CONFIRMADA], true)
            && $this->fatura === null;
    }

    // ===================================================================== pagamento e fatura

    /**
     * Fatura-recibo da reserva (existe a partir do pagamento).
     *
     * @return \yii\db\ActiveQuery
     */
    public function getFatura()
    {
        return $this->hasOne(Fatura::class, ['id_booking' => 'id']);
    }

    /** Paga-se depois de o hotel aceitar (até ao fim da estadia) e só uma vez. */
    public function podeSerPaga(): bool
    {
        return in_array($this->status, [self::STATUS_CONFIRMADA, self::STATUS_EM_CURSO, self::STATUS_CONCLUIDA], true)
            && $this->fatura === null;
    }

    /**
     * Cancelamento pelo cliente. Se já havia conversa, fica lá registado e passa a só leitura.
     */
    public function cancelar(): bool
    {
        if ($this->fatura !== null) {
            $this->addError('status', 'Esta reserva já está paga. Para a cancelar, fale com o hotel.');
            return false;
        }
        if (!$this->podeSerCanceladaPeloCliente()) {
            $this->addError('status', 'Uma reserva ' . mb_strtolower($this->getStatusLabel()) . ' já não pode ser cancelada.');
            return false;
        }
        $this->status = self::STATUS_CANCELADA;
        if (!$this->save(false, ['status'])) {
            return false;
        }
        // o responsável vê no chat; o cliente já sabe (foi ele que cancelou)
        $this->conversa?->mensagemSistema('A reserva foi cancelada pelo cliente.', false);
        return true;
    }

    /** Noites da estadia (mínimo 1). */
    public function getNoites(): int
    {
        if (empty($this->datainicio) || empty($this->datafim)) {
            return 0;
        }
        return max(1, (int) (new \DateTime($this->datainicio))->diff(new \DateTime($this->datafim))->days);
    }

    /**
     * O animal chegou ao hotel. Não pode estar já "no hotel" noutra reserva:
     * se a estadia anterior não teve check-out, faz-se esse primeiro.
     */
    public function checkIn(): bool
    {
        return $this->comAnimaisBloqueados(function (): bool {
            if ($noHotel = $this->animaisNoHotelNoutra()) {
                $this->addError('status', 'Não pode fazer check-in: ' . implode(' ', $noHotel));
                return false;
            }
            return $this->mudarEstado(self::STATUS_EM_CURSO) && $this->save(false, ['status']);
        });
    }

    /** O animal foi para casa: a estadia termina e o chat fica só para leitura. */
    public function checkOut(): bool
    {
        return $this->mudarEstado(self::STATUS_CONCLUIDA) && $this->save(false, ['status']);
    }

    private function mudarEstado(string $estado): bool
    {
        if (!$this->podePassarPara($estado)) {
            $this->addError('status', 'Uma reserva ' . mb_strtolower($this->getStatusLabel()) . ' não pode passar a ' . mb_strtolower(self::statusLabels()[$estado]) . '.');
            return false;
        }
        $this->status = $estado;
        return true;
    }

    /**
     * Seja qual for o código que muda o estado para "confirmada", abre-se a conversa.
     * Responsável: quem confirmou (confirmar()), ou o colaborador autenticado; sem nenhum dos dois,
     * a conversa fica sem responsável e um admin atribui-a no back-office.
     */
    public function afterSave($insert, $changedAttributes)
    {
        parent::afterSave($insert, $changedAttributes);

        $mudouEstado = !$insert && array_key_exists('status', $changedAttributes)
            && $changedAttributes['status'] !== $this->status;

        if (($insert || $mudouEstado) && $this->status === self::STATUS_CONFIRMADA
            && !Conversa::find()->where(['id_booking' => $this->id])->exists()) {
            $responsavel = $this->confirmadaPor;
            if ($responsavel === null && Yii::$app instanceof \yii\web\Application && !Yii::$app->user->isGuest
                && Conversa::podeSerResponsavel((int) Yii::$app->user->id)) {
                $responsavel = (int) Yii::$app->user->id;
            }
            Conversa::abrir($this, $responsavel);
        }

        // avisa admins e colaboradores quando o cliente cria uma reserva nova
        if ($insert && $this->status === self::STATUS_PENDENTE) {
            $staffIds = (new \yii\db\Query())
                ->select('user_id')
                ->from('auth_assignment')
                ->where(['item_name' => ['admin', 'colaborador']])
                ->column();

            foreach (array_unique($staffIds) as $staffId) {
                (new Notificacao([
                    'id_user' => (int) $staffId,
                    'tipo' => Notificacao::TIPO_RESERVA,
                    'ref_id' => $this->id,
                    'titulo' => 'Novo pedido de reserva',
                    'texto' => 'Reserva #' . $this->id . ' de ' . $this->datainicio . ' a ' . $this->datafim,
                    'quantidade' => 1,
                    'lida' => false,
                    'created_at' => time(),
                    'updated_at' => time(),
                ]))->save(false);
            }
        }

        // o cliente é avisado de cada passo da reserva (sino no site e na app)
        if ($mudouEstado) {
            unset($this->conversa);
            Notificacao::mudancaReserva($this);
        }
        $this->confirmadaPor = null;
    }

    /** Fotografias e vídeos do chat a apagar do disco depois de a reserva sair da base de dados. */
    private array $anexosParaApagar = [];

    public function beforeDelete()
    {
        if (!parent::beforeDelete()) {
            return false;
        }
        // a conversa e as mensagens saem em cascata; os ficheiros e as notificações têm de ser apagados à mão
        $idsConversa = Conversa::find()->select('id')->where(['id_booking' => $this->id])->column();
        $this->anexosParaApagar = $idsConversa === [] ? [] : Mensagem::find()
            ->select('anexo')
            ->where(['id_conversa' => $idsConversa])
            ->andWhere(['not', ['anexo' => null]])
            ->column();
        if ($idsConversa !== []) {
            Notificacao::deleteAll(['tipo' => Notificacao::TIPO_MENSAGEM, 'ref_id' => $idsConversa]);
        }
        Notificacao::deleteAll(['tipo' => Notificacao::TIPO_RESERVA, 'ref_id' => $this->id]);
        return true;
    }

    public function afterDelete()
    {
        parent::afterDelete();
        foreach ($this->anexosParaApagar as $nome) {
            ChatStorage::delete($nome);
        }
    }

    //Funcao para verificar se o user fez um booking e qual booking fez
    public function getAvaliacao()
    {
        return $this->hasOne(Avaliacao::class, ['id_booking' => 'id']);
    }

    public function podeSerAvaliada(): bool
    {
        return $this->status === self::STATUS_CONCLUIDA && $this->avaliacao === null;
    }

    public function fields()
    {
        $fields = parent::fields();

        $fields['status_label'] = fn () => $this->getStatusLabel();

        $fields['animais'] = function () {
            $resultado = [];
            foreach ($this->bookingAnimalQuartos as $baq) {
                $servicosIds = BookingAnimalServico::find()
                    ->select('id_servico')
                    ->where(['id_booking_animal' => $baq->id])
                    ->column();

                // pela relação, e não por Animal::findOne(): assim também encontra os animais arquivados
                $animal = $baq->animal;
                $proprias = $baq->temDatasProprias();

                $resultado[] = [
                    'id_animal'  => (int) $baq->id_animal,
                    'nome'       => $animal?->nome,
                    'especie'    => $animal?->getEspecie(),
                    'id_quarto'  => (int) $baq->id_quarto,
                    'quarto'     => $baq->quarto?->getNome(),
                    'servicos'   => array_map('intval', $servicosIds),
                    // só quando este animal não fica a estadia toda
                    'datainicio' => $proprias ? $baq->getEntrada() : null,
                    'datafim'    => $proprias ? $baq->getSaida() : null,
                ];
            }
            return $resultado;
        };

        return $fields;
    }
}
