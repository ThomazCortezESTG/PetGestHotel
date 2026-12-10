<?php

use yii\helpers\Html;
use yii\widgets\DetailView;

/** @var yii\web\View $this */
/** @var common\models\Animal $model */

$this->title = $model->id;
$this->params['breadcrumbs'][] = ['label' => 'Animals', 'url' => ['index']];
$this->params['breadcrumbs'][] = $this->title;
\yii\web\YiiAsset::register($this);
?>
<div class="animal-view">

    <h1><?= Html::encode($this->title) ?></h1>

    <p>
        <?= Html::a('Update', ['update', 'id' => $model->id], ['class' => 'btn btn-primary']) ?>
        <?= Html::a('Delete', ['delete', 'id' => $model->id], [
            'class' => 'btn btn-danger',
            'data' => [
                'confirm' => 'Are you sure you want to delete this item?',
                'method' => 'post',
            ],
        ]) ?>
    </p>

    <div class="row">
        <div class="col-md-4 col-lg-3 mb-3 text-center">
            <?php if ($model->foto): ?>
                <?= Html::a(
                    Html::img(['foto', 'id' => $model->id, 'v' => substr($model->foto, 0, 8)], [
                        'alt' => $model->nome,
                        'class' => 'img-fluid rounded shadow-sm',
                        'style' => 'width:100%;aspect-ratio:1/1;object-fit:cover',
                    ]),
                    ['foto', 'id' => $model->id, 'v' => substr($model->foto, 0, 8)],
                    ['target' => '_blank', 'rel' => 'noopener', 'title' => 'Abrir a foto']
                ) ?>
            <?php else: ?>
                <div class="d-flex align-items-center justify-content-center rounded bg-light text-muted"
                     style="width:100%;aspect-ratio:1/1;font-size:4rem">
                    <i class="fas fa-paw"></i>
                </div>
                <small class="text-muted d-block mt-2">Sem fotografia</small>
            <?php endif; ?>
        </div>
        <div class="col-md-8 col-lg-9">
            <?= DetailView::widget([
                'model' => $model,
                'attributes' => [
                    'id',
                    'nome',
                    'data',
                    'vacinas:ntext',
                    'observacoes',
                    [
                        'attribute' => 'id_user',
                        'format' => 'raw',
                        'value' => function ($model) {
                            $user = $model->user;
                            if ($user === null) {
                                return Html::tag('span', 'Utilizador removido', ['class' => 'text-muted']);
                            }
                            $nome = $user->userProfile->nome ?? null;
                            $texto = Html::encode($nome ?: $user->username)
                                . ' ' . Html::tag('small', Html::encode($user->email), ['class' => 'text-muted']);
                            return Yii::$app->user->can('gerirUsers')
                                ? Html::a($texto, ['user/view', 'id' => $user->id])
                                : $texto;
                        },
                    ],
                    [
                        'attribute' => 'id_raca_principal',
                        'value' => $model->racaPrincipal->nome ?? null,
                    ],
                    [
                        'attribute' => 'id_raca_secundaria',
                        'value' => $model->racaSecundaria->nome ?? null,
                    ],
                ],
            ]) ?>
        </div>
    </div>

</div>
