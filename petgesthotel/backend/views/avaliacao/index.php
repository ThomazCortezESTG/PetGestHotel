<?php

declare(strict_types=1);

/**
 * @var yii\web\View $this
 * @var common\models\Avaliacao[] $avaliacoes
 * @var int $totalAvaliacoes
 * @var float $mediaAvaliacoes
 */

use yii\helpers\Html;

$this->title = 'Gestão de Avaliações';
$this->params['breadcrumbs'][] = $this->title;
?>

<div class="card shadow-sm">
    <div class="card-header d-flex justify-content-between align-items-center">
        <h3 class="card-title mb-0">
            <i class="fas fa-star text-warning mr-2"></i>Avaliações e Comentários dos Clientes
        </h3>
        <span class="badge badge-warning px-3 py-2">
            ★ <?= number_format($mediaAvaliacoes, 1, ',', '.') ?> / 5 (<?= $totalAvaliacoes ?>)
        </span>
    </div>

    <div class="card-body p-0">
        <?php if (empty($avaliacoes)): ?>
            <div class="p-4 text-center text-muted">
                Ainda não existem avaliações registadas.
            </div>
        <?php else: ?>
            <div class="table-responsive">
                <table class="table table-hover align-middle mb-0">
                    <thead class="thead-light">
                    <tr>
                        <th>Reserva</th>
                        <th>Cliente</th>
                        <th>Classificação</th>
                        <th>Comentário</th>
                        <th>Data</th>
                        <th>Estado</th>
                        <th class="text-right">Ações</th>
                    </tr>
                    </thead>
                    <tbody>
                    <?php foreach ($avaliacoes as $avaliacao): ?>
                        <tr>
                            <td>
                                <?= Html::a(
                                    'Reserva #' . $avaliacao->id_booking,
                                    ['/booking/view', 'id' => $avaliacao->id_booking],
                                    ['class' => 'font-weight-bold']
                                ) ?>
                            </td>
                            <td><?= Html::encode($avaliacao->user->username ?? 'Cliente #' . $avaliacao->id_user) ?></td>
                            <td class="text-warning" style="white-space: nowrap;">
                                <?= str_repeat('★', (int) $avaliacao->classificacao) . str_repeat('☆', 5 - (int) $avaliacao->classificacao) ?>
                            </td>
                            <td style="max-width: 380px;">
                                <?php if (!empty($avaliacao->comentario)): ?>
                                    <?= nl2br(Html::encode($avaliacao->comentario)) ?>
                                <?php else: ?>
                                    <span class="text-muted font-italic">Sem comentário escrito</span>
                                <?php endif; ?>
                            </td>
                            <td style="white-space: nowrap;">
                                <?= Yii::$app->formatter->asDate($avaliacao->created_at, 'dd/MM/yyyy') ?>
                            </td>
                            <td>
                                <?php if ($avaliacao->visivel): ?>
                                    <span class="badge badge-success">Visível</span>
                                <?php else: ?>
                                    <span class="badge badge-secondary">Oculta</span>
                                <?php endif; ?>
                            </td>
                            <td class="text-right" style="white-space: nowrap;">
                                <?= Html::a(
                                    $avaliacao->visivel ? 'Ocultar' : 'Mostrar',
                                    ['toggle-visivel', 'id' => $avaliacao->id],
                                    [
                                        'class' => 'btn btn-sm btn-outline-secondary mr-1',
                                        'data-method' => 'post',
                                    ]
                                ) ?>

                                <?php if (Yii::$app->user->can('admin')): ?>
                                    <?= Html::a(
                                        '<i class="fas fa-trash"></i> Eliminar',
                                        ['delete', 'id' => $avaliacao->id],
                                        [
                                            'class' => 'btn btn-sm btn-danger',
                                            'data-confirm' => 'Tem a certeza que pretende eliminar este comentário permanentemente?',
                                            'data-method' => 'post',
                                        ]
                                    ) ?>
                                <?php endif; ?>
                            </td>
                        </tr>
                    <?php endforeach; ?>
                    </tbody>
                </table>
            </div>
        <?php endif; ?>
    </div>
</div>