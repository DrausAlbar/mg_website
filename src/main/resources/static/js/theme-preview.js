// "Mi perfil": al elegir un tema, la página se pinta con él para ver cómo queda.
// Solo es una vista previa; se guarda con el botón "Guardar perfil".
(function () {
    'use strict';
    var root = document.documentElement;
    document.querySelectorAll('input[name="theme"]').forEach(function (input) {
        input.addEventListener('change', function () {
            if (!input.checked) {
                return;
            }
            root.style.setProperty('--mg-accent', input.dataset.accent);
            root.style.setProperty('--mg-base', input.dataset.base);
        });
    });
})();
