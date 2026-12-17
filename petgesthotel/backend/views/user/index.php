<?php

use common\components\Papeis;
use common\models\User;
use yii\grid\ActionColumn;
use yii\grid\GridView;
use yii\helpers\Html;

/** @var yii\web\View $this */
/** @var backend\models\UserSearch $searchModel */
/** @var yii\data\ActiveDataProvider $dataProvider */

$this->title = 'Utilizadores';
$this->params['breadcrumbs'][] = $this->title;

$statusAtual = $searchModel->status;
$totalAtivos = (int) User::find()->where(['status' => User::STATUS_ACTIVE])->count();
$totalInativos = (int) User::find()->where(['status' => 0])->count();
?>

<div class="card card-primary card-outline">
    <div class="card-header pg-card-header d-flex flex-wrap align-items-center justify-content-between">
        <ul class="nav nav-pills">
            <li class="nav-item">
                <?= Html::a(
                        'Todos',
                        ['index'],
                        ['class' => 'nav-link' . ($statusAtual === null || $statusAtual === '' ? ' active' : '')]
                ) ?>
            </li>
            <li class="nav-item">
                <?= Html::a(
                        'Ativos <span class="badge badge-light ml-1">' . $totalAtivos . '</span>',
                        ['index', 'UserSearch[status]' => User::STATUS_ACTIVE],
                        ['class' => 'nav-link' . ((string) $statusAtual === (string) User::STATUS_ACTIVE ? ' active' : '')]
                ) ?>
            </li>
            <li class="nav-item">
                <?= Html::a(
                        'Inativos' . ($totalInativos > 0 ? ' <span class="badge badge-light ml-1">' . $totalInativos . '</span>' : ''),
                        ['index', 'UserSearch[status]' => 0],
                        ['class' => 'nav-link' . ((string) $statusAtual === '0' ? ' active' : '')]
                ) ?>
            </li>
        </ul>

        <?= Html::a('<i class="fas fa-plus mr-1"></i> Novo Utilizador', ['create'], ['class' => 'btn pg-btn-add btn-sm ml-auto']) ?>
    </div>

    <div class="card-body p-0">
        <?= GridView::widget([
                'dataProvider' => $dataProvider,
                'filterModel' => $searchModel,
                'options' => ['class' => 'pg-admin-table'],
                'tableOptions' => ['class' => 'table table-hover mb-0'],
                'emptyText' => 'Não existem utilizadores para mostrar.',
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
                                'attribute' => 'username',
                                'label' => 'Utilizador',
                                'contentOptions' => ['class' => 'font-weight-bold'],
                        ],
                        [
                                'attribute' => 'nome',
                                'label' => 'Nome',
                                'value' => static fn ($model) => $model->userProfile->nome ?? null,
                        ],
                        [
                                'attribute' => 'nif',
                                'label' => 'NIF',
                                'value' => static fn ($model) => $model->userProfile->nif ?? null,
                        ],
                        [
                                'attribute' => 'email',
                                'format' => 'email',
                        ],
                        [
                                'attribute' => 'role',
                                'label' => 'Papel',
                                'filter' => Papeis::lista(),
                                'format' => 'raw',
                                'value' => static function ($model) {
                                    $papel = Papeis::de($model->id);
                                    $badge = match ($papel) {
                                        Papeis::ADMIN => 'badge-danger',
                                        Papeis::COLABORADOR => 'badge-primary',
                                        default => 'badge-secondary',
                                    };
                                    return Html::tag('span', Html::encode(Papeis::nome($papel)), ['class' => 'badge ' . $badge]);
                                },
                        ],
                        [
                                'attribute' => 'status',
                                'label' => 'Estado',
                                'filter' => [
                                        User::STATUS_ACTIVE => 'Ativo',
                                        User::STATUS_INACTIVE => 'Inativo',
                                        User::STATUS_DELETED => 'Apagado',
                                ],
                                'format' => 'raw',
                                'value' => static fn ($model) => match ((int) $model->status) {
                                    User::STATUS_ACTIVE => '<span class="badge badge-success">Ativo</span>',
                                    User::STATUS_INACTIVE => '<span class="badge badge-secondary">Inativo</span>',
                                    default => '<span class="badge badge-danger">Apagado</span>',
                                },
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
                                                'title' => 'Desativar',
                                                'data' => ['confirm' => 'Tem a certeza que pretende desativar este utilizador?', 'method' => 'post'],
                                        ]),
                                ],
                        ],
                ],
        ]); ?>
    </div>
</div>