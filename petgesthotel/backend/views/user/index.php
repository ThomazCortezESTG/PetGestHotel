<?php

use common\models\User;
use yii\helpers\Html;
use yii\helpers\Url;
use yii\grid\ActionColumn;
use yii\grid\GridView;

/** @var yii\web\View $this */
/** @var backend\models\UserSearch $searchModel */
/** @var yii\data\ActiveDataProvider $dataProvider */

$this->title = 'Users';
$this->params['breadcrumbs'][] = $this->title;
?>
<div class="user-index">

    <h1><?= Html::encode($this->title) ?></h1>

    <p>
        <?= Html::a('Create User', ['create'], ['class' => 'btn btn-success']) ?>
    </p>

    <?php // echo $this->render('_search', ['model' => $searchModel]); ?>

    <?= GridView::widget([
            'dataProvider' => $dataProvider,
            'filterModel' => $searchModel,
            'columns' => [
                    ['class' => 'yii\grid\SerialColumn'],

                    'id',
                    'username',
                    [
                            'attribute' => 'nome',
                            'label' => 'Nome',
                            'value' => function ($model) {
                                return $model->userProfile ? $model->userProfile->nome : null;
                            },
                    ],
                    [
                            'attribute' => 'n_contribuinte',
                            'label' => 'NIF',
                            'value' => function ($model) {
                                return $model->userProfile ? $model->userProfile->n_contribuinte : null;
                            },
                    ],
                    'email:email',
                    [
                            'attribute' => 'role',
                            'label' => 'Papel',
                            'format' => 'raw',
                            'filter' => [
                                    'admin' => 'Admin',
                                    'colaborador' => 'Colaborador',
                                    'cliente' => 'Cliente',
                            ],
                            'filterInputOptions' => [
                                    'class' => 'form-control',
                                    'prompt' => 'Todos',
                            ],
                            'value' => function ($model) {
                                $papel = \common\components\Papeis::de((int) $model->id);
                                $cor = ['admin' => 'danger', 'colaborador' => 'primary', 'cliente' => 'secondary'][$papel] ?? 'light';
                                return '<span class="badge badge-' . $cor . '">' . Html::encode(\common\components\Papeis::nome($papel)) . '</span>';
                            },
                    ],
                    'status',
                //'auth_key',
                //'password_hash',
                //'password_reset_token',
                //'created_at',
                //'updated_at',
                //'verification_token',
                    [
                            'class' => ActionColumn::className(),
                            'urlCreator' => function ($action, User $model, $key, $index, $column) {
                                return Url::toRoute([$action, 'id' => $model->id]);
                            }
                    ],
            ],
    ]); ?>


</div>
