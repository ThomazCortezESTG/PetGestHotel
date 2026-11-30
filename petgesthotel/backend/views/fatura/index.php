<?php

declare(strict_types=1);

/**
 * Faturas emitidas (back-office).
 *
 * @var yii\web\View $this
 * @var yii\data\ActiveDataProvider $dataProvider
 * @var string $q
 * @var array $totais ['n' => faturas este ano, 'total' => valor faturado este ano]
 */

use common\models\Fatura;
use yii\helpers\Html;
use yii\helpers\Url;
use yii\widgets\LinkPager;

$this->title = 'Faturas';
$this->params['breadcrumbs'][] = $this->title;

$fmt = Yii::$app->formatter;
/** @var Fatura[] $faturas */
$faturas = $dataProvider->getModels();
?>
<div class="row">
    <div class="col-sm-6 col-lg-3">
        <div class="small-box bg-info">
            <div class="inner">
                <h3><?= (int) $totais['n'] ?></h3>
                <p>Faturas em <?= date('Y') ?></p>
            </div>
            <div class="icon"><i class="fas fa-file-invoice"></i></div>
        </div>
    </div>
    <div class="col-sm-6 col-lg-3">
        <div class="small-box bg-success">
            <div class="inner">
                <h3><?= $fmt->asCurrency((float) $totais['total'], 'EUR') ?></h3>
                <p>Faturado em <?= date('Y') ?></p>
            </div>
            <div class="icon"><i class="fas fa-euro-sign"></i></div>
        </div>
    </div>
</div>

<div class="card card-outline card-primary">
    <div class="card-header">
        <form class="form-inline" method="get" action="<?= Url::to(['index']) ?>" role="search">
            <label class="sr-only" for="fatura-q">Pesquisar faturas</label>
            <input id="fatura-q" type="search" name="q" value="<?= Html::encode($q) ?>" class="form-control mr-2" style="min-width: 280px"
                   placeholder="Número, cliente, NIF ou e-mail">
            <button type="submit" class="btn btn-primary">Pesquisar</button>
            <?php if ($q !== ''): ?><a class="btn btn-link" href="<?= Url::to(['index']) ?>">Limpar</a><?php endif; ?>
        </form>
    </div>

    <div class="card-body p-0">
        <?php if ($faturas === []): ?>
            <p class="text-muted text-center my-5 px-3">
                <?= $q !== '' ? 'Nenhuma fatura corresponde à pesquisa.' : 'Ainda não há faturas. Emitem-se ao registar o pagamento de uma reserva.' ?>
            </p>
        <?php else: ?>
            <div class="table-responsive">
                <table class="table table-hover mb-0">
                    <thead>
                        <tr>
                            <th>Número</th>
                            <th>Data</th>
                            <th>Cliente</th>
                            <th>NIF</th>
                            <th>Reserva</th>
                            <th>Pagamento</th>
                            <th class="text-right">Total</th>
                            <th class="text-right"><span class="sr-only">Ações</span></th>
                        </tr>
                    </thead>
                    <tbody>
                        <?php foreach ($faturas as $f): ?>
                            <tr>
                                <td><strong><?= Html::encode($f->numeroCompleto) ?></strong></td>
                                <td><?= $fmt->asDate($f->data_emissao, 'dd/MM/yyyy') ?></td>
                                <td><?= Html::encode($f->cliente_nome) ?></td>
                                <td><?= $f->cliente_nif ? Html::encode($f->cliente_nif) : '<span class="text-muted">—</span>' ?></td>
                                <td><a href="<?= Url::to(['/booking/view', 'id' => $f->id_booking]) ?>">#<?= (int) $f->id_booking ?></a></td>
                                <td><?= Html::encode($f->getMetodoLabel()) ?></td>
                                <td class="text-right"><?= $fmt->asCurrency((float) $f->total, 'EUR') ?></td>
                                <td class="text-right">
                                    <a class="btn btn-sm btn-outline-primary" href="<?= Url::to(['view', 'id' => $f->id]) ?>" target="_blank" rel="noopener">
                                        <i class="fas fa-file-invoice mr-1"></i> Ver
                                    </a>
                                </td>
                            </tr>
                        <?php endforeach; ?>
                    </tbody>
                </table>
            </div>
        <?php endif; ?>
    </div>
    <?php if ($dataProvider->pagination->pageCount > 1): ?>
        <div class="card-footer">
            <?= LinkPager::widget(['pagination' => $dataProvider->pagination, 'options' => ['class' => 'pagination mb-0']]) ?>
        </div>
    <?php endif; ?>
</div>
