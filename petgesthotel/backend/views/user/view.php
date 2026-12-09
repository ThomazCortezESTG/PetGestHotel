<?php

use yii\helpers\Html;
use yii\widgets\DetailView;

/** @var yii\web\View $this */
/** @var common\models\User $model */
/** @var common\models\Animal[] $animais */

$this->title = $model->id;
$this->params['breadcrumbs'][] = ['label' => 'Users', 'url' => ['index']];
$this->params['breadcrumbs'][] = $this->title;
\yii\web\YiiAsset::register($this);
?>
<div class="user-view">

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

    <?= DetailView::widget([
            'model' => $model,
            'attributes' => [
                    'id',
                    'username',
                    [
                            'label' => 'Nome',
                            'value' => $model->userProfile ? $model->userProfile->nome : null,
                    ],
                    [
                            'label' => 'NIF',
                            'value' => $model->userProfile ? $model->userProfile->n_contribuinte : null,
                    ],
                    'email:email',
                    [
                            'label' => 'Papel',
                            'value' => \common\components\Papeis::nome(\common\components\Papeis::de((int) $model->id)),
                    ],
                    'status',
                    'created_at:datetime',
                    'updated_at:datetime',
            ],
    ]) ?>

    <h3 class="mt-4 mb-3">Animais <small class="text-muted">(<?= count($animais) ?>)</small></h3>

    <?php if ($animais === []): ?>
        <p class="text-muted">Este utilizador não tem animais registados.</p>
    <?php else: ?>
        <div class="row">
            <?php foreach ($animais as $animal): ?>
                <div class="col-6 col-md-4 col-lg-3 col-xl-2 mb-3">
                    <a href="<?= Html::encode(\yii\helpers\Url::to(['animal/view', 'id' => $animal->id])) ?>"
                       class="card h-100 text-reset text-decoration-none shadow-sm">
                        <?php if ($animal->foto): ?>
                            <?= Html::img(['animal/foto', 'id' => $animal->id, 'v' => substr($animal->foto, 0, 8)], [
                                'alt' => $animal->nome,
                                'class' => 'card-img-top',
                                'style' => 'aspect-ratio:1/1;object-fit:cover',
                                'loading' => 'lazy',
                            ]) ?>
                        <?php else: ?>
                            <div class="card-img-top d-flex align-items-center justify-content-center bg-light text-muted"
                                 style="aspect-ratio:1/1;font-size:3rem">
                                <i class="fas fa-paw"></i>
                            </div>
                        <?php endif; ?>
                        <div class="card-body p-2 text-center">
                            <strong class="d-block"><?= Html::encode($animal->nome) ?></strong>
                            <?php if ($animal->racaTexto): ?>
                                <small class="text-muted"><?= Html::encode($animal->racaTexto) ?></small>
                            <?php endif; ?>
                        </div>
                    </a>
                </div>
            <?php endforeach; ?>
        </div>
    <?php endif; ?>

</div>
