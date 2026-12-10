<?php

use yii\helpers\Html;

/** @var yii\web\View $this */
/** @var common\models\Avaliacao[] $avaliacoes */
/** @var int $totalAvaliacoes */
/** @var float $mediaAvaliacoes */

$this->title = 'Dashboard';
$this->registerCss('
    .content-header { display: none; }
    .wrapper {
        display: flex;
        flex-direction: column;
        min-height: 100vh;
    }
    .content-wrapper {
        flex: 1;
        display: flex;
        flex-direction: column;
    }
    .content-wrapper > .content,
    .content-wrapper > .content > .container-fluid {
        flex: 1;
        display: flex;
        flex-direction: column;
    }
');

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
        <div class="col-lg-4 col-md-6 col-12">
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
                    'title' => \common\models\Booking::find()->count(),
                    'text' => 'Bookings ativos',
                    'icon' => 'fas fa-calendar-alt',
                    'theme' => 'primary',
                    'linkUrl' => ['/booking/index?filtro=ativas'],
                    'linkText' => 'Ver todos',
            ]) ?>
        </div>
        <div class="col-lg-4 col-md-6 col-sm-6 col-12">
            <?= \hail812\adminlte\widgets\SmallBox::widget([
                    'title' => \common\models\Animal::find()->count(),
                    'text' => 'Animais em estadia',
                    'icon' => 'fas fa-paw',
                    'theme' => 'success',
                    'linkUrl' => ['/animal/index'],
                    'linkText' => 'Ver todos',
            ]) ?>
        </div>
        <div class="col-lg-4 col-md-6 col-sm-6 col-12">
            <?= \hail812\adminlte\widgets\SmallBox::widget([
                    'title' => count(Yii::$app->authManager->getUserIdsByRole('colaborador')),
                    'text' => 'Colaboradores em trabalho',
                    'icon' => 'fas fa-user-plus',
                    'theme' => 'warning',
                    'linkUrl' => ['/user/index', 'UserSearch' => ['role' => 'colaborador']],
                    'linkText' => 'Ver todos',
            ]) ?>
        </div>
    </div>

    <div class="row mt-2">
        <div class="col-12">
            <div class="card card-warning card-outline">
                <div class="card-header">
                    <h3 class="card-title">
                        <i class="fas fa-star text-warning mr-1"></i> Críticas e Avaliações
                    </h3>
                    <?php if ($totalAvaliacoes > 0): ?>
                        <div class="card-tools">
                            <span class="badge badge-warning">
                                ★ <?= number_format($mediaAvaliacoes, 1, ',', '.') ?> / 5
                            </span>
                            <span class="text-muted small ml-2">
                                (<?= $totalAvaliacoes ?> <?= $totalAvaliacoes === 1 ? 'avaliação' : 'avaliações' ?>)
                            </span>
                        </div>
                    <?php endif; ?>
                </div>

                <?php if (empty($avaliacoes)): ?>
                    <div class="card-body text-center py-5 text-muted">
                        <i class="far fa-comment-dots fa-2x mb-2"></i>
                        <p class="mb-1 font-weight-bold">Ainda não existem críticas ou avaliações registadas.</p>
                        <small>As avaliações submetidas pelos clientes do PetGestHotel aparecerão aqui.</small>
                    </div>
                <?php else: ?>
                    <div class="card-body p-0">
                        <ul class="list-group list-group-flush">
                            <?php foreach ($avaliacoes as $avaliacao): ?>
                                <li class="list-group-item">
                                    <div class="d-flex justify-content-between align-items-start mb-1">
                                        <div>
                                            <strong><?= Html::encode($avaliacao->user->username ?? ('Cliente #' . $avaliacao->id_user)) ?></strong>
                                            <span class="text-muted mx-1">·</span>
                                            <?= Html::a(
                                                    'Reserva #' . $avaliacao->id_booking,
                                                    ['/booking/view', 'id' => $avaliacao->id_booking],
                                                    ['class' => 'small']
                                            ) ?>
                                            <?php if (!$avaliacao->visivel): ?>
                                                <span class="badge badge-secondary ml-1">Oculta</span>
                                            <?php endif; ?>
                                        </div>

                                        <!-- Data + Botões de Moderação -->
                                        <div class="d-flex align-items-center">
                                            <small class="text-muted mr-3">
                                                <?= Yii::$app->formatter->asDate($avaliacao->created_at, 'dd/MM/yyyy HH:mm') ?>
                                            </small>

                                            <?= Html::a(
                                                    $avaliacao->visivel
                                                            ? '<i class="fas fa-eye-slash"></i> Ocultar'
                                                            : '<i class="fas fa-eye"></i> Mostrar',
                                                    ['/avaliacao/toggle-visivel', 'id' => $avaliacao->id],
                                                    [
                                                            'class' => 'btn btn-xs btn-outline-secondary mr-1',
                                                            'data-method' => 'post',
                                                    ]
                                            ) ?>

                                            <?= Html::a(
                                                    '<i class="fas fa-trash"></i>',
                                                    ['/avaliacao/delete', 'id' => $avaliacao->id],
                                                    [
                                                            'class' => 'btn btn-xs btn-outline-danger',
                                                            'title' => 'Eliminar avaliação',
                                                            'data-method' => 'post',
                                                            'data-confirm' => 'Tem a certeza que pretende eliminar esta avaliação?',
                                                    ]
                                            ) ?>
                                        </div>
                                    </div>

                                    <div class="text-warning mb-1" style="font-size: 1.05rem;">
                                        <?= str_repeat('★', (int) $avaliacao->classificacao) . str_repeat('☆', 5 - (int) $avaliacao->classificacao) ?>
                                    </div>

                                    <?php if (!empty($avaliacao->comentario)): ?>
                                        <p class="mb-0 text-dark"><?= nl2br(Html::encode($avaliacao->comentario)) ?></p>
                                    <?php else: ?>
                                        <p class="mb-0 text-muted font-italic small">Sem comentário escrito.</p>
                                    <?php endif; ?>
                                </li>
                            <?php endforeach; ?>
                        </ul>
                    </div>
                <?php endif; ?>
            </div>
        </div>
    </div>
</div>