<?php

use yii\grid\ActionColumn;
use yii\grid\GridView;
use yii\helpers\Html;

/** @var yii\web\View $this */
/** @var backend\models\AnimalSearch $searchModel */
/** @var yii\data\ActiveDataProvider $dataProvider */

$this->title = 'Animais';
$this->params['breadcrumbs'][] = $this->title;

$attrData = 'data_nascimento';
foreach ($searchModel->attributes() as $attr) {
    if (stripos($attr, 'nasc') !== false) {
        $attrData = $attr;
        break;
    }
}
?>

<div class="card card-primary card-outline">
    <div class="card-header pg-card-header d-flex flex-wrap align-items-center justify-content-between">
        <h3 class="card-title mb-0 font-weight-bold">
            Registo de Animais
            <span class="badge badge-light border ml-1"><?= $dataProvider->getTotalCount() ?></span>
        </h3>

        <div class="card-tools ml-auto">
            <?= Html::a('<i class="fas fa-plus mr-1"></i> Novo Animal', ['create'], ['class' => 'btn pg-btn-add btn-sm']) ?>
        </div>
    </div>

    <div class="card-body p-0">
        <?= GridView::widget([
                'dataProvider' => $dataProvider,
                'filterModel' => $searchModel,
                'options' => ['class' => 'pg-admin-table'],
                'tableOptions' => ['class' => 'table table-hover mb-0'],
                'emptyText' => 'Não existem animais registados.',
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
                                'attribute' => $attrData,
                                'label' => 'Data de Nascimento',
                                'value' => static function ($model) use ($attrData) {
                                    $val = $model->$attrData ?? null;
                                    if (empty($val) || $val === '0000-00-00') {
                                        return null;
                                    }
                                    $ts = strtotime((string) $val);
                                    return $ts ? date('d/m/Y', $ts) : $val;
                                },
                        ],
                        [
                                'attribute' => 'vacinas',
                                'label' => 'Vacinas',
                        ],
                        [
                                'attribute' => 'observacoes',
                                'label' => 'Observações',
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
                                                'data' => ['confirm' => 'Tem a certeza que pretende eliminar este animal?', 'method' => 'post'],
                                        ]),
                                ],
                        ],
                ],
        ]); ?>
    </div>
</div>