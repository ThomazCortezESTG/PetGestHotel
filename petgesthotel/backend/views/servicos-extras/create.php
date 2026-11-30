<?php

use yii\helpers\Html;

/** @var yii\web\View $this */
/** @var common\models\ServicosExtras $model */

$this->title = 'Create Servicos Extras';
$this->params['breadcrumbs'][] = ['label' => 'Servicos Extras', 'url' => ['index']];
$this->params['breadcrumbs'][] = $this->title;
?>
<div class="servicos-extras-create">

    <h1><?= Html::encode($this->title) ?></h1>

    <?= $this->render('_form', [
        'model' => $model,
    ]) ?>

</div>
