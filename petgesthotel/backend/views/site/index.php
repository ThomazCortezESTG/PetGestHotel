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
        <div class="col-lg-8 col-12 mt-6 mt-lg-0">
            <div class="card card-warning card-outline h-100 mb-0">
                <div class="card-header">
                    <h3 class="card-title">
                        <i class="fas fa-star text-warning mr-1"></i> Críticas e Avaliações
                    </h3>
                </div>
                <div class="card-body d-flex flex-column justify-content-center align-items-center text-center text-muted py-4">
                    <i class="far fa-comment-dots fa-2x mb-2"></i>
                    <p class="mb-1">Ainda não existem críticas ou avaliações registadas.</p>
                    <small>As avaliações submetidas pelos clientes do PetGestHotel aparecerão aqui.</small>
                </div>
            </div>
        </div>
    </div>
</div>