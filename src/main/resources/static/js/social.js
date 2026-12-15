/* Página /social: actualiza cada 20 s quién está conectado y los mensajes sin leer. */
(function () {
    const script = document.currentScript;
    const initialFriends = parseInt(script.dataset.friends || '0', 10);
    const initialPending = parseInt(script.dataset.pending || '0', 10);
    const REFRESH_MS = 20000;

    function rowFor(username) {
        return Array.from(document.querySelectorAll('#friend-list [data-username]'))
            .find(function (li) { return li.dataset.username === username; });
    }

    async function refresh() {
        let data;
        try {
            data = await MgSocial.api('social/api/friends');
        } catch (e) {
            return; // se reintenta en el siguiente ciclo
        }

        data.friends.forEach(function (f) {
            const li = rowFor(f.username);
            if (!li) {
                return;
            }
            const dot = li.querySelector('.mg-dot');
            dot.classList.toggle('online', f.online);
            dot.title = f.online ? 'Conectado' : 'Desconectado';
            const badge = li.querySelector('.mg-unread');
            badge.textContent = f.unread;
            badge.classList.toggle('d-none', f.unread === 0);
        });

        // Nuevos amigos o solicitudes: se avisa en vez de recargar (podría estar escribiendo)
        if (data.friends.length !== initialFriends || data.pendingRequests !== initialPending) {
            document.getElementById('social-news').classList.remove('d-none');
        }
    }

    setInterval(refresh, REFRESH_MS);
})();
