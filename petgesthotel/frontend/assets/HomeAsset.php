<?php

declare(strict_types=1);

namespace frontend\assets;

use yii\web\AssetBundle;

/**
 * Página inicial do cliente (site/home). Reutiliza a área de cliente (perfil.css), as medalhas (pet.css)
 * e os cartões e o diário das reservas (booking.css).
 */
class HomeAsset extends AssetBundle
{
    public $basePath = '@webroot';
    public $baseUrl = '@web';
    public $css = [
        'css/perfil.css',
        'css/pet.css',
        'css/booking.css',
        'css/home.css',
    ];
    public $js = [
        'js/pendulum.js',
        'js/medalhas.js',
    ];
    public $depends = [
        AppAsset::class,
    ];
}
