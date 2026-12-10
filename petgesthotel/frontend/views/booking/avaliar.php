<?php

use yii\helpers\Html;
use yii\widgets\ActiveForm;

/** @var yii\web\View $this */
/** @var common\models\Avaliacao $model */
/** @var common\models\Booking $booking */

$this->title = 'Avaliar Reserva #' . $booking->id;
$this->params['breadcrumbs'][] = ['label' => 'As Minhas Reservas', 'url' => ['index']];
$this->params['breadcrumbs'][] = ['label' => 'Reserva #' . $booking->id, 'url' => ['view', 'id' => $booking->id]];
$this->params['breadcrumbs'][] = 'Avaliar';
?>

<style>
    .star-rating {
        display: inline-flex;
        flex-direction: row-reverse;
        gap: 6px;
        font-size: 2rem;
    }
    .star-rating input {
        display: none;
    }
    .star-rating label {
        color: #ccc;
        cursor: pointer;
        margin: 0;
        transition: color 0.15s ease-in-out;
    }
    .star-rating input:checked ~ label,
    .star-rating label:hover,
    .star-rating label:hover ~ label {
        color: #f5b301;
    }
</style>

<div class="booking-avaliar container py-4">
    <div class="row justify-content-center">
        <div class="col-md-7">
            <div class="card shadow-sm">
                <div class="card-header bg-warning text-dark">
                    <h4 class="mb-0"><?= Html::encode($this->title) ?></h4>
                </div>
                <div class="card-body">
                    <p class="text-muted">
                        Estadia de <strong><?= Yii::$app->formatter->asDate($booking->datainicio) ?></strong>
                        a <strong><?= Yii::$app->formatter->asDate($booking->datafim) ?></strong>.
                        Partilhe a sua experiência com o PetGestHotel.
                    </p>

                    <?php $form = ActiveForm::begin(); ?>

                    <div class="mb-3">
                        <label class="form-label d-block fw-bold">Classificação</label>
                        <div class="star-rating">
                            <?php for ($i = 5; $i >= 1; $i--): ?>
                                <input type="radio"
                                       id="estrela-<?= $i ?>"
                                       name="Avaliacao[classificacao]"
                                       value="<?= $i ?>"
                                    <?= (int) $model->classificacao === $i ? 'checked' : '' ?>>
                                <label for="estrela-<?= $i ?>" title="<?= $i ?> estrela(s)">&#9733;</label>
                            <?php endfor; ?>
                        </div>
                        <?= Html::error($model, 'classificacao', ['class' => 'text-danger small mt-1']) ?>
                    </div>

                    <?= $form->field($model, 'comentario')->textarea([
                        'rows' => 4,
                        'placeholder' => 'Conte-nos como correu a estadia do seu animal (opcional)',
                    ]) ?>

                    <div class="d-flex justify-content-between mt-4">
                        <?= Html::a('Voltar', ['view', 'id' => $booking->id], ['class' => 'btn btn-outline-secondary']) ?>
                        <?= Html::submitButton('Submeter Avaliação', ['class' => 'btn btn-warning fw-bold']) ?>
                    </div>

                    <?php ActiveForm::end(); ?>
                </div>
            </div>
        </div>
    </div>
</div>
