/* PetGestHotel — medalhas penduradas fora da página dos animais: página inicial (Os meus animais)
   e diário da estadia (página inicial e página da reserva).
   Usam o mesmo pêndulo (pendulum.js): balançam ao abrir, em cascata, e podem ser agarradas com o rato.
   Dentro de um link, arrastar não abre o link (o pendulum.js trata disso). */
(function () {
    'use strict';

    if (!window.PgPendulum || window.matchMedia('(prefers-reduced-motion: reduce)').matches) {
        return;
    }

    var visivel = function (el) { return el.offsetParent !== null; };

    document.querySelectorAll('.pg-home__pets .pg-medal, .pg-diary__who .pg-medal').forEach(function (el, i) {
        if (!visivel(el) || el.classList.contains('is-physics')) {
            return;
        }
        new window.PgPendulum(el, {
            handle: el.querySelector('.pg-medal__disc'),
            angle: i % 2 ? 0.34 : -0.38,          // alternam o lado para não parecerem todas iguais
            delay: 250 + Math.min(i, 8) * 90      // em cascata
        });
    });
}());
