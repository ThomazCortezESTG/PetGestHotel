<?php

declare(strict_types=1);

/** @var yii\web\View $this */

use yii\helpers\Html;
use yii\helpers\Url;

// As secções da apresentação do hotel (#servicos...) estão na landing. O cliente com sessão tem a área pessoal
// em site/index, por isso para ele a apresentação fica em site/hotel. Na própria página, as âncoras são locais.
$user = Yii::$app->user;
$route = Yii::$app->controller->route;
$landing = !$user->isGuest && !$user->can('accessBackend') ? '/site/hotel' : '/site/index';
$naLanding = $route === ltrim($landing, '/');
$anchor = static fn(string $id): string => $naLanding ? '#' . $id : Url::to([$landing, '#' => $id]);
?>
<header class="pg-header" id="pg-header">
    <div class="pg-container pg-header__inner">
        <a class="pg-logo" href="<?= Url::home() ?>">
            <?= Html::img('@web/images/petGuestHotelLogo.png', [
                'alt' => 'PetGestHotel, ir para o início',
                'class' => 'pg-logo__img',
            ]) ?>
        </a>

        <button class="pg-nav-toggle" type="button" aria-expanded="false" aria-controls="pg-nav" aria-label="Abrir menu">
            <span></span><span></span><span></span>
        </button>

        <nav class="pg-nav" id="pg-nav" aria-label="Principal">
            <a href="<?= $anchor('servicos') ?>">Serviços</a>
            <a href="<?= $anchor('como-funciona') ?>">Como funciona</a>
            <a href="<?= $anchor('app') ?>">A app</a>
            <a href="<?= $anchor('perguntas') ?>">Perguntas</a>
            <a href="<?= Url::to(['/site/about']) ?>"<?= Yii::$app->controller->route === 'site/about' ? ' aria-current="page"' : '' ?>>Sobre nós</a>

            <div class="pg-nav__actions">
                <?php if (Yii::$app->user->isGuest): ?>
                    <a class="pg-btn pg-btn--outline" href="<?= Url::to(['/site/login']) ?>">Entrar</a>
                    <a class="pg-btn pg-btn--primary" href="<?= Url::to(['/site/signup']) ?>">Criar conta</a>
                <?php else: ?>
                    <?php if (Yii::$app->user->can('viewOwnBooking')): ?>
                        <?= $this->render('_notificacoes') ?>
                    <?php endif; ?>
                    <div class="dropdown">
                        <?php
                        $identity = Yii::$app->user->identity;
                        $perfilMenu = $identity->userProfile;
                        $iniciais = \common\models\UserProfile::initialsOf(trim((string) ($perfilMenu->nome ?? '')) ?: $identity->username);
                        $fotoMenu = $perfilMenu?->getAvatarUrl();
                        ?>
                        <button type="button" class="dropbtn" onclick="myFunction()" aria-label="Menu da conta" aria-controls="myDropdown"
                                data-avatar data-initials="<?= Html::encode($iniciais) ?>"><?= $fotoMenu ? Html::img($fotoMenu, ['alt' => '']) : Html::encode($iniciais) ?></button>
                        <div id="myDropdown" class="dropdown-content">
                            <span class="dropdown-user"><?= Html::encode(Yii::$app->user->identity->username) ?></span>
                            <a href="<?= Url::to(['/perfil/index']) ?>">O meu perfil</a>
                            <?php
                            if(Yii::$app->user->can("accessBackend")){
                                ?> <?= Html::a('Ir para o Backend', Yii::$app->urlManagerBackend->createAbsoluteUrl(['site/index'])) ?><?php
                            }
                            else if(Yii::$app->user->can("viewOwnBooking") && Yii::$app->user->can("viewOwnAnimal")){
                                ?>
                                <?= Html::a('As minhas reservas', ['booking/index']) ?>
                                <?= Html::a('Os meus animais', ['pet/index']) ?>
                                <?= Html::a('Mensagens', ['/conversa/index']) ?>
                                <?php
                            }
                            ?>

                            <?= Html::a('Sair', ['/site/logout'], ['data-method' => 'post',]) ?>
                        </div>
                    </div>
                <?php endif; ?>
            </div>
        </nav>
    </div>
</header>

<script>
    function myFunction() {
        document.getElementById("myDropdown").classList.toggle("show");
    }

    // Fecha o dropdown se clicar fora
    window.onclick = function(event) {
        if (!event.target.matches('.dropbtn')) {
            var dropdowns = document.getElementsByClassName("dropdown-content");
            for (var i = 0; i < dropdowns.length; i++) {
                var openDropdown = dropdowns[i];
                if (openDropdown.classList.contains('show')) {
                    openDropdown.classList.remove('show');
                }
            }
        }
    }
</script>
