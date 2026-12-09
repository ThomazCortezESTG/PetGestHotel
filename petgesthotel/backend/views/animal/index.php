<?php

use common\models\Animal;
use yii\helpers\Html;
use yii\helpers\Url;
use yii\grid\ActionColumn;
use yii\grid\GridView;

/** @var yii\web\View $this */
/** @var backend\models\AnimalSearch $searchModel */
/** @var yii\data\ActiveDataProvider $dataProvider */

$this->title = 'Animals';
$this->params['breadcrumbs'][] = $this->title;
?>
<div class="animal-index">

    <h1><?= Html::encode($this->title) ?></h1>

    <p>
        <?= Html::a('Create Animal', ['create'], ['class' => 'btn btn-success']) ?>
    </p>

    <?php // echo $this->render('_search', ['model' => $searchModel]); ?>

    <?= GridView::widget([
        'dataProvider' => $dataProvider,
        'filterModel' => $searchModel,
        'columns' => [
            ['class' => 'yii\grid\SerialColumn'],

            [
                'label' => 'Foto',
                'format' => 'raw',
                'contentOptions' => ['style' => 'width:70px'],
                'value' => function (Animal $model) {
                    if (!$model->foto) {
                        return Html::tag('span', '<i class="fas fa-paw"></i>', [
                            'class' => 'd-inline-flex align-items-center justify-content-center rounded-circle bg-light text-muted',
                            'style' => 'width:48px;height:48px',
                        ]);
                    }
                    return Html::img(['foto', 'id' => $model->id, 'v' => substr($model->foto, 0, 8)], [
                        'alt' => $model->nome,
                        'class' => 'rounded-circle',
                        'style' => 'width:48px;height:48px;object-fit:cover',
                        'loading' => 'lazy',
                    ]);
                },
            ],
            'nome',
            'data',
            'vacinas:ntext',
            'observacoes',
            //'id_user',
            //'id_raca_principal',
            //'id_raca_secundaria',
            [
                'class' => ActionColumn::className(),
                'urlCreator' => function ($action, Animal $model, $key, $index, $column) {
                    return Url::toRoute([$action, 'id' => $model->id]);
                 }
            ],
        ],
    ]); ?>


</div>
