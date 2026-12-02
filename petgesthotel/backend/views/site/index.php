<?php

use yii\helpers\Html;

$this->title = 'Dashboard';
$this->registerCss('.content-header { display: none; }');

$user = Yii::$app->user->identity;
$nome = $user ? Html::encode($user->username) : 'Visitante';

// Verifica no RBAC se é Administrador
$isAdmin = Yii::$app->user->can('admin');

// Define a cor do cartão e o nome da função consoante o perfil
$alertType = $isAdmin ? 'info' : 'success'; // 'info' = Azul (Admin) | 'success' = Verde (Colaborador)
$funcao = $isAdmin ? 'Administrador(a)' : 'Colaborador(a)';
?>

<div class="container-fluid">
    <div class="row pt-3 mb-3">
        <div class="col-4">
            <?= \hail812\adminlte\widgets\Alert::widget([
                    'type' => $alertType,
                    'title' => 'Sessão iniciada como ' . $funcao . '!',
                    'body' => 'Bem-vindo(a), ' . $nome . '!',
                    'options' => [
                            'class' => 'p-4',
                    ],
            ]) ?>
        </div>
    </div>

    <div class="row">
        <div class="col-lg-4 col-md-6 col-sm-6 col-12">
            <?= \hail812\adminlte\widgets\SmallBox::widget([
                    'title' => '22',
                    'text' => 'Bookings ativos',
                    'icon' => 'fas fa-calendar-alt',
                    'theme' => 'primary',
            ]) ?>
        </div>
        <div class="col-lg-4 col-md-6 col-sm-6 col-12">
            <?= \hail812\adminlte\widgets\SmallBox::widget([
                    'title' => '27',
                    'text' => 'Animais em estadia',
                    'icon' => 'fas fa-paw',
                    'theme' => 'success',
            ]) ?>
        </div>
        <div class="col-lg-4 col-md-6 col-sm-6 col-12">
            <?= \hail812\adminlte\widgets\SmallBox::widget([
                    'title' => '44',
                    'text' => 'Colaboradores em trabalho',
                    'icon' => 'fas fa-user-plus',
                    'theme' => 'warning',
            ]) ?>
        </div>
    </div>
</div>