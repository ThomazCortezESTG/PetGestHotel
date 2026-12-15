<?php

declare(strict_types=1);

/**
 * Layout do login do back-office: formulário à esquerda e fotografia à direita,
 * igual ao das páginas de autenticação do frontend (frontend/views/layouts/auth.php).
 *
 * @var yii\web\View $this
 * @var string $content
 */

use backend\assets\AuthAsset;
use common\widgets\Alert;
use yii\helpers\Html;

AuthAsset::register($this);

$frontendUrl = Yii::$app->params['frontendUrl'];
?>
<?php $this->beginPage() ?>
<!DOCTYPE html>
<html lang="<?= Yii::$app->language ?>" data-bs-theme="light">
<head>
    <meta charset="<?= Yii::$app->charset ?>">
    <meta name="viewport" content="width=device-width, initial-scale=1">
    <?php $this->registerCsrfMetaTags() ?>
    <title><?= Html::encode($this->title) ?></title>
    <link rel="icon" type="image/x-icon" href="<?= Html::encode($frontendUrl . '/favicon.ico') ?>">
    <?php $this->head() ?>
</head>
<body>
<?php $this->beginBody() ?>

<main id="main" class="pg-auth" role="main">
    <div class="pg-auth__panel">
        <?= Html::a(
            Html::img($frontendUrl . '/images/petGuestHotelLogo.png', ['alt' => Yii::$app->name]),
            $frontendUrl . '/',
            ['class' => 'pg-auth__logo', 'title' => 'Ir para o site público'],
        ) ?>
        <div class="pg-auth__content">
            <?= Alert::widget() ?>
            <?= $content ?>
        </div>
    </div>
    <div class="pg-auth__photo">
        <?= Html::img('@web/images/borzoiOculos.webp', ['alt' => '']) ?>
    </div>
</main>

<?php $this->endBody() ?>
</body>
</html>
<?php $this->endPage() ?>
