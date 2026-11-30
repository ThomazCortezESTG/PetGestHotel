<?php

declare(strict_types=1);

/**
 * As faturas do cliente (uma por reserva paga), no estilo da lista de reservas.
 *
 * @var yii\web\View $this
 * @var common\models\Fatura[] $faturas
 */

use frontend\assets\BookingAsset;
use yii\helpers\Html;
use yii\helpers\Url;

BookingAsset::register($this);

$this->title = 'As minhas faturas | PetGestHotel';
$fmt = Yii::$app->formatter;
$n = count($faturas);
?>

<div class="pg-acct pg-bk">
    <section class="pg-acct__band pg-acct__band--slim" aria-labelledby="ft-title">
        <div class="pg-acct__wrap pg-pets__band">
            <div>
                <h1 class="pg-acct__title" id="ft-title">As minhas faturas</h1>
                <p class="pg-acct__lead">
                    <?= $n === 0
                        ? 'As faturas aparecem aqui quando paga uma estadia.'
                        : ($n === 1 ? 'Tem 1 fatura.' : 'Tem ' . $n . ' faturas.') . ' Pode abrir cada uma para imprimir ou guardar em PDF.' ?>
                </p>
            </div>
        </div>
    </section>

    <div class="pg-acct__wrap pg-acct__body">
        <?= $this->render('@frontend/views/perfil/_nav', ['active' => 'faturas']) ?>

        <div class="pg-acct__main">
            <?php if ($faturas === []): ?>
                <section class="pg-acct__pets" aria-labelledby="ft-empty">
                    <div class="pg-acct__pets-art" aria-hidden="true">
                        <svg viewBox="0 0 120 120"><circle cx="60" cy="60" r="56" fill="currentColor" opacity=".12"/><g fill="none" stroke="currentColor" stroke-width="6" stroke-linecap="round" stroke-linejoin="round"><path d="M36 24h48v72l-12-8-12 8-12-8-12 8z"/><path d="M48 46h24M48 62h24"/></g></svg>
                    </div>
                    <div>
                        <h2 id="ft-empty">Ainda não tem faturas</h2>
                        <p>Depois de o hotel confirmar uma reserva, pode pagar online ou no hotel. A fatura fica disponível aqui.</p>
                        <a class="pg-btn pg-btn--primary" href="<?= Url::to(['/booking/index']) ?>">Ver as minhas reservas</a>
                    </div>
                </section>
            <?php else: ?>
                <ul class="pg-bk__list">
                    <?php foreach ($faturas as $i => $f):
                        $nomes = $f->booking ? array_map(static fn ($l) => $l->animal->nome, $f->booking->bookingAnimalQuartos) : [];
                        $url = Url::to(['view', 'id' => $f->id]);
                    ?>
                        <li class="pg-bk-card pg-bk-card--concluida" style="--i: <?= $i ?>">
                            <a class="pg-bk-card__date" href="<?= $url ?>" tabindex="-1" aria-hidden="true" target="_blank" rel="noopener">
                                <span class="pg-bk-card__day"><?= $fmt->asDate($f->data_emissao, 'd') ?></span>
                                <span class="pg-bk-card__month"><?= Html::encode(rtrim($fmt->asDate($f->data_emissao, 'MMM'), '.')) ?></span>
                            </a>
                            <div class="pg-bk-card__body">
                                <h2 class="pg-bk-card__title">
                                    <a href="<?= $url ?>" target="_blank" rel="noopener">Fatura-recibo <?= Html::encode($f->numeroCompleto) ?></a>
                                </h2>
                                <p class="pg-bk-card__meta">
                                    <?= Html::encode($nomes ? 'Estadia de ' . implode(', ', $nomes) : 'Reserva #' . $f->id_booking) ?>
                                    <?php if ($f->booking): ?>
                                        · <?= $fmt->asDate($f->booking->datainicio, 'd MMM') ?> a <?= $fmt->asDate($f->booking->datafim, 'd MMM yyyy') ?>
                                    <?php endif; ?>
                                </p>
                                <p class="pg-bk-card__note">Pagamento: <?= Html::encode($f->getMetodoLabel()) ?> · <a href="<?= Url::to(['/booking/view', 'id' => $f->id_booking]) ?>">ver reserva</a></p>
                            </div>
                            <div class="pg-bk-card__side">
                                <strong class="pg-bk-card__price"><?= $fmt->asCurrency((float) $f->total, 'EUR') ?></strong>
                                <a class="pg-bk-card__chat" href="<?= $url ?>" target="_blank" rel="noopener">Abrir fatura</a>
                            </div>
                        </li>
                    <?php endforeach; ?>
                </ul>
            <?php endif; ?>
        </div>
    </div>
</div>
