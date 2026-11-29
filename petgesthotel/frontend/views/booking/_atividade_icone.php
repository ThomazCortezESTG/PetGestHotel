<?php

declare(strict_types=1);

/**
 * Ícone de uma atividade do diário (traço, como os restantes ícones do site). Decorativo.
 *
 * @var string $tipo Historico::TIPO_*
 * @var int|null $size
 */

use common\models\Historico;

$size ??= 20;
$paths = [
    Historico::TIPO_REFEICAO => '<path d="M3.5 11.5h17a8.5 8.5 0 0 1-17 0z"/><path d="M8.5 7.5c0-1.4 1-1.8 1-3.2M12 7.5c0-1.4 1-1.8 1-3.2M15.5 7.5c0-1.4 1-1.8 1-3.2"/>',
    Historico::TIPO_PASSEIO => '<circle cx="6" cy="19" r="2"/><circle cx="18" cy="5" r="2"/><path d="M8 19h8.5a3.5 3.5 0 0 0 0-7h-9a3.5 3.5 0 0 1 0-7H16"/>',
    Historico::TIPO_BRINCADEIRA => '<circle cx="12" cy="12" r="8.5"/><path d="M5.2 7.2c3 1.6 4.8 5 4.6 12.4M18.8 16.8c-3-1.6-4.8-5-4.6-12.4"/>',
    Historico::TIPO_MEDICACAO => '<path d="M10.5 20.5a5 5 0 0 1-7-7l7-7a5 5 0 0 1 7 7z"/><path d="M7 10l7 7"/>',
    Historico::TIPO_BANHO => '<path d="M3.5 12h17v1.5a5.5 5.5 0 0 1-5.5 5.5H9a5.5 5.5 0 0 1-5.5-5.5z"/><path d="M6 12V6.5a2.5 2.5 0 0 1 5 0M7 19l-1 2M17 19l1 2"/>',
    Historico::TIPO_DORMIR => '<path d="M20 14.5A8.5 8.5 0 1 1 9.5 4a6.5 6.5 0 0 0 10.5 10.5z"/>',
    Historico::TIPO_OUTRO => '<circle cx="5.5" cy="10" r="2"/><circle cx="9.5" cy="5.8" r="2"/><circle cx="14.5" cy="5.8" r="2"/><circle cx="18.5" cy="10" r="2"/><path d="M12 11.5c-3 0-6 3.6-6 6.2 0 1.7 1.3 2.3 2.6 2.3 1.4 0 2.2-.8 3.4-.8s2 .8 3.4.8c1.3 0 2.6-.6 2.6-2.3 0-2.6-3-6.2-6-6.2z"/>',
];
?>
<svg class="pg-act-icon" viewBox="0 0 24 24" width="<?= $size ?>" height="<?= $size ?>" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><?= $paths[$tipo] ?? $paths[Historico::TIPO_OUTRO] ?></svg>
