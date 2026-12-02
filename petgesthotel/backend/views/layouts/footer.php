<?php

use yii\helpers\Html;
use yii\helpers\Url;

?>
<footer class="main-footer">
    <strong>Copyright &copy; <?= date('Y') ?> <?= Html::a('PetGestHotel', Url::home()) ?>.</strong>
    Todos os direitos reservados.
    <div class="float-right d-none d-sm-inline-block">
        <?= Html::a('Contactos & Suporte', ['/site/contact'], ['class' => 'text-muted mr-3']) ?>
        <b>Versão</b> 1.0.0
    </div>
</footer>