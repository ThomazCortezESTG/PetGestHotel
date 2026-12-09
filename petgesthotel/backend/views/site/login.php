<?php

declare(strict_types=1);

/**
 * @var yii\web\View $this
 * @var common\models\LoginForm $model
 */

use yii\bootstrap4\ActiveForm;
use yii\helpers\Html;

$this->title = 'Acesso ao Back-Office | PetGestHotel';

$frontendBaseUrl = rtrim(str_replace('\\', '/', dirname(Yii::$app->request->baseUrl, 2)), '/') . '/frontend/web';
$logoUrl = null;
$frontendWebDir = Yii::getAlias('@frontend/web', false);

if ($frontendWebDir && is_dir($frontendWebDir)) {
    foreach (['img', 'images', ''] as $subDir) {
        $dir = $subDir !== '' ? $frontendWebDir . '/' . $subDir : $frontendWebDir;
        $matches = glob($dir . '/*[lL][oO][gG][oO]*.{png,jpg,jpeg,svg,webp}', GLOB_BRACE) ?: [];
        if (!empty($matches)) {
            $fileName = basename($matches[0]);
            $logoUrl = $frontendBaseUrl . ($subDir !== '' ? '/' . $subDir : '') . '/' . $fileName;
            break;
        }
    }
}
?>

<style>
    .pg-bo-login-body {
        margin: 0;
        padding: 0;
        min-height: 100vh;
        background: #ffffff;
        font-family: -apple-system, BlinkMacSystemFont, "Segoe UI", Roboto, "Helvetica Neue", Arial, sans-serif;
        color: #0b2c46;
    }

    .pg-bo-split {
        display: grid;
        grid-template-columns: 1fr 1fr;
        min-height: 100vh;
    }

    /* Coluna esquerda: formulário */
    .pg-bo-left {
        display: flex;
        flex-direction: column;
        justify-content: center;
        padding: 3rem clamp(2rem, 6vw, 6.5rem);
        background: #ffffff;
    }

    .pg-bo-brand {
        display: inline-flex;
        align-items: center;
        text-decoration: none;
        margin-bottom: 2rem;
    }

    .pg-bo-brand img {
        max-height: 60px;
        width: auto;
        display: block;
    }

    .pg-bo-title {
        font-size: clamp(1.85rem, 2.6vw, 2.35rem);
        font-weight: 800;
        color: #0b2c46;
        margin: 0 0 0.45rem;
        letter-spacing: -0.02em;
    }

    .pg-bo-subtitle {
        color: #5b6b7c;
        font-size: 0.98rem;
        margin: 0 0 2rem;
    }

    .pg-bo-form .form-group {
        margin-bottom: 1.25rem;
    }

    .pg-bo-form label {
        display: block;
        font-weight: 600;
        font-size: 0.92rem;
        color: #0b2c46;
        margin-bottom: 0.45rem;
    }

    .pg-bo-input {
        width: 100%;
        height: 48px;
        padding: 0 1rem;
        border: 1.5px solid #d5dde5;
        border-radius: 10px;
        font-size: 0.98rem;
        color: #0b2c46;
        background-color: #f8fafc;
        transition: border-color 0.18s ease, background-color 0.18s ease, box-shadow 0.18s ease;
    }

    .pg-bo-input:focus {
        outline: none;
        border-color: #2d7a5e;
        background-color: #ffffff;
        box-shadow: 0 0 0 3px rgba(45, 122, 94, 0.14);
    }

    .pg-bo-input.is-invalid {
        border-color: #dc3545;
        background-color: #fff8f8;
    }

    .pg-bo-pass-wrap {
        position: relative;
    }

    .pg-bo-pass-wrap .pg-bo-input {
        padding-right: 2.85rem;
    }

    .pg-bo-eye {
        position: absolute;
        right: 0.75rem;
        top: 50%;
        transform: translateY(-50%);
        border: 0;
        background: transparent;
        color: #5b6b7c;
        cursor: pointer;
        padding: 0.25rem;
        display: inline-flex;
        align-items: center;
        justify-content: center;
    }

    .pg-bo-eye:hover {
        color: #0b2c46;
    }

    .pg-bo-row {
        display: flex;
        align-items: center;
        justify-content: space-between;
        margin: 0.5rem 0 1.5rem;
    }

    .pg-bo-row .custom-control-label,
    .pg-bo-row label {
        font-weight: 500;
        color: #475569;
        margin-bottom: 0;
        cursor: pointer;
    }

    .pg-bo-submit {
        width: 100%;
        height: 50px;
        border: 0;
        border-radius: 10px;
        background: #2d7a5e;
        color: #ffffff;
        font-size: 1rem;
        font-weight: 700;
        cursor: pointer;
        transition: background-color 0.18s ease, transform 0.1s ease;
    }

    .pg-bo-submit:hover {
        background: #24634c;
    }

    .pg-bo-submit:active {
        transform: translateY(1px);
    }

    .pg-bo-footer-link {
        margin-top: 1.75rem;
        padding-top: 1.25rem;
        border-top: 1px solid #edf2f7;
        display: flex;
        justify-content: space-between;
        align-items: center;
        font-size: 0.9rem;
    }

    .pg-bo-footer-link a {
        color: #2d7a5e;
        font-weight: 600;
        text-decoration: none;
    }

    .pg-bo-footer-link a:hover {
        text-decoration: underline;
    }

    /* Coluna direita: painel institucional */
    .pg-bo-right {
        position: relative;
        display: flex;
        flex-direction: column;
        justify-content: space-between;
        padding: 3.5rem;
        background: linear-gradient(145deg, #0b2c46 0%, #144552 55%, #2d7a5e 100%);
        color: #ffffff;
        overflow: hidden;
    }

    .pg-bo-right::before {
        content: "";
        position: absolute;
        inset: 0;
        opacity: 0.07;
        background-image: radial-gradient(#ffffff 2px, transparent 2px);
        background-size: 28px 28px;
        pointer-events: none;
    }

    .pg-bo-right__card {
        position: relative;
        z-index: 1;
        margin: auto 0;
        max-width: 440px;
    }

    .pg-bo-right__card h2 {
        font-size: 2rem;
        font-weight: 800;
        line-height: 1.2;
        margin-bottom: 1rem;
    }

    .pg-bo-right__card p {
        font-size: 1.05rem;
        line-height: 1.6;
        color: rgba(255, 255, 255, 0.85);
        margin-bottom: 2rem;
    }

    .pg-bo-features {
        list-style: none;
        padding: 0;
        margin: 0;
        display: grid;
        gap: 0.9rem;
    }

    .pg-bo-features li {
        display: flex;
        align-items: center;
        gap: 0.75rem;
        font-size: 0.95rem;
        color: rgba(255, 255, 255, 0.92);
    }

    .pg-bo-features__dot {
        width: 26px;
        height: 26px;
        border-radius: 8px;
        background: rgba(255, 255, 255, 0.14);
        display: inline-flex;
        align-items: center;
        justify-content: center;
        flex-shrink: 0;
    }

    .pg-bo-right__copy {
        position: relative;
        z-index: 1;
        font-size: 0.85rem;
        color: rgba(255, 255, 255, 0.65);
    }

    @media (max-width: 900px) {
        .pg-bo-split {
            grid-template-columns: 1fr;
        }
        .pg-bo-right {
            display: none;
        }
    }
</style>

<div class="pg-bo-split">
    <div class="pg-bo-left">
        <a href="<?= Html::encode($frontendBaseUrl . '/') ?>" class="pg-bo-brand" title="Ir para o site público">
            <?php if ($logoUrl !== null): ?>
                <?= Html::img($logoUrl, ['alt' => 'PetGestHotel']) ?>
            <?php else: ?>
                <span style="font-size: 1.65rem; font-weight: 800; color: #0b2c46;">PetGest<span style="color: #e86c3a;">Hotel</span></span>
            <?php endif; ?>
        </a>

        <h1 class="pg-bo-title">Acesso ao Back-Office</h1>
        <p class="pg-bo-subtitle">Inicie sessão para gerir reservas, check-ins, diários e avaliações.</p>

        <?php $form = ActiveForm::begin([
                'id' => 'login-form',
                'options' => ['class' => 'pg-bo-form'],
                'fieldConfig' => [
                        'template' => "{label}\n{input}\n{error}",
                        'inputOptions' => ['class' => 'pg-bo-input'],
                        'errorOptions' => ['class' => 'invalid-feedback d-block'],
                ],
        ]); ?>

        <?= $form->field($model, 'username')->textInput([
                'autofocus' => true,
                'placeholder' => 'Nome de utilizador ou e-mail',
        ]) ?>

        <?= $form->field($model, 'password', [
                'template' => "{label}\n<div class=\"pg-bo-pass-wrap\">{input}<button type=\"button\" class=\"pg-bo-eye\" aria-label=\"Mostrar ou ocultar palavra-passe\" onclick=\"pgTogglePass(this)\"><svg width=\"20\" height=\"20\" viewBox=\"0 0 24 24\" fill=\"none\" stroke=\"currentColor\" stroke-width=\"2\" stroke-linecap=\"round\" stroke-linejoin=\"round\"><path d=\"M1 12s4-8 11-8 11 8 11 8-4 8-11 8-11-8-11-8z\"/><circle cx=\"12\" cy=\"12\" r=\"3\"/></svg></button></div>\n{error}",
        ])->passwordInput([
                'id' => 'bo-password-input',
                'placeholder' => '••••••••',
        ]) ?>

        <div class="pg-bo-row">
            <?= $form->field($model, 'rememberMe', [
                    'options' => ['class' => 'mb-0'],
            ])->checkbox(['label' => 'Lembrar-me']) ?>
        </div>

        <?= Html::submitButton('Entrar no Painel', ['class' => 'pg-bo-submit', 'name' => 'login-button']) ?>

        <?php ActiveForm::end(); ?>

        <div class="pg-bo-footer-link">
            <a href="<?= Html::encode($frontendBaseUrl . '/') ?>">← Voltar ao site público</a>
            <span class="text-muted">Acesso exclusivo a colaboradores</span>
        </div>
    </div>

    <div class="pg-bo-right" aria-hidden="true">
        <div class="pg-bo-right__card">
            <h2>Gestão centralizada do hotel e dos hóspedes.</h2>
            <p>Acompanhe cada estadia em tempo real, comunique diretamente com os tutores e mantenha a operação organizada.</p>

            <ul class="pg-bo-features">
                <li>
                    <span class="pg-bo-features__dot">✓</span>
                    <span>Aprovação de reservas, check-in e check-out</span>
                </li>
                <li>
                    <span class="pg-bo-features__dot">✓</span>
                    <span>Registo diário de refeições, passeios e medicação</span>
                </li>
                <li>
                    <span class="pg-bo-features__dot">✓</span>
                    <span>Faturação, mensagens e moderação de avaliações</span>
                </li>
            </ul>
        </div>

        <div class="pg-bo-right__copy">
            © <?= date('Y') ?> PetGestHotel · Painel de Administração
        </div>
    </div>
</div>

<script>
    function pgTogglePass(btn) {
        var input = document.getElementById('bo-password-input');
        if (!input) return;
        input.type = input.type === 'password' ? 'text' : 'password';
    }
</script>