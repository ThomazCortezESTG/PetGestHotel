<?php
/** @var \yii\web\View $this */
/** @var string $assetDir */

use yii\helpers\Html;
use yii\helpers\Url;
?>
<aside class="main-sidebar sidebar-dark-primary elevation-4">
    <!-- Sidebar -->
    <div class="sidebar">
        <!-- Sidebar user panel -->
        <?php
        $user = Yii::$app->user->identity;
        $avatarUrl = $user?->userProfile?->getAvatarUrl() ?? ($assetDir . '/img/user2-160x160.jpg');
        ?>
        <div class="user-panel mt-3 pb-3 mb-3 d-flex">
            <div class="image">
                <img src="<?= Html::encode($avatarUrl) ?>" class="img-circle elevation-2" alt="User Image">
            </div>
            <div class="info">
                <a href="#" class="d-block">
                    <?= Yii::$app->user->isGuest ? 'Visitante' : Html::encode(Yii::$app->user->identity->username) ?>
                </a>
            </div>
        </div>

        <!-- Sidebar Menu -->
        <nav class="mt-2">
            <?php
            echo \hail812\adminlte\widgets\Menu::widget([
                    'items' => [
                            ['label' => 'Dashboard', 'icon' => 'tachometer-alt', 'url' => ['/site/index']],

                            ['label' => 'GESTÃO', 'header' => true ,'visible' => Yii::$app->user->can('admin') || Yii::$app->user->can('colaborador'),],
                            [
                                    'label' => 'Utilizadores',
                                    'icon' => 'users',
                                    'url' => ['/user/index'],
                                // igual à regra do UserController: só quem tem gerirUsers
                                    'visible' => Yii::$app->user->can('admin') || Yii::$app->user->can('gerirUsers'),
                            ],
                            [
                                    'label' => 'Animais',
                                    'icon' => 'paw',
                                    'url' => ['/animal/index'],
                                    'visible' => Yii::$app->user->can('admin') || Yii::$app->user->can('viewAnimal'),
                            ],
                            [
                                    'label' => 'Serviços Extras',
                                    'icon' => 'concierge-bell',
                                    'url' => ['/servicos-extras/index'],
                                    'visible' => Yii::$app->user->can('manageServicoExtra'),
                            ],
                            (function () {
                                $pendentes = Yii::$app->user->can('viewBooking')
                                        ? (int) \common\models\Booking::find()->where(['status' => \common\models\Booking::STATUS_PENDENTE])->count()
                                        : 0;
                                return [
                                        'label' => 'Reservas',
                                        'icon' => 'calendar-check',
                                        'url' => ['/booking/index'],
                                        'active' => Yii::$app->controller->id === 'booking',
                                        'badge' => $pendentes > 0 ? '<span class="right badge badge-warning" title="Por aceitar">' . $pendentes . '</span>' : null,
                                        'visible' => Yii::$app->user->can('viewBooking'),
                                ];
                            })(),
                            (function () {
                                $naoLidas = Yii::$app->user->isGuest ? 0 : \backend\controllers\ConversaController::naoLidasDe((int) Yii::$app->user->id);
                                return [
                                        'label' => 'Conversas',
                                        'icon' => 'comments',
                                        'url' => ['/conversa/index'],
                                        'active' => Yii::$app->controller->id === 'conversa',
                                        'badge' => $naoLidas > 0 ? '<span class="right badge badge-danger">' . $naoLidas . '</span>' : null,
                                        'visible' => Yii::$app->user->can('colaborador'),
                                ];
                            })(),
                            [
                                    'label' => 'Faturas',
                                    'icon' => 'file-invoice',
                                    'url' => ['/fatura/index'],
                                    'active' => Yii::$app->controller->id === 'fatura',
                                    'visible' => Yii::$app->user->can('createInvoice'),
                            ],
                            [
                                    'label' => 'Avaliações',
                                    'icon' => 'star',
                                    'url' => ['/avaliacao/index'],
                                    'active' => Yii::$app->controller->id === 'avaliacao',
                                    'visible' => Yii::$app->user->can('admin'),
                            ],
                        // Podes adicionar aqui as próximas secções do PetGestHotel (Animais, Quartos, Reservas, etc.)

                            ['label' => 'FERRAMENTAS DEV', 'header' => true, 'visible' => Yii::$app->user->can('admin'),],
                            ['label' => 'Gii',  'icon' => 'file-code', 'url' => ['/gii'], 'target' => '_blank', 'visible' => Yii::$app->user->can('admin'),],
                            ['label' => 'Debug', 'icon' => 'bug', 'url' => ['/debug'], 'target' => '_blank', 'visible' => Yii::$app->user->can('admin'),],
                    ],
            ]);
            ?>
        </nav>
        <!-- /.sidebar-menu -->
    </div>
    <!-- /.sidebar -->
</aside>