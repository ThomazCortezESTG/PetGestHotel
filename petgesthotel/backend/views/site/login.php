<?php

declare(strict_types=1);

/**
 * @var yii\web\View $this
 * @var common\models\LoginForm $model
 */

use yii\bootstrap5\ActiveForm;
use yii\bootstrap5\Html;

$this->title = 'Acesso ao Back-Office';
?>
<h1 class="pg-auth__title"><?= Html::encode($this->title) ?></h1>
<p class="pg-auth__lead">Área reservada aos colaboradores do PetGestHotel.</p>

<?php $form = ActiveForm::begin(['id' => 'login-form']); ?>

    <?= $form->field($model, 'username')
        ->textInput(['autofocus' => true, 'autocomplete' => 'username']) ?>

    <?= $form->field($model, 'password')
        ->passwordInput(['autocomplete' => 'current-password']) ?>

    <div class="pg-auth__options">
        <?= $form->field($model, 'rememberMe')->checkbox() ?>
    </div>

    <?= Html::submitButton('Entrar', ['class' => 'pg-auth__btn', 'name' => 'login-button']) ?>

<?php ActiveForm::end(); ?>

<p class="pg-auth__back">
    <?= Html::a('Voltar ao site público', Yii::$app->params['frontendUrl'] . '/') ?>
</p>
