<?php

declare(strict_types=1);

/**
 * Diário da estadia (US5 / RF-BO-02 / RF-BO-08): durante a estadia, o colaborador regista com um clique
 * o que cada animal fez (comeu, passeou, tomou a medicação...). O dono recebe uma notificação.
 *
 * Mostra, por animal, os botões e a última vez de cada atividade; por baixo, o diário por dia.
 *
 * @var yii\web\View $this
 * @var common\models\Booking $booking
 */

use common\models\Booking;
use common\models\Conversa;
use common\models\Historico;
use yii\helpers\Html;

$user = Yii::$app->user;
$fmt = Yii::$app->formatter;
$emCurso = $booking->status === Booking::STATUS_EM_CURSO;
$podeRegistar = $emCurso && $user->can('createHistorico');
$podeApagar = $user->can('deleteHistorico');

$linhas = $booking->bookingAnimalQuartos;
$ids = array_map(static fn ($l) => (int) $l->id, $linhas);
$nomes = [];
foreach ($linhas as $l) {
    $nomes[(int) $l->id] = $l->animal->nome ?? 'Animal';
}

$ultimas = Historico::ultimasPorTipo($ids);
$diario = Historico::find()
    ->with(['colaborador.userProfile'])
    ->where(['id_booking_animal' => $ids])
    ->orderBy(['data_hora' => SORT_DESC, 'id' => SORT_DESC])
    ->limit(100)
    ->all();

// agrupado por dia
$porDia = [];
foreach ($diario as $h) {
    $porDia[substr((string) $h->data_hora, 0, 10)][] = $h;
}
$hoje = date('Y-m-d');
$ontem = date('Y-m-d', strtotime('-1 day'));
$tituloDia = static fn (string $d): string => match ($d) {
    $hoje => 'Hoje',
    $ontem => 'Ontem',
    default => ucfirst($fmt->asDate($d, 'EEEE, d MMMM')),
};

// "há 2 h" / "às 12:30" para a última vez de cada atividade
$quando = static function (Historico $h) use ($hoje, $fmt): string {
    $dia = substr((string) $h->data_hora, 0, 10);
    return $dia === $hoje ? $h->getHora() : $fmt->asDate($dia, 'dd/MM') . ' ' . $h->getHora();
};
$resumoTipos = [Historico::TIPO_REFEICAO, Historico::TIPO_PASSEIO, Historico::TIPO_MEDICACAO, Historico::TIPO_BANHO];
$tipos = Historico::tipos();

$this->registerCss(<<<CSS
.pg-diario-animal + .pg-diario-animal { border-top: 1px solid rgba(0,0,0,.075); padding-top: 1rem; }
.pg-diario-botoes { display: flex; flex-wrap: wrap; gap: .375rem; }
.pg-diario-botoes .btn { min-height: 34px; }
.pg-diario-hora { min-width: 2.75rem; font-variant-numeric: tabular-nums; padding-top: 2px; }
.pg-diario-lista li + li { border-top: 1px dashed rgba(0,0,0,.06); }
CSS);

// Envia só uma vez: o botão clicado passa para um campo escondido (um botão desativado não é enviado)
// e os botões ficam desativados até a página recarregar. O servidor também recusa repetidos.
$this->registerJs(<<<JS
document.querySelectorAll('.pg-diario-form').forEach(function (form) {
    // Enter na nota enviaria com o primeiro botão (Refeição) sem querer: tem de se escolher a atividade
    form.querySelector('input[name="nota"]').addEventListener('keydown', function (e) {
        if (e.key === 'Enter') { e.preventDefault(); }
    });
    form.addEventListener('submit', function (e) {
        if (form.dataset.enviando) { e.preventDefault(); return; }
        var botao = e.submitter && e.submitter.name === 'tipo' ? e.submitter : null;
        if (!botao) { e.preventDefault(); return; }
        form.dataset.enviando = '1';
        var campo = document.createElement('input');
        campo.type = 'hidden'; campo.name = 'tipo'; campo.value = botao.value;
        form.appendChild(campo);
        form.querySelectorAll('button[name="tipo"]').forEach(function (b) { b.disabled = true; });
        botao.innerHTML = '<i class="fas fa-spinner fa-spin mr-1"></i>' + botao.textContent.trim();
    });
});
JS);
?>
<div class="card card-outline card-success" id="diario">
    <div class="card-header">
        <h3 class="card-title"><i class="fas fa-clipboard-list mr-1"></i> Diário da estadia</h3>
        <div class="card-tools">
            <?php if ($emCurso): ?>
                <span class="text-muted small">O dono é avisado de cada registo.</span>
            <?php endif; ?>
        </div>
    </div>

    <?php if ($podeRegistar): ?>
        <div class="card-body pb-1">
            <?php foreach ($linhas as $l):
                $idL = (int) $l->id;
                $a = $l->animal;
            ?>
                <div class="pg-diario-animal mb-3">
                    <div class="d-flex flex-wrap align-items-baseline mb-2">
                        <strong class="mr-2"><?= Html::encode($a->nome) ?></strong>
                        <?php foreach ($resumoTipos as $t):
                            $u = $ultimas[$idL][$t] ?? null;
                        ?>
                            <span class="small mr-3 <?= $u ? 'text-muted' : 'text-black-50' ?>" title="Último registo: <?= Html::encode($tipos[$t]['label']) ?>">
                                <i class="fas <?= $tipos[$t]['icone'] ?> mr-1"></i><?= $u ? $quando($u) : '—' ?>
                            </span>
                        <?php endforeach; ?>
                    </div>
                    <?php if (trim((string) $a->observacoes) !== ''): ?>
                        <p class="small text-danger mb-2"><i class="fas fa-exclamation-triangle mr-1"></i><?= Html::encode($a->observacoes) ?></p>
                    <?php endif; ?>

                    <?= Html::beginForm(['atividade', 'id' => $booking->id], 'post', ['class' => 'pg-diario-form']) ?>
                        <?= Html::hiddenInput('id_booking_animal', $idL) ?>
                        <div class="input-group input-group-sm mb-2">
                            <div class="input-group-prepend"><span class="input-group-text"><i class="fas fa-pen"></i></span></div>
                            <input type="text" name="nota" class="form-control" maxlength="255"
                                   placeholder="Nota opcional (ex.: comeu metade, passeio no pinhal)"
                                   aria-label="Nota para <?= Html::encode($a->nome) ?>">
                        </div>
                        <div class="pg-diario-botoes" role="group" aria-label="Registar atividade de <?= Html::encode($a->nome) ?>">
                            <?php foreach ($tipos as $t => $info): ?>
                                <button type="submit" name="tipo" value="<?= $t ?>" class="btn btn-sm btn-outline-success">
                                    <i class="fas <?= $info['icone'] ?> mr-1"></i><?= Html::encode($info['label']) ?>
                                </button>
                            <?php endforeach; ?>
                        </div>
                    <?= Html::endForm() ?>
                </div>
            <?php endforeach; ?>
        </div>
    <?php endif; ?>

    <div class="card-body <?= $podeRegistar ? 'border-top' : '' ?>">
        <?php if ($porDia === []): ?>
            <p class="text-muted mb-0">
                <?= $emCurso
                    ? 'Ainda não há registos. Use os botões acima quando o animal comer, passear, tomar a medicação...'
                    : 'Não houve registos nesta estadia.' ?>
            </p>
        <?php endif; ?>

        <?php foreach ($porDia as $dia => $entradas): ?>
            <h6 class="text-uppercase text-muted small font-weight-bold mt-2 mb-2"><?= Html::encode($tituloDia($dia)) ?></h6>
            <ul class="list-unstyled mb-3 pg-diario-lista">
                <?php foreach ($entradas as $h): ?>
                    <li class="d-flex align-items-start py-1">
                        <span class="pg-diario-hora text-muted small mr-2"><?= $h->getHora() ?></span>
                        <i class="fas <?= $h->getIcone() ?> text-success mr-2 mt-1" aria-hidden="true"></i>
                        <span class="flex-grow-1">
                            <strong><?= Html::encode($nomes[(int) $h->id_booking_animal] ?? '') ?></strong>
                            · <?= Html::encode($h->getTipoLabel()) ?>
                            <?php if ($h->descricao): ?><span class="text-muted">: <?= Html::encode($h->descricao) ?></span><?php endif; ?>
                            <?php if ($h->colaborador): ?>
                                <br><small class="text-muted">por <?= Html::encode(Conversa::pessoa($h->colaborador)['nome']) ?></small>
                            <?php endif; ?>
                        </span>
                        <?php if ($podeApagar && $emCurso): ?>
                            <?= Html::beginForm(['apagar-atividade', 'id' => $h->id], 'post', [
                                'class' => 'ml-2',
                                'onsubmit' => "return confirm('Apagar este registo? O dono já pode ter sido avisado.')",
                            ]) ?>
                                <button type="submit" class="btn btn-xs btn-link text-danger p-0" title="Apagar registo" aria-label="Apagar registo">
                                    <i class="fas fa-times"></i>
                                </button>
                            <?= Html::endForm() ?>
                        <?php endif; ?>
                    </li>
                <?php endforeach; ?>
            </ul>
        <?php endforeach; ?>
    </div>
</div>
