<?php

declare(strict_types=1);

$params = array_merge(
    require __DIR__ . '/../../common/config/params.php',
    require __DIR__ . '/../../common/config/params-local.php',
    require __DIR__ . '/params.php',
    require __DIR__ . '/params-local.php',
);

return [
    'id' => 'app-frontend',
    'basePath' => dirname(__DIR__),
    'bootstrap' => ['log'],
    'controllerNamespace' => 'frontend\controllers',
    'modules' => [
        'api' => [
            'class' => 'common\modules\api\Module',
        ],
    ],
    'components' => [
        'assetManager' => [
            // acrescenta ?v=<data do ficheiro> ao CSS/JS, para o browser não usar versões antigas
            'appendTimestamp' => true,
        ],
        'request' => [
            'csrfParam' => '_csrf-frontend',
            'enableCsrfValidation' => false,
            'parsers' => [
                'application/json' => 'yii\web\JsonParser',
            ],
        ],
        'log' => [
            'traceLevel' => YII_DEBUG ? 3 : 0,
            'targets' => [
                [
                    'class' => \yii\log\FileTarget::class,
                    'levels' => ['error', 'warning'],
                ],
            ],
        ],
        'errorHandler' => [
            'errorAction' => 'site/error',
        ],
        'urlManager' => [
            'enablePrettyUrl' => true,
            'showScriptName' => false,
            'rules' => [
                ['class' => 'yii\rest\UrlRule', 'controller' => ['api/animais' => 'api/animal']],
                [
                    'class' => 'yii\rest\UrlRule',
                    'controller' => ['api/bookings' => 'api/booking'],
                    'extraPatterns' => [
                        'GET ativas' => 'ativas',
                        'GET passadas' => 'passadas',
                    ],
                ],
            ],
        ],
    ],
    'params' => $params,
];
