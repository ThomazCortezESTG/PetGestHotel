<?php

declare(strict_types=1);

/**
 * Diário da estadia, do lado do dono: o que a equipa registou no back-office (backend booking/_diario).
 * Usado na página inicial do cliente (só hoje) e na página da reserva (a estadia toda).
 *
 * Por animal: a última novidade e quando comeu, passeou/brincou, tomou a medicação ou banho.
 * Depois: a linha do tempo.
 *
 * @var yii\web\View $this
 * @var common\models\Booking $booking
 * @var bool|null $soHoje true = linha do tempo só de hoje (página inicial)
 * @var string|null $headingId id do título da secção (para aria-labelledby de quem a inclui)
 */

use common\models\Historico;
use yii\helpers\Html;

$soHoje ??= false;
$fmt = Yii::$app->formatter;
$linhas = $booking->bookingAnimalQuartos;
$ids = array_map(static fn ($l) => (int) $l->id, $linhas);
$nomes = [];
foreach ($linhas as $l) {
    $nomes[(int) $l->id] = $l->animal->nome ?? 'Animal';
}

$ultimas = Historico::ultimasPorTipo($ids);
$diario = $soHoje
    ? Historico::doDia($ids)
    : Historico::find()->where(['id_booking_animal' => $ids])->orderBy(['data_hora' => SORT_DESC, 'id' => SORT_DESC])->limit(200)->all();

$hoje = date('Y-m-d');
$ontem = date('Y-m-d', strtotime('-1 day'));
// "12:30" hoje, "ontem, 19:00", "26 nov, 09:10"
$quando = static function (Historico $h) use ($hoje, $ontem, $fmt): string {
    $dia = substr((string) $h->data_hora, 0, 10);
    return match ($dia) {
        $hoje => $h->getHora(),
        $ontem => 'ontem, ' . $h->getHora(),
        default => rtrim($fmt->asDate($dia, 'd MMM'), '.') . ', ' . $h->getHora(),
    };
};
$haQuanto = static fn (Historico $h): string => $fmt->asRelativeTime(strtotime((string) $h->data_hora));
$tituloDia = static fn (string $d): string => match ($d) {
    $hoje => 'Hoje',
    $ontem => 'Ontem',
    default => ucfirst($fmt->asDate($d, 'EEEE, d MMMM')),
};

$porDia = [];
foreach ($diario as $h) {
    $porDia[substr((string) $h->data_hora, 0, 10)][] = $h;
}
$tipos = Historico::tipos();
?>
<div class="pg-diary">
    <ul class="pg-diary__pets">
        <?php foreach ($linhas as $l):
            $a = $l->animal;
            $u = $ultimas[(int) $l->id] ?? [];
            // a novidade mais recente, de qualquer tipo
            $ultima = null;
            foreach ($u as $h) {
                if ($ultima === null || $h->data_hora > $ultima->data_hora || ($h->data_hora === $ultima->data_hora && $h->id > $ultima->id)) {
                    $ultima = $h;
                }
            }
            // sempre refeição e passeio (cão) ou brincadeira (gato); medicação e banho só se já houve
            $mostrar = [Historico::TIPO_REFEICAO, $a->getEspecie() === 'Gato' ? Historico::TIPO_BRINCADEIRA : Historico::TIPO_PASSEIO];
            foreach ([Historico::TIPO_MEDICACAO, Historico::TIPO_BANHO] as $t) {
                if (isset($u[$t])) {
                    $mostrar[] = $t;
                }
            }
        ?>
            <li class="pg-diary__pet">
                <div class="pg-diary__who">
                    <?= $this->render('@frontend/views/pet/_medal', ['nome' => $a->nome, 'especie' => $a->getEspecie(), 'foto' => $a->getFotoUrl(), 'size' => 'sm']) ?>
                    <div>
                        <strong class="pg-diary__name"><?= Html::encode($a->nome) ?></strong>
                        <?php if ($ultima): ?>
                            <p class="pg-diary__now">
                                <?= ucfirst(Html::encode($tipos[$ultima->tipo]['frase'] ?? 'tem novidades')) ?>
                                <span>· <?= Html::encode($haQuanto($ultima)) ?></span>
                            </p>
                        <?php else: ?>
                            <p class="pg-diary__now"><span>A equipa ainda não registou novidades.</span></p>
                        <?php endif; ?>
                    </div>
                </div>
                <dl class="pg-diary__stats">
                    <?php foreach ($mostrar as $t): $h = $u[$t] ?? null; ?>
                        <div class="pg-diary__stat<?= $h ? '' : ' is-empty' ?>">
                            <dt><?= $this->render('_atividade_icone', ['tipo' => $t, 'size' => 18]) ?><?= Html::encode($tipos[$t]['label']) ?></dt>
                            <dd><?= $h ? Html::encode($quando($h)) : 'Ainda não' ?></dd>
                        </div>
                    <?php endforeach; ?>
                </dl>
            </li>
        <?php endforeach; ?>
    </ul>

    <?php if ($porDia === []): ?>
        <p class="pg-diary__empty">
            <?= $soHoje
                ? 'Ainda não há novidades hoje. Assim que a equipa registar uma refeição ou um passeio, aparece aqui e recebe uma notificação.'
                : 'Durante a estadia, a equipa regista aqui as refeições, os passeios e a medicação.' ?>
        </p>
    <?php endif; ?>

    <?php foreach ($porDia as $dia => $entradas): ?>
        <?php if (!$soHoje): ?>
            <h3 class="pg-diary__day"><?= Html::encode($tituloDia($dia)) ?></h3>
        <?php endif; ?>
        <ol class="pg-diary__timeline">
            <?php foreach ($entradas as $h): ?>
                <li class="pg-diary__entry pg-diary__entry--<?= Html::encode($h->tipo) ?>">
                    <time datetime="<?= Html::encode(date('c', strtotime((string) $h->data_hora))) ?>"><?= $h->getHora() ?></time>
                    <span class="pg-diary__dot"><?= $this->render('_atividade_icone', ['tipo' => $h->tipo, 'size' => 16]) ?></span>
                    <p>
                        <?php if (count($linhas) > 1): ?><strong><?= Html::encode($nomes[(int) $h->id_booking_animal] ?? '') ?></strong> <?php endif; ?>
                        <?= Html::encode(count($linhas) > 1 ? ($tipos[$h->tipo]['frase'] ?? '') : ucfirst($tipos[$h->tipo]['frase'] ?? '')) ?><?php if ($h->descricao): ?><span class="pg-diary__note"><?= $h->tipo === Historico::TIPO_OUTRO ? ': ' : ' · ' ?><?= Html::encode($h->descricao) ?></span><?php endif; ?>
                    </p>
                </li>
            <?php endforeach; ?>
        </ol>
    <?php endforeach; ?>
</div>
