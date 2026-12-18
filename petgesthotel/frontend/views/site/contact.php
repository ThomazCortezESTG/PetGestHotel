<?php

declare(strict_types=1);

/**
 * Página "Contacte-nos": formulário à esquerda, fotografia e contactos diretos à direita.
 * Em computador cabe tudo no ecrã, sem scroll. No telemóvel o formulário vem primeiro.
 * Usa o layout "landing" (definido no SiteController::actionContact).
 *
 * @var yii\web\View $this
 * @var yii\bootstrap5\ActiveForm $form
 * @var \frontend\models\ContactForm $model
 */

use frontend\models\ContactForm;
use yii\bootstrap5\ActiveForm;
use yii\bootstrap5\Html;
use yii\captcha\Captcha;
use yii\helpers\Url;

$this->title = 'Contacte-nos | PetGestHotel';
$this->params['meta_description'] = 'Fale com o PetGestHotel: telefone, email, morada em Leiria e formulário de contacto.';

$hotel = Yii::$app->params['hotel'];
$mapa = 'https://www.google.com/maps/search/?api=1&query=' . rawurlencode($hotel['morada'] . ', ' . $hotel['codigoPostal']);

$campo = ['options' => ['class' => 'pg-contact__field']];
$campoLargo = ['options' => ['class' => 'pg-contact__field pg-contact__field--full']];
?>

<section class="pg-contact" aria-labelledby="contacto-title">
    <div class="pg-container pg-contact__grid">
        <div class="pg-contact__main">
            <h1 class="pg-contact__title" id="contacto-title">Envie-nos uma mensagem</h1>
            <p class="pg-contact__lead">Respondemos por email <?= Html::encode($hotel['tempoResposta']) ?>.</p>

            <?php $form = ActiveForm::begin(['id' => 'contact-form', 'options' => ['class' => 'pg-contact__form']]); ?>

                <?= $form->field($model, 'name', $campo)->textInput(['autocomplete' => 'name']) ?>

                <?= $form->field($model, 'email', $campo)->input('email', ['autocomplete' => 'email']) ?>

                <?= $form->field($model, 'subject', $campoLargo)
                    ->dropDownList(ContactForm::ASSUNTOS, ['prompt' => 'Escolha um assunto']) ?>

                <?= $form->field($model, 'body', $campoLargo)->textarea([
                    'rows' => 4,
                    'placeholder' => 'Se for sobre uma reserva, indique as datas e o nome e a espécie do animal.',
                ]) ?>

                <?= $form->field($model, 'verifyCode', $campo)->widget(Captcha::class, [
                    'template' => '<div class="pg-contact__captcha">{image}{input}</div>',
                    'imageOptions' => [
                        'class' => 'pg-contact__captcha-img',
                        'alt' => 'Código de verificação. Clique para gerar outro.',
                        'title' => 'Clique para gerar outro código',
                    ],
                    'options' => ['class' => 'form-control', 'autocomplete' => 'off', 'autocapitalize' => 'off', 'spellcheck' => 'false'],
                ])->hint('Não consegue ler? Clique na imagem.') ?>

                <?= Html::submitButton('Enviar mensagem', [
                    'class' => 'pg-btn pg-btn--primary pg-contact__submit',
                    'name' => 'contact-button',
                ]) ?>

            <?php ActiveForm::end(); ?>
        </div>

        <aside class="pg-contact__side" aria-label="Contactos diretos">
            <?= Html::img('@web/images/borzoiEmail.webp', [
                'class' => 'pg-contact__photo',
                'alt' => '',
                'width' => 1344,
                'height' => 756,
            ]) ?>

            <dl class="pg-contact__info">
                <div>
                    <dt>Telefone</dt>
                    <dd><a href="tel:<?= Html::encode(str_replace(' ', '', $hotel['telefone'])) ?>"><?= Html::encode($hotel['telefone']) ?></a></dd>
                </div>
                <div>
                    <dt>Email</dt>
                    <dd><a href="mailto:<?= Html::encode($hotel['email']) ?>"><?= Html::encode($hotel['email']) ?></a></dd>
                </div>
                <div>
                    <dt>Morada</dt>
                    <dd><a href="<?= Html::encode($mapa) ?>" target="_blank" rel="noopener"><?= Html::encode($hotel['morada']) ?><br><?= Html::encode($hotel['codigoPostal']) ?></a></dd>
                </div>
                <div>
                    <dt>Entradas e saídas</dt>
                    <?php foreach ($hotel['horario'] as $dias => $horas): ?>
                        <dd><?= Html::encode($dias) ?>, <?= Html::encode($horas) ?></dd>
                    <?php endforeach; ?>
                </div>
            </dl>

            <p class="pg-contact__note">Talvez a resposta já esteja nas <a href="<?= Url::to(['/site/index', '#' => 'perguntas']) ?>">perguntas frequentes</a>.</p>
        </aside>
    </div>
</section>
