<?php

declare(strict_types=1);

/**
 * Silhuetas animadas ao lado de "Hoje no hotel": um cão e/ou um gato, conforme quem está na estadia,
 * a abanar a cauda (ver .pg-guest em home.css). Decorativo.
 *
 * @var common\models\Booking $booking
 */

$especies = [];
foreach ($booking->bookingAnimalQuartos as $l) {
    $especies[$l->animal?->getEspecie() === 'Gato' ? 'gato' : 'cao'] = true;
}
// cão primeiro, depois gato (se houver os dois)
$mostrar = array_values(array_filter(['cao', 'gato'], static fn ($e) => isset($especies[$e])));
if ($mostrar === []) {
    $mostrar = ['cao'];
}
?>
<span class="pg-guests" aria-hidden="true">
    <?php foreach ($mostrar as $i => $e): ?>
        <?php if ($e === 'cao'): ?>
            <svg class="pg-guest pg-guest--cao" viewBox="0 0 48 36" width="40" height="30" style="--d: <?= $i * 0.35 ?>s">
                <path class="pg-guest__tail" d="M11 15.5C7.5 14.5 5 11.5 3.5 7.5" fill="none" stroke="currentColor" stroke-width="2.6" stroke-linecap="round"/>
                <path fill="currentColor" d="M10 14.5c4-2 12-1.2 18-2.2 3-.6 5-4 7-7 1.5-2.2 4-2.8 6-1.8l3 1c1.2.4 1.2 1.6.1 2l-2.6 1C40.5 9.5 39 11 37.6 12.6c-1 3.4-1.4 6.4-1 9.4l.5 9.8 1.9 1.4c.4.3.2.9-.3.9h-3.4l-1.6-11.4c-2.5 1-6.5 1.5-10.5 1L18.4 32l1.8 1.3c.4.3.2.9-.3.9h-3.6L17 23.3c-2.6-.8-4.4 1.6-4.4 4.6l.6 4.3 1.7 1.2c.4.3.2.9-.3.9h-3.5l-1.6-7.4C8.6 23 9 17.5 10 14.5z"/>            </svg>
        <?php else: ?>
            <svg class="pg-guest pg-guest--gato" viewBox="0 0 40 40" width="30" height="30" style="--d: <?= $i * 0.35 ?>s">
                <path class="pg-guest__tail" d="M15 36.5C8.5 37 4.8 32 6.6 26c1.4-4.6 5.4-7.6 3.6-12.4-.7-1.9-2.6-2.4-4.2-1.4" fill="none" stroke="currentColor" stroke-width="2.6" stroke-linecap="round"/>
                <path fill="currentColor" d="M13.5 38c-2-7-.6-13.2 4.6-17 3.6-2.6 5.8-3.2 6.8-9.6.6-4 2-6 4.2-7l.9-3 2.2 2.6 2.3-1.6.5 3.4c1.3.9 1.9 2.8 2.9 4.8-.7 1.7-2.2 2.2-3.7 2 .8 3.4 2.4 7.4 1.4 11.8-.9 4-3.6 6.6-3.3 11l1.5 2.6z"/>
            </svg>
        <?php endif; ?>
    <?php endforeach; ?>
</span>
