<?php

declare(strict_types=1);

namespace backend\controllers;

use common\models\Fatura;
use Yii;
use yii\data\ActiveDataProvider;
use yii\filters\AccessControl;
use yii\helpers\Url;
use yii\web\Controller;
use yii\web\NotFoundHttpException;

/**
 * Faturas no back-office: a lista de todas as faturas emitidas e o documento de cada uma.
 * As faturas emitem-se na reserva (BookingController::actionPagar) e não se alteram nem apagam.
 */
class FaturaController extends Controller
{
    public function behaviors(): array
    {
        return [
            'access' => [
                'class' => AccessControl::class,
                'rules' => [
                    ['allow' => true, 'roles' => ['createInvoice']],
                ],
            ],
        ];
    }

    /**
     * @param string $q pesquisa por número ("FR 2026/3" ou "3"), nome, NIF ou e-mail do cliente
     */
    public function actionIndex(string $q = '')
    {
        $q = trim($q);
        $query = Fatura::find()->orderBy(['ano' => SORT_DESC, 'numero' => SORT_DESC]);
        if ($q !== '') {
            $cond = ['or',
                ['like', 'cliente_nome', $q],
                ['like', 'cliente_nif', $q],
                ['like', 'cliente_email', $q],
            ];
            // "FR 2026/3", "2026/3" ou só "3"
            if (preg_match('~^(?:[A-Za-z]+\s*)?(?:(\d{4})\s*/\s*)?(\d+)$~', $q, $m)) {
                $cond[] = array_filter(['numero' => (int) $m[2], 'ano' => $m[1] !== '' ? (int) $m[1] : null], static fn ($v) => $v !== null);
            }
            $query->where($cond);
        }

        $totais = Fatura::find()
            ->select(['n' => 'COUNT(*)', 'total' => 'COALESCE(SUM(total), 0)'])
            ->where(['ano' => (int) date('Y')])
            ->asArray()->one();

        return $this->render('index', [
            'dataProvider' => new ActiveDataProvider(['query' => $query, 'pagination' => ['pageSize' => 30], 'sort' => false]),
            'q' => $q,
            'totais' => $totais,
        ]);
    }

    /** O documento da fatura, pronto a imprimir ou guardar em PDF. */
    public function actionView(int $id): string
    {
        $fatura = Fatura::find()->with('linhas')->where(['id' => $id])->one();
        if ($fatura === null) {
            throw new NotFoundHttpException('Esta fatura não existe.');
        }
        return $this->renderPartial('@common/views/fatura/documento', [
            'fatura' => $fatura,
            'voltar' => Url::to(['index']),
        ]);
    }
}
