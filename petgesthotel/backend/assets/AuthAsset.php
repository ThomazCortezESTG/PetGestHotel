<?php

declare(strict_types=1);

namespace backend\assets;

use Yii;
use yii\bootstrap5\BootstrapAsset;
use yii\web\AssetBundle;
use yii\web\YiiAsset;

/**
 * Estilo da página de login do back-office.
 *
 * Usa diretamente o CSS e o JS do frontend (classes .pg-auth), para os dois logins
 * ficarem sempre iguais sem duplicar código.
 */
class AuthAsset extends AssetBundle
{
    public $basePath = '@frontend/web';
    public $css = [
        'https://fonts.googleapis.com/css2?family=Bricolage+Grotesque:wght@500;700&family=Figtree:wght@400;600;700&display=swap',
        'css/petgest.css',
    ];
    public $js = [
        'js/petgest.js',
    ];
    public $depends = [
        YiiAsset::class,
        BootstrapAsset::class,
    ];

    public function init(): void
    {
        $this->baseUrl = Yii::$app->params['frontendUrl'];
        parent::init();
    }
}
