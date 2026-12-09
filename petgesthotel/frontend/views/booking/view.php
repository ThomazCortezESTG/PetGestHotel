<?php

declare(strict_types=1);

/**
 * Uma reserva do cliente: em que ponto está, os animais, o preço e o que pode fazer (alterar, cancelar, falar com o hotel).
 *
 * @var yii\web\View $this
 * @var common\models\Booking $model
 */

use common\components\Stripe;
use common\models\Booking;
use common\models\Conversa;
use frontend\assets\BookingAsset;
use yii\helpers\Html;
use yii\helpers\Url;

BookingAsset::register($this);

$fmt = Yii::$app->formatter;
$linhas = $model->bookingAnimalQuartos;
$nomes = array_map(static fn ($l) => $l->animal->nome, $linhas);
$noites = $model->noites;
$resp = $model->conversa?->colaborador;
$pResp = $resp ? Conversa::pessoa($resp) : null;
$euro = static fn ($v): string => Yii::$app->formatter->asCurrency((float) $v, 'EUR');

$this->title = 'Reserva #' . $model->id . ' | PetGestHotel';

// Passos da reserva: [título, texto enquanto é o passo atual, texto depois de passar].
// Rejeitada e cancelada mostram uma mensagem no lugar dos passos.
$passos = [
        Booking::STATUS_PENDENTE => ['Pedido enviado', 'À espera de resposta do hotel', 'Recebido pelo hotel'],
        Booking::STATUS_CONFIRMADA => ['Confirmada', $pResp ? 'Acompanhada por ' . $pResp['nome'] : 'O hotel aceitou o pedido', 'Aceite pelo hotel'],
        Booking::STATUS_EM_CURSO => ['No hotel', 'Check-in feito', 'Check-in feito'],
        Booking::STATUS_CONCLUIDA => ['Terminada', 'Check-out feito', 'Check-out feito'],
];
$ordem = array_keys($passos);
$atual = array_search($model->status, $ordem, true);
$interrompida = $atual === false; // rejeitada ou cancelada

// as linhas já têm a reserva carregada (para as datas próprias de cada animal)
foreach ($linhas as $l) {
    $l->populateRelation('booking', $model);
}
$datasAnimal = static fn ($l): string => $fmt->asDate($l->getEntrada(), 'd MMM') . ' a ' . $fmt->asDate($l->getSaida(), 'd MMM');
?>

<div class="pg-acct pg-bk">
    <section class="pg-acct__band pg-acct__band--slim" aria-labelledby="bk-title">
        <div class="pg-acct__wrap pg-pets__band">
            <div>
                <a class="pg-acct__back" href="<?= Url::to(['index']) ?>">
                    <svg viewBox="0 0 24 24" width="18" height="18" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="M15 18l-6-6 6-6"/></svg>
                    As minhas reservas
                </a>
                <h1 class="pg-acct__title" id="bk-title"><?= Html::encode($nomes ? 'Estadia de ' . implode(', ', $nomes) : 'Reserva #' . $model->id) ?></h1>
                <p class="pg-acct__lead">
                    <?= $fmt->asDate($model->datainicio, 'd MMMM') ?> a <?= $fmt->asDate($model->datafim, 'd MMMM yyyy') ?>
                    · <?= $noites ?> <?= $noites === 1 ? 'noite' : 'noites' ?>
                </p>
            </div>
            <?= $this->render('_estado', ['booking' => $model]) ?>
        </div>
    </section>

    <div class="pg-acct__wrap pg-acct__body">
        <?= $this->render('@frontend/views/perfil/_nav', ['active' => 'reservas']) ?>

        <div class="pg-acct__main">
            <?php // ---------- em que ponto está ---------- ?>
            <?php if ($interrompida): ?>
                <div class="pg-bk-alert pg-bk-alert--<?= Html::encode((string) $model->status) ?>" role="status">
                    <?php if ($model->status === Booking::STATUS_REJEITADA): ?>
                        <strong>O hotel não pôde aceitar esta reserva.</strong>
                        <?php if ($model->motivo_rejeicao): ?><p><?= Html::encode($model->motivo_rejeicao) ?></p><?php endif; ?>
                        <a class="pg-btn pg-btn--primary" href="<?= Url::to(['create']) ?>">Pedir outras datas</a>
                    <?php else: ?>
                        <strong>Cancelou esta reserva.</strong>
                        <p>Se mudar de ideias, pode fazer um pedido novo.</p>
                    <?php endif; ?>
                </div>
            <?php else: ?>
                <ol class="pg-bk-steps" aria-label="Estado da reserva">
                    <?php foreach ($passos as $estado => [$titulo, $textoAtual, $textoFeito]):
                        $i = array_search($estado, $ordem, true);
                        $texto = $i < $atual ? $textoFeito : $textoAtual;
                        $classe = $i < $atual ? 'is-done' : ($i === $atual ? 'is-current' : '');
                        ?>
                        <li class="pg-bk-steps__step <?= $classe ?>"<?= $i === $atual ? ' aria-current="step"' : '' ?>>
                            <span class="pg-bk-steps__dot" aria-hidden="true">
                                <?php if ($i < $atual || ($i === $atual && $estado === Booking::STATUS_CONCLUIDA)): ?>
                                    <svg viewBox="0 0 24 24" width="14" height="14" fill="none" stroke="currentColor" stroke-width="3" stroke-linecap="round" stroke-linejoin="round"><path d="M5 12.5l4.5 4.5L19 7.5"/></svg>
                                <?php endif; ?>
                            </span>
                            <span class="pg-bk-steps__title"><?= Html::encode($titulo) ?></span>
                            <?php if ($i <= $atual): ?><span class="pg-bk-steps__text"><?= Html::encode($texto) ?></span><?php endif; ?>
                        </li>
                    <?php endforeach; ?>
                </ol>
            <?php endif; ?>

            <?php // ---------- falar com o hotel ---------- ?>
            <?php if ($model->conversa !== null && !$interrompida): ?>
                <a class="pg-bk-contact" href="<?= Url::to(['/conversa/view', 'id' => $model->conversa->id]) ?>">
                    <span class="pg-bk-contact__avatar" aria-hidden="true">
                        <?php if ($pResp && $pResp['foto_url']): ?><?= Html::img($pResp['foto_url'], ['alt' => '']) ?><?php else: ?><?= Html::encode($pResp['iniciais'] ?? 'PG') ?><?php endif; ?>
                    </span>
                    <span class="pg-bk-contact__text">
                        <strong><?= $pResp ? 'Falar com ' . Html::encode($pResp['nome']) : 'Falar com a equipa' ?></strong>
                        <small><?= $model->status === Booking::STATUS_CONCLUIDA ? 'Ver as mensagens da estadia' : 'Dúvidas, horários, como está o seu animal' ?></small>
                    </span>
                    <svg viewBox="0 0 24 24" width="20" height="20" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="M9 6l6 6-6 6"/></svg>
                </a>
            <?php endif; ?>

            <?php // ---------- diário da estadia (o que a equipa registou) ---------- ?>
            <?php if (in_array($model->status, [Booking::STATUS_EM_CURSO, Booking::STATUS_CONCLUIDA], true)): ?>
                <div class="pg-acct__group pg-bk-diary-group" role="group" aria-labelledby="h-diario" id="diario">
                    <div class="pg-acct__group-head">
                        <h2 id="h-diario">Diário da estadia</h2>
                        <p>Refeições, passeios e medicação, registados pela equipa.</p>
                    </div>
                    <?= $this->render('_diario', ['booking' => $model]) ?>
                </div>
            <?php endif; ?>

            <?php // ---------- animais ---------- ?>
            <div class="pg-acct__group" role="group" aria-labelledby="h-animais">
                <div class="pg-acct__group-head"><h2 id="h-animais">Animais</h2><p>Quem fica no hotel e em que quarto.</p></div>
                <ul class="pg-bk-guests">
                    <?php foreach ($linhas as $l): $a = $l->animal; ?>
                        <li class="pg-bk-guest">
                            <a href="<?= Url::to(['/pet/view', 'id' => $a->id]) ?>" class="pg-bk-guest__medal" tabindex="-1" aria-hidden="true">
                                <?= $this->render('@frontend/views/pet/_medal', ['nome' => $a->nome, 'especie' => $a->getEspecie(), 'foto' => $a->getFotoUrl(), 'size' => 'sm']) ?>
                            </a>
                            <div>
                                <a class="pg-bk-guest__name" href="<?= Url::to(['/pet/view', 'id' => $a->id]) ?>"><?= Html::encode($a->nome) ?></a>
                                <p class="pg-bk-guest__room">
                                    Quarto <?= Html::encode((string) ($l->quarto?->getNome() ?? '')) ?>
                                    <?php if ($l->temDatasProprias()): ?>
                                        <span class="pg-bk-guest__dates"><?= $datasAnimal($l) ?> · <?= $l->getNoites() ?> <?= $l->getNoites() === 1 ? 'noite' : 'noites' ?></span>
                                    <?php endif; ?>
                                </p>
                                <?php if ($l->servicos): ?>
                                    <p class="pg-bk-guest__extras"><?= Html::encode(implode(' · ', array_map(static fn ($s) => $s->nome, $l->servicos))) ?></p>
                                <?php endif; ?>
                            </div>
                        </li>
                    <?php endforeach; ?>
                </ul>
            </div>

            <?php // ---------- preço ---------- ?>
            <div class="pg-acct__group" role="group" aria-labelledby="h-preco">
                <div class="pg-acct__group-head"><h2 id="h-preco">Preço</h2><p>Quartos pelas noites da estadia, mais os serviços extra de cada animal.</p></div>
                <div class="pg-bk-bill">
                    <ul>
                        <?php foreach ($linhas as $l): $n = $l->getNoites(); ?>
                            <li>
                                <span><?= Html::encode($l->animal->nome) ?> · Quarto <?= Html::encode((string) ($l->quarto?->getNome() ?? '')) ?>
                                    <small><?= $euro($l->quarto->preco ?? 0) ?> × <?= $n ?> <?= $n === 1 ? 'noite' : 'noites' ?><?= $l->temDatasProprias() ? ' (' . $datasAnimal($l) . ')' : '' ?></small></span>
                                <span><?= $euro(($l->quarto->preco ?? 0) * $n) ?></span>
                            </li>
                            <?php foreach ($l->servicos as $s): ?>
                                <li class="pg-bk-bill__extra">
                                    <span>+ <?= Html::encode($s->nome) ?> <small>para <?= Html::encode($l->animal->nome) ?></small></span>
                                    <span><?= $euro($s->preco) ?></span>
                                </li>
                            <?php endforeach; ?>
                        <?php endforeach; ?>
                    </ul>
                    <p class="pg-bk-bill__total"><span>Total</span><strong><?= $euro($model->preco ?? 0) ?></strong></p>
                    <?php if ($model->fatura !== null): ?>
                        <p class="pg-bk-bill__paid">
                            <span>Pago em <?= $fmt->asDate($model->fatura->data_emissao, 'd MMM yyyy') ?> · <?= Html::encode($model->fatura->getMetodoLabel()) ?></span>
                            <a href="<?= Url::to(['/fatura/view', 'id' => $model->fatura->id]) ?>" target="_blank" rel="noopener">Fatura <?= Html::encode($model->fatura->numeroCompleto) ?></a>
                        </p>
                    <?php elseif ($model->podeSerPaga()): ?>
                        <?php if (Stripe::configurado() && Yii::$app->user->can('payBooking')): ?>
                            <div class="pg-bk-pay">
                                <?= Html::beginForm(['pagar', 'id' => $model->id], 'post') ?>
                                <button type="submit" class="pg-btn pg-btn--primary pg-bk-pay__btn">
                                    <svg viewBox="0 0 24 24" width="20" height="20" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><rect x="3" y="5.5" width="18" height="13" rx="2"/><path d="M3 10h18M7 15h3"/></svg>
                                    Pagar online · <?= $euro($model->preco ?? 0) ?>
                                </button>
                                <?= Html::endForm() ?>
                                <p class="pg-bk-pay__note">
                                    Pagamento seguro com cartão, na página do Stripe. Também pode pagar no hotel (cartão, MB WAY ou numerário).
                                    A fatura fica disponível em Faturas.
                                </p>
                            </div>
                        <?php else: ?>
                            <p class="pg-bk-bill__due">Por pagar. Paga no hotel (cartão, MB WAY ou numerário) e a fatura fica disponível em Faturas.</p>
                        <?php endif; ?>
                    <?php endif; ?>
                </div>
            </div>

            <?php // ---------- avaliação da estadia ---------- ?>
            <?php if ($model->podeSerAvaliada() || $model->avaliacao !== null): ?>
                <div class="pg-acct__group" role="group" aria-labelledby="h-avaliacao">
                    <div class="pg-acct__group-head">
                        <h2 id="h-avaliacao">Avaliação da estadia</h2>
                        <p><?= $model->podeSerAvaliada()
                                    ? 'A estadia terminou. Partilhe como correu a experiência do seu animal.'
                                    : 'A sua opinião sobre esta estadia no PetGestHotel.' ?></p>
                    </div>

                    <?php if ($model->podeSerAvaliada()): ?>
                        <div class="pg-bk-actions">
                            <?= Html::a('★ Avaliar estadia', ['avaliar', 'id' => $model->id], [
                                    'class' => 'pg-btn pg-btn--primary',
                            ]) ?>
                        </div>
                    <?php elseif ($model->avaliacao !== null): ?>
                        <div style="padding: 1rem 1.25rem; background: #fff; border: 1px solid rgba(0, 0, 0, 0.08); border-radius: 14px;">
                            <div style="color: #f59e0b; font-size: 1.2rem; letter-spacing: 1px; margin-bottom: 0.35rem;">
                                <?= str_repeat('★', (int) $model->avaliacao->classificacao) . str_repeat('☆', 5 - (int) $model->avaliacao->classificacao) ?>
                            </div>
                            <?php if (!empty($model->avaliacao->comentario)): ?>
                                <p style="margin: 0; color: #334155;"><?= nl2br(Html::encode($model->avaliacao->comentario)) ?></p>
                            <?php else: ?>
                                <p style="margin: 0; color: #64748b; font-style: italic;">Sem comentário escrito.</p>
                            <?php endif; ?>
                        </div>
                    <?php endif; ?>
                </div>
            <?php endif; ?>

            <?php // ---------- ações do cliente ---------- ?>
            <?php if ($model->podeSerEditadaPeloCliente() || $model->podeSerCanceladaPeloCliente()): ?>
                <div class="pg-acct__group" role="group" aria-labelledby="h-acoes">
                    <div class="pg-acct__group-head">
                        <h2 id="h-acoes">Alterar ou cancelar</h2>
                        <p><?= $model->podeSerEditadaPeloCliente()
                                    ? 'Pode alterar o pedido enquanto o hotel não responde.'
                                    : 'Já não pode alterar a reserva, mas pode cancelá-la até ao dia da entrada.' ?></p>
                    </div>
                    <div class="pg-bk-actions">
                        <?php if ($model->podeSerEditadaPeloCliente()): ?>
                            <a class="pg-btn pg-btn--outline" href="<?= Url::to(['update', 'id' => $model->id]) ?>">Alterar pedido</a>
                        <?php endif; ?>
                        <?= Html::beginForm(['cancelar', 'id' => $model->id], 'post', ['class' => 'pg-bk-actions__cancel']) ?>
                        <?= Html::submitButton('Cancelar reserva', [
                                'class' => 'pg-btn pg-bk-btn-danger',
                                'data-confirm' => 'Cancelar esta reserva? Não é possível voltar atrás.',
                        ]) ?>
                        <?= Html::endForm() ?>
                    </div>
                </div>
            <?php endif; ?>
        </div>
    </div>
</div>