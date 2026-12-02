<?php

use yii\helpers\Html;

/** @var yii\web\View $this */
/** @var common\models\ServicosExtras $model */

$this->title = 'Update Servicos Extras: ' . $model->id;
$this->params['breadcrumbs'][] = ['label' => 'Servicos Extras', 'url' => ['index']];
$this->params['breadcrumbs'][] = ['label' => $model->id, 'url' => ['view', 'id' => $model->id]];
$this->params['breadcrumbs'][] = 'Update';
?>
<div class="servicos-extras-update">

    <h1><?= Html::encode($this->title) ?></h1>

    <?= $this->render('_form', [
        'model' => $model,
    ]) ?>

</div>
