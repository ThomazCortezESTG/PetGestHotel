<?php

use yii\grid\ActionColumn;
use yii\grid\GridView;
use yii\helpers\Html;

/** @var yii\web\View $this */
/** @var backend\models\ServicosExtrasSearch $searchModel */
/** @var yii\data\ActiveDataProvider $dataProvider */

$this->title = 'Serviços Extras';
$this->params['breadcrumbs'][] = $this->title;
?>

<div class="card card-primary card-outline">
    <div class="card-header pg-card-header d-flex flex-wrap align-items-center justify-content-between">
        <h3 class="card-title mb-0 font-weight-bold">
            Catálogo de Serviços Extras
            <span class="badge badge-light border ml-1"><?= $dataProvider->getTotalCount() ?></span>
        </h3>

        <div class="card-tools ml-auto">
            <?= Html::a('<i class="fas fa-plus mr-1"></i> Novo Serviço Extra', ['create'], ['class' => 'btn pg-btn-add btn-sm']) ?>
        </div>
    </div>

    <div class="card-body p-0">
        <?= GridView::widget([
                'dataProvider' => $dataProvider,
                'filterModel' => $searchModel,
                'options' => ['class' => 'pg-admin-table'],
                'tableOptions' => ['class' => 'table table-hover mb-0'],
                'emptyText' => 'Não existem serviços extras registados.',
                'emptyTextOptions' => ['class' => 'text-center text-muted py-5'],
                'pager' => ['options' => ['class' => 'pagination pagination-sm mb-0']],
                'layout' => "<div class=\"table-responsive\">{items}</div>\n<div class=\"pg-card-footer\"><div>{summary}</div><div>{pager}</div></div>",
                'columns' => [
                        [
                                'attribute' => 'id',
                                'label' => 'ID',
                                'headerOptions' => ['style' => 'width: 75px;'],
                                'contentOptions' => ['class' => 'text-muted'],
                                'value' => static fn ($model) => '#' . $model->id,
                        ],
                        [
                                'attribute' => 'nome',
                                'label' => 'Nome',
                                'contentOptions' => ['class' => 'font-weight-bold'],
                        ],
                        [
                                'attribute' => 'descricao',
                                'label' => 'Descrição',
                        ],
                        [
                                'attribute' => 'preco',
                                'label' => 'Preço',
                                'headerOptions' => ['style' => 'width: 130px;'],
                                'contentOptions' => ['class' => 'font-weight-bold text-nowrap'],
                                'value' => static fn ($model) => number_format((float) $model->preco, 2, ',', '.') . ' €',
                        ],
                        [
                                'class' => ActionColumn::class,
                                'header' => 'Ações',
                                'headerOptions' => ['class' => 'text-right', 'style' => 'width: 120px;'],
                                'contentOptions' => ['class' => 'text-right text-nowrap'],
                                'template' => '{view} {update} {delete}',
                                'buttons' => [
                                        'view' => static fn ($url) => Html::a('<i class="fas fa-eye"></i>', $url, ['class' => 'btn btn-xs btn-outline-secondary', 'title' => 'Ver']),
                                        'update' => static fn ($url) => Html::a('<i class="fas fa-pen"></i>', $url, ['class' => 'btn btn-xs btn-outline-primary', 'title' => 'Editar']),
                                        'delete' => static fn ($url) => Html::a('<i class="fas fa-trash"></i>', $url, [
                                                'class' => 'btn btn-xs btn-outline-danger',
                                                'title' => 'Eliminar',
                                                'data' => ['confirm' => 'Tem a certeza que pretende eliminar este serviço?', 'method' => 'post'],
                                        ]),
                                ],
                        ],
                ],
        ]); ?>
    </div>
</div>