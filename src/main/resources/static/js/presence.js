/* Latido de presencia: mantiene al usuario como "conectado" mientras tenga la web abierta. */
(function () {
    const meta = document.querySelector('meta[name="mg-base"]');
    const base = ((meta && meta.getAttribute('content')) || '/').replace(/\/?$/, '/');
    const INTERVAL_MS = 45000; // el servidor considera conectado a quien dio señales en los últimos 2 min

    setInterval(function () {
        fetch(base + 'social/api/heartbeat', { credentials: 'same-origin' }).catch(function () { });
    }, INTERVAL_MS);
})();
