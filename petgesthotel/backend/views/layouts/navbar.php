<?php

use common\models\Conversa;
use yii\helpers\Html;
use yii\helpers\StringHelper;
use yii\helpers\Url;

/** @var string $assetDir */

$conversasNavbar = [];
$totalConversasNavbar = 0;

if (!Yii::$app->user->isGuest) {
    $eu = Yii::$app->user->id;
    $queryConversas = Conversa::find()
            ->with(['booking.user.userProfile', 'ultimaMensagem'])
            ->where(['or', ['id_colaborador' => $eu], ['id_colaborador' => null]]);

    $totalConversasNavbar = (int) (clone $queryConversas)->count();
    $conversasNavbar = $queryConversas
            ->orderBy(['updated_at' => SORT_DESC])
            ->limit(3)
            ->all();

    $notificacoesNavbar = \common\models\Notificacao::find()
            ->where(['id_user' => Yii::$app->user->id, 'lida' => false])
            ->orderBy(['updated_at' => SORT_DESC])
            ->limit(10)
            ->all();
    $totalNotificacoes = count($notificacoesNavbar);
}
?>
<!-- Navbar -->
<nav class="main-header navbar navbar-expand navbar-white navbar-light">
    <!-- Left navbar links -->
    <ul class="navbar-nav">
        <li class="nav-item">
            <a class="nav-link" data-widget="pushmenu" href="#" role="button"><i class="fas fa-bars"></i></a>
        </li>
        <li class="nav-item d-none d-sm-inline-block">
            <a href="<?= Url::home() ?>" class="nav-link">Home</a>
        </li>
        <li class="nav-item d-none d-sm-inline-block">
            <a href="<?= Url::to(['/site/contact']) ?>" class="nav-link">Contactos e Suporte</a>
        </li>
                <li>
                    <a href="<?= str_replace('/backend/web', '/frontend/web', Url::home(true)) ?>" class="nav-link">
                        <i class="fas fa-globe mr-1"></i> Ir para o Frontend
                    </a>
                </li>
                <li><?= Html::a('Terminar Sessão', ['site/logout'], ['data-method' => 'post', 'class' => 'nav-link text-danger']) ?></li>
            </ul>
        </li>
    </ul>

    <!-- Right navbar links -->
    <ul class="navbar-nav ml-auto">
        <!-- Messages Dropdown Menu (Conversas Dinâmicas) -->
        <li class="nav-item dropdown">
            <a class="nav-link" data-toggle="dropdown" href="#">
                <i class="far fa-comments"></i>
                <?php if ($totalConversasNavbar > 0): ?>
                    <span class="badge badge-danger navbar-badge"><?= $totalConversasNavbar ?></span>
                <?php endif; ?>
            </a>
            <div class="dropdown-menu dropdown-menu-lg dropdown-menu-right">
                <?php if (empty($conversasNavbar)): ?>
                    <span class="dropdown-item dropdown-header">Sem conversas pendentes</span>
                <?php else: ?>
                    <?php foreach ($conversasNavbar as $conv): ?>
                        <?php
                        $cliente = ($conv->booking && $conv->booking->user) ? $conv->booking->user : null;
                        $nomeCliente = ($cliente && $cliente->userProfile && !empty($cliente->userProfile->nome))
                                ? $cliente->userProfile->nome
                                : ($cliente ? $cliente->username : 'Cliente #' . $conv->id);

                        $textoUltima = 'Sem mensagens ainda';
                        if ($conv->ultimaMensagem) {
                            if (isset($conv->ultimaMensagem->conteudo)) {
                                $textoUltima = $conv->ultimaMensagem->conteudo;
                            } elseif (isset($conv->ultimaMensagem->mensagem)) {
                                $textoUltima = $conv->ultimaMensagem->mensagem;
                            } elseif (isset($conv->ultimaMensagem->texto)) {
                                $textoUltima = $conv->ultimaMensagem->texto;
                            }
                        }

                        $dataUltima = ($conv->ultimaMensagem && isset($conv->ultimaMensagem->created_at))
                                ? $conv->ultimaMensagem->created_at
                                : $conv->updated_at;
                        ?>
                        <a href="<?= Url::to(['/conversa/view', 'id' => $conv->id]) ?>" class="dropdown-item">
                            <!-- Message Start -->

                            <?php
                            $avatar = $cliente?->userProfile?->avatar;
                            $baseFrontend = str_replace('/backend/web', '/frontend/web', Url::home(true));
                            $fotoCliente = $avatar ? $baseFrontend . 'uploads/avatars/' . $avatar : $assetDir . '/img/user1-128x128.jpg';
                            ?>
                            <div class="media">
                                <img src="<?= Html::encode($fotoCliente) ?>"
                                     alt="User Avatar"
                                     class="img-size-50 mr-3 img-circle"
                                     style="width: 50px; height: 50px; object-fit: cover;">
                                <div class="media-body">
                                    <h3 class="dropdown-item-title">
                                        <?= Html::encode($nomeCliente) ?>
                                        <span class="float-right text-sm <?= empty($conv->id_colaborador) ? 'text-danger' : 'text-muted' ?>"></span>
                                    </h3>
                                    <p class="text-sm"><?= Html::encode(StringHelper::truncate($textoUltima, 35)) ?></p>
                                    <p class="text-sm text-muted"><i class="far fa-clock mr-1"></i> <?= Html::encode($dataUltima) ?></p>
                                </div>
                            </div>
                            <!-- Message End -->
                        </a>
                        <div class="dropdown-divider"></div>
                    <?php endforeach; ?>
                <?php endif; ?>
                <a href="<?= Url::to(['/conversa/index']) ?>" class="dropdown-item dropdown-footer">Ver mensagens</a>
            </div>
        </li>

        <!-- Notifications Dropdown Menu -->
        <li class="nav-item dropdown">
            <a class="nav-link" data-toggle="dropdown" href="#">
                <i class="far fa-bell"></i>
                <?php if ($totalNotificacoes > 0): ?>
                    <span class="badge badge-warning navbar-badge"><?= $totalNotificacoes ?></span>
                <?php endif; ?>
            </a>
            <div class="dropdown-menu dropdown-menu-lg dropdown-menu-right">
                <span class="dropdown-header"><?= $totalNotificacoes ?> Notificações por ler</span>
                <div class="dropdown-divider"></div>
                <?php if (empty($notificacoesNavbar)): ?>
                    <span class="dropdown-item text-muted text-center text-sm">Sem notificações novas</span>
                <?php else: ?>
                    <?php foreach ($notificacoesNavbar as $notif): ?>
                        <a href="<?= Url::to(['/site/notificacao', 'id' => $notif->id]) ?>" class="dropdown-item" style="white-space: normal;">
                            <i class="<?= $notif->tipo === 'mensagem' ? 'fas fa-envelope text-info' : 'fas fa-calendar-check text-warning' ?> mr-2"></i>
                            <strong><?= Html::encode($notif->titulo) ?></strong>
                            <p class="text-sm text-muted mb-0"><?= Html::encode(StringHelper::truncate($notif->texto, 50)) ?></p>
                        </a>
                        <div class="dropdown-divider"></div>
                    <?php endforeach; ?>
                <?php endif; ?>
                <a href="<?= Url::to(['/booking/index']) ?>" class="dropdown-item dropdown-footer">Ver Todas as Reservas</a>
            </div>
        </li>
    </ul>
</nav>
<!-- /.navbar -->