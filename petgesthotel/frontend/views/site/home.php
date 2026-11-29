<?php

declare(strict_types=1);

/**
 * Página inicial do cliente (a "área pessoal" do US2). Usa o layout "landing" (ver SiteController::actionIndex).
 *
 * Mostra primeiro o que interessa agora:
 *  - estadia a decorrer: o diário de hoje de cada animal (refeições, passeios...) e o chat;
 *  - senão, a próxima reserva;
 *  - primeiros passos (perfil → animal → reserva) enquanto não estiverem feitos;
 *  - as últimas notificações e os animais.
 *
 * @var yii\web\View $this
 * @var common\models\User $user
 * @var common\models\UserProfile|null $profile
 * @var common\models\Animal[] $animais
 * @var common\models\Booking[] $emCurso
 * @var common\models\Booking|null $proxima
 * @var common\models\Notificacao[] $notificacoes
 * @var bool $temReservas
 */

use common\models\Booking;
use common\models\Conversa;
use frontend\assets\HomeAsset;
use yii\helpers\Html;
use yii\helpers\Url;

HomeAsset::register($this);

$this->title = 'Início | PetGestHotel';
$fmt = Yii::$app->formatter;

$nome = trim((string) ($profile->nome ?? ''));
$primeiroNome = $nome !== '' ? explode(' ', $nome)[0] : $user->username;
$hora = (int) date('G');
$saudacao = $hora < 6 ? 'Boa noite' : ($hora < 13 ? 'Bom dia' : ($hora < 20 ? 'Boa tarde' : 'Boa noite'));

$perfilCompleto = $profile !== null && $profile->isComplete();
$temAnimais = $animais !== [];
$podeReservar = $perfilCompleto && $temAnimais;
$nomesDe = static fn (Booking $b): array => array_map(static fn ($l) => $l->animal->nome, $b->bookingAnimalQuartos);
$juntar = static function (array $nomes): string {
    if (count($nomes) <= 1) {
        return (string) ($nomes[0] ?? '');
    }
    $ultimo = array_pop($nomes);
    return implode(', ', $nomes) . ' e ' . $ultimo;
};

// frase da faixa de topo
if ($emCurso !== []) {
    $n = $nomesDe($emCurso[0]);
    $lead = $juntar($n) . (count($n) > 1 ? ' estão' : ' está') . ' connosco. Veja abaixo como está a correr o dia.';
} elseif ($proxima !== null) {
    $dias = (int) (new DateTimeImmutable('today'))->diff(new DateTimeImmutable($proxima->datainicio))->format('%r%a');
    $quando = match (true) {
        $dias <= 0 => 'começa hoje',
        $dias === 1 => 'começa amanhã',
        default => 'começa daqui a ' . $dias . ' dias',
    };
    $lead = 'A próxima estadia de ' . $juntar($nomesDe($proxima)) . ' ' . $quando . '.';
} elseif (!$podeReservar) {
    $lead = 'Faltam poucos passos para fazer a primeira reserva.';
} else {
    $lead = 'Marque a próxima estadia: vê o preço logo e o hotel confirma o pedido.';
}

$amanha = date('Y-m-d', strtotime('+1 day'));
$seta = '<svg viewBox="0 0 24 24" width="18" height="18" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="M9 6l6 6-6 6"/></svg>';
$check = '<svg viewBox="0 0 24 24" width="16" height="16" fill="none" stroke="currentColor" stroke-width="3" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="M5 12.5l4.5 4.5L19 7.5"/></svg>';
$iconChat = '<svg viewBox="0 0 24 24" width="20" height="20" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="M5 5h14a2 2 0 0 1 2 2v9a2 2 0 0 1-2 2h-8l-5 3.5V18H5a2 2 0 0 1-2-2V7a2 2 0 0 1 2-2z"/></svg>';
?>

<div class="pg-acct pg-home">
    <section class="pg-acct__band" aria-labelledby="home-title">
        <div class="pg-acct__wrap pg-home__band">
            <div class="pg-acct__hello">
                <h1 class="pg-acct__title" id="home-title"><?= $saudacao ?>, <?= Html::encode($primeiroNome) ?></h1>
                <p class="pg-acct__lead"><?= Html::encode($lead) ?></p>
            </div>

            <?php if ($podeReservar): ?>
                <form class="pg-home__quick" method="get" action="<?= Url::to(['/booking/create']) ?>" aria-labelledby="quick-title">
                    <h2 class="pg-home__quick-title" id="quick-title">Nova reserva</h2>
                    <div class="pg-home__quick-fields">
                        <div class="pg-field">
                            <label for="quick-entrada">Entrada</label>
                            <input id="quick-entrada" name="entrada" type="date" min="<?= date('Y-m-d') ?>" value="<?= $amanha ?>" required>
                        </div>
                        <div class="pg-field">
                            <label for="quick-saida">Saída</label>
                            <input id="quick-saida" name="saida" type="date" min="<?= $amanha ?>" required>
                        </div>
                    </div>
                    <button type="submit" class="pg-btn pg-btn--primary">Escolher quartos</button>
                </form>
            <?php endif; ?>
        </div>
    </section>

    <div class="pg-acct__wrap pg-acct__body">
        <?= $this->render('@frontend/views/perfil/_nav', ['active' => 'inicio']) ?>

        <div class="pg-acct__main pg-home__main">

            <?php // ---------- primeiros passos (RF-FO-23 a 25) ---------- ?>
            <?php if (!$podeReservar || !$temReservas): ?>
                <section class="pg-home__section" aria-labelledby="h-passos">
                    <h2 class="pg-home__heading" id="h-passos">Primeiros passos</h2>
                    <ol class="pg-home__steps">
                        <?php
                        $passos = [
                            ['Complete o seu perfil', 'Nome e telefone, para a equipa o contactar.', $perfilCompleto, Url::to(['/perfil/update']), 'Completar perfil'],
                            ['Registe o seu animal', 'Raça, vacinas e cuidados especiais.', $temAnimais, Url::to(['/pet/create']), 'Registar animal'],
                            ['Faça a primeira reserva', 'Escolha as datas e o quarto. O hotel confirma.', $temReservas, Url::to(['/booking/create']), 'Reservar'],
                        ];
                        $proximoPasso = null;
                        foreach ($passos as $i => $p) {
                            if (!$p[2]) { $proximoPasso = $i; break; }
                        }
                        foreach ($passos as $i => [$titulo, $texto, $feito, $url, $acao]):
                        ?>
                            <li class="pg-home__step<?= $feito ? ' is-done' : '' ?><?= $i === $proximoPasso ? ' is-next' : '' ?>"<?= $i === $proximoPasso ? ' aria-current="step"' : '' ?>>
                                <span class="pg-home__step-num" aria-hidden="true"><?= $feito ? $check : $i + 1 ?></span>
                                <div>
                                    <strong><?= $titulo ?></strong>
                                    <p><?= $feito ? 'Feito.' : $texto ?></p>
                                </div>
                                <?php if ($i === $proximoPasso): ?>
                                    <a class="pg-btn pg-btn--primary pg-home__step-btn" href="<?= $url ?>"><?= $acao ?></a>
                                <?php endif; ?>
                            </li>
                        <?php endforeach; ?>
                    </ol>
                </section>
            <?php endif; ?>

            <?php // ---------- estadias a decorrer, com o diário de hoje ---------- ?>
            <?php foreach ($emCurso as $b):
                $resp = $b->conversa?->colaborador;
                $pResp = $resp ? Conversa::pessoa($resp) : null;
                foreach ($b->bookingAnimalQuartos as $l) {
                    $l->populateRelation('booking', $b);
                }
            ?>
                <section class="pg-home__section pg-home__live" aria-labelledby="h-live-<?= $b->id ?>">
                    <h2 class="pg-home__heading" id="h-live-<?= $b->id ?>">
                        <?= $this->render('_hospedes', ['booking' => $b]) ?>
                        Hoje no hotel
                    </h2>

                    <div class="pg-home__live-grid">
                        <?= $this->render('@frontend/views/booking/_diario', ['booking' => $b, 'soHoje' => true]) ?>

                        <aside class="pg-home__stay" aria-label="A sua estadia">
                            <?php if ($b->conversa !== null): ?>
                                <div class="pg-home__resp">
                                    <span class="pg-home__resp-avatar" aria-hidden="true">
                                        <?php if ($pResp && $pResp['foto_url']): ?>
                                            <img src="<?= Html::encode($pResp['foto_url']) ?>" alt="">
                                        <?php else: ?>
                                            <?= Html::encode($pResp['iniciais'] ?? 'PG') ?>
                                        <?php endif; ?>
                                    </span>
                                    <span>
                                        <small>Quem acompanha</small>
                                        <strong><?= $pResp ? Html::encode($pResp['nome']) : 'Equipa PetGestHotel' ?></strong>
                                    </span>
                                </div>
                                <a class="pg-btn pg-btn--primary pg-home__chat" href="<?= Url::to(['/conversa/view', 'id' => $b->conversa->id]) ?>">
                                    <?= $iconChat ?> Enviar mensagem
                                </a>
                                <p class="pg-home__stay-hint">Peça fotos ou pergunte como está a correr.</p>
                            <?php endif; ?>

                            <dl class="pg-home__stay-facts">
                                <div><dt>Entrada</dt><dd><?= $fmt->asDate($b->datainicio, 'd MMM') ?></dd></div>
                                <div><dt>Saída</dt><dd><?= $fmt->asDate($b->datafim, 'd MMM') ?></dd></div>
                            </dl>

                            <nav class="pg-home__stay-links" aria-label="Esta estadia">
                                <a href="<?= Url::to(['/booking/view', 'id' => $b->id, '#' => 'diario']) ?>">Diário completo <?= $seta ?></a>
                                <a href="<?= Url::to(['/booking/view', 'id' => $b->id]) ?>">Detalhes da reserva <?= $seta ?></a>
                            </nav>
                        </aside>
                    </div>
                </section>
            <?php endforeach; ?>

            <?php // ---------- próxima reserva ---------- ?>
            <?php if ($proxima !== null): ?>
                <section class="pg-home__section" aria-labelledby="h-proxima">
                    <div class="pg-home__section-head">
                        <h2 class="pg-home__heading" id="h-proxima">Próxima estadia</h2>
                        <a class="pg-home__more" href="<?= Url::to(['/booking/index']) ?>">Todas as reservas <?= $seta ?></a>
                    </div>
                    <?php
                    $nomes = $nomesDe($proxima);
                    $quartos = array_unique(array_map(static fn ($l) => ucfirst((string) ($l->quarto->categoria ?? '')), $proxima->bookingAnimalQuartos));
                    $url = Url::to(['/booking/view', 'id' => $proxima->id]);
                    ?>
                    <ul class="pg-bk__list">
                        <li class="pg-bk-card pg-bk-card--<?= Html::encode((string) $proxima->status) ?>">
                            <a class="pg-bk-card__date" href="<?= $url ?>" tabindex="-1" aria-hidden="true">
                                <span class="pg-bk-card__day"><?= $fmt->asDate($proxima->datainicio, 'd') ?></span>
                                <span class="pg-bk-card__month"><?= Html::encode(rtrim($fmt->asDate($proxima->datainicio, 'MMM'), '.')) ?></span>
                            </a>
                            <div class="pg-bk-card__body">
                                <h3 class="pg-bk-card__title"><a href="<?= $url ?>"><?= Html::encode($nomes ? 'Estadia de ' . $juntar($nomes) : 'Reserva #' . $proxima->id) ?></a></h3>
                                <p class="pg-bk-card__meta">
                                    <?= $fmt->asDate($proxima->datainicio, 'd MMM') ?> a <?= $fmt->asDate($proxima->datafim, 'd MMM yyyy') ?>
                                    · <?= $proxima->noites ?> <?= $proxima->noites === 1 ? 'noite' : 'noites' ?>
                                    <?php if ($quartos): ?> · Quarto <?= Html::encode(implode(' e ', $quartos)) ?><?php endif; ?>
                                </p>
                                <p class="pg-bk-card__note">
                                    <?= $proxima->status === Booking::STATUS_PENDENTE
                                        ? 'À espera de resposta do hotel. Recebe uma notificação quando for aceite.'
                                        : 'Confirmada. No dia, traga a medicação e os pertences do seu animal.' ?>
                                </p>
                            </div>
                            <div class="pg-bk-card__side">
                                <?= $this->render('@frontend/views/booking/_estado', ['booking' => $proxima]) ?>
                                <strong class="pg-bk-card__price"><?= $proxima->preco !== null ? $fmt->asCurrency($proxima->preco, 'EUR') : '' ?></strong>
                            </div>
                        </li>
                    </ul>
                </section>
            <?php endif; ?>

            <?php // ---------- animais ---------- ?>
            <section class="pg-home__section" aria-labelledby="h-animais">
                <div class="pg-home__section-head">
                    <h2 class="pg-home__heading" id="h-animais">Os meus animais</h2>
                    <?php if ($temAnimais): ?>
                        <a class="pg-home__more" href="<?= Url::to(['/pet/index']) ?>">Ver todos <?= $seta ?></a>
                    <?php endif; ?>
                </div>
                <ul class="pg-home__pets">
                    <?php foreach (array_slice($animais, 0, 8) as $a): ?>
                        <li>
                            <a href="<?= Url::to(['/pet/view', 'id' => $a->id]) ?>">
                                <?= $this->render('@frontend/views/pet/_medal', ['nome' => $a->nome, 'especie' => $a->getEspecie(), 'foto' => $a->getFotoUrl(), 'size' => 'sm']) ?>
                                <span><?= Html::encode($a->nome) ?></span>
                            </a>
                        </li>
                    <?php endforeach; ?>
                    <li>
                        <a class="pg-home__pet-add" href="<?= Url::to(['/pet/create']) ?>">
                            <span class="pg-home__pet-plus" aria-hidden="true">
                                <svg viewBox="0 0 24 24" width="22" height="22" fill="none" stroke="currentColor" stroke-width="2.2" stroke-linecap="round"><path d="M12 5v14M5 12h14"/></svg>
                            </span>
                            <span><?= $temAnimais ? 'Adicionar' : 'Registar animal' ?></span>
                        </a>
                    </li>
                </ul>
            </section>

            <?php // ---------- notificações ---------- ?>
            <section class="pg-home__section" aria-labelledby="h-notif">
                <h2 class="pg-home__heading" id="h-notif">Novidades</h2>
                <?php if ($notificacoes === []): ?>
                    <p class="pg-home__empty">Sem novidades por agora. Avisamos aqui quando o hotel responder a um pedido ou tiver notícias do seu animal.</p>
                <?php else: ?>
                    <ul class="pg-home__notifs">
                        <?php foreach ($notificacoes as $n): $url = $n->url(); ?>
                            <li class="pg-home__notif<?= $n->lida ? '' : ' is-unread' ?>">
                                <a href="<?= $url ? Html::encode($url) : '#' ?>">
                                    <strong><?= Html::encode($n->titulo) ?><?php if (!$n->lida): ?><span class="visually-hidden"> (por ler)</span><?php endif; ?></strong>
                                    <span class="pg-home__notif-text"><?= Html::encode($n->texto) ?></span>
                                    <time datetime="<?= date('c', (int) $n->updated_at) ?>"><?= Html::encode($fmt->asRelativeTime((int) $n->updated_at)) ?></time>
                                </a>
                            </li>
                        <?php endforeach; ?>
                    </ul>
                <?php endif; ?>
            </section>
        </div>
    </div>
</div>
