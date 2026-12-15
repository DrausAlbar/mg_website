/* Chat con un amigo (centro de /social?u=...): carga el historial, busca mensajes nuevos cada 3 s, envía sin
   recargar y permite borrar mensajes (solo se ocultan para quien los borra). */
(function () {
    const script = document.currentScript;
    const friend = script.dataset.friend;
    const maxLength = parseInt(script.dataset.max || '500', 10);
    const playUrl = script.dataset.play;
    const POLL_MS = 3000;

    const box = document.getElementById('chat-messages');
    const empty = document.getElementById('chat-empty');
    const form = document.getElementById('chat-form');
    const input = document.getElementById('chat-input');
    const count = document.getElementById('chat-count');
    const errorBox = document.getElementById('chat-error');
    const dot = document.getElementById('chat-dot');
    const status = document.getElementById('chat-status');

    const apiPath = 'social/api/chat/' + encodeURIComponent(friend);
    const shown = new Set();
    let lastId = 0;
    let polling = false;
    let sending = false;

    const timeFormat = new Intl.DateTimeFormat('es', { hour: '2-digit', minute: '2-digit' });
    const dateFormat = new Intl.DateTimeFormat('es', { day: '2-digit', month: '2-digit', hour: '2-digit', minute: '2-digit' });

    function formatTime(ms) {
        const date = new Date(ms);
        const today = new Date().toDateString() === date.toDateString();
        return (today ? timeFormat : dateFormat).format(date);
    }

    function showError(message) {
        errorBox.textContent = message;
        errorBox.classList.toggle('d-none', !message);
    }

    function setOnline(online) {
        dot.classList.toggle('online', online);
        status.textContent = online ? 'conectado' : 'desconectado';
    }

    function append(messages) {
        if (!messages.length) {
            if (lastId === 0) {
                empty.textContent = 'Todavía no hay mensajes. ¡Saluda!';
            }
            return;
        }
        const nearBottom = box.scrollHeight - box.scrollTop - box.clientHeight < 80;
        messages.forEach(function (m) {
            if (shown.has(m.id)) {
                return;
            }
            shown.add(m.id);
            lastId = Math.max(lastId, m.id);

            const bubble = document.createElement('div');
            bubble.className = 'mg-msg ' + (m.mine ? 'mine' : 'theirs');
            const text = document.createElement('div');
            text.className = 'mg-msg-text';
            text.textContent = m.content; // textContent: nunca se interpreta como HTML
            if (m.inviteGameId) {
                bubble.classList.add('mg-msg-invite');
                text.prepend(icon('fa-shuttle-space'), ' ');
                if (!m.mine) {
                    text.append(joinButton(m.inviteGameId));
                }
            }
            const time = document.createElement('div');
            time.className = 'mg-msg-time';
            time.textContent = formatTime(m.sentAtEpochMs);
            const hide = document.createElement('button');
            hide.type = 'button';
            hide.className = 'mg-msg-hide';
            hide.title = 'Borrar mensaje (solo para ti)';
            hide.innerHTML = '<i class="fa-solid fa-trash-can"></i>';
            hide.addEventListener('click', function () { hideMessage(m.id, bubble); });
            time.prepend(hide);
            bubble.append(text, time);
            box.appendChild(bubble);
        });
        empty.classList.add('d-none');
        if (nearBottom || messages.some(function (m) { return m.mine; })) {
            box.scrollTop = box.scrollHeight;
        }
    }

    async function poll() {
        if (polling) {
            return;
        }
        polling = true;
        try {
            const data = await MgSocial.api(apiPath + '?after=' + lastId);
            append(data.messages);
            setOnline(data.friendOnline);
        } catch (e) {
            showError(e.message);
        } finally {
            polling = false;
        }
    }

    function icon(name) {
        const i = document.createElement('i');
        i.className = 'fa-solid ' + name;
        return i;
    }

    /**
     * Botón de una invitación: un formulario POST (con el token CSRF) a /play que entra en Fallen Empire en una pestaña
     * nueva y une al jugador a la partida. Lo comprueba todo el juego al unirlo.
     */
    function joinButton(gameId) {
        const form = document.createElement('form');
        form.method = 'post';
        form.action = playUrl;
        form.target = '_blank';
        form.className = 'mt-2';
        const game = document.createElement('input');
        game.type = 'hidden';
        game.name = 'game';
        game.value = String(gameId);
        form.appendChild(game);
        const csrf = MgSocial.csrf();
        if (csrf) {
            const token = document.createElement('input');
            token.type = 'hidden';
            token.name = csrf.param;
            token.value = csrf.token;
            form.appendChild(token);
        }
        const button = document.createElement('button');
        button.type = 'submit';
        button.className = 'btn btn-sm btn-mg';
        button.append(icon('fa-right-to-bracket'), ' Unirme a la partida');
        form.appendChild(button);
        return form;
    }

    // Invitar a una partida
    const inviteToggle = document.getElementById('invite-toggle');
    const invitePanel = document.getElementById('invite-panel');
    const inviteEmpty = document.getElementById('invite-empty');
    const inviteChoose = document.getElementById('invite-choose');
    const inviteGame = document.getElementById('invite-game');
    const inviteSend = document.getElementById('invite-send');

    async function toggleInvite() {
        if (!invitePanel.classList.contains('d-none')) {
            invitePanel.classList.add('d-none');
            return;
        }
        showError('');
        try {
            const games = await MgSocial.api(apiPath + '/games');
            inviteGame.replaceChildren();
            games.forEach(function (g) {
                const option = document.createElement('option');
                option.value = String(g.id);
                option.textContent = g.name; // textContent: el nombre de la partida nunca se interpreta como HTML
                inviteGame.appendChild(option);
            });
            inviteEmpty.classList.toggle('d-none', games.length > 0);
            inviteChoose.classList.toggle('d-none', games.length === 0);
            invitePanel.classList.remove('d-none');
        } catch (e) {
            showError(e.message);
        }
    }

    async function sendInvite() {
        if (!inviteGame.value || sending) {
            return;
        }
        sending = true;
        showError('');
        try {
            const message = await MgSocial.api(apiPath + '/invite', {
                method: 'POST',
                headers: { 'Content-Type': 'application/x-www-form-urlencoded' },
                body: new URLSearchParams({ game: inviteGame.value })
            });
            invitePanel.classList.add('d-none');
            append([message]);
        } catch (e) {
            showError(e.message);
        } finally {
            sending = false;
        }
    }

    inviteToggle.addEventListener('click', toggleInvite);
    inviteSend.addEventListener('click', sendInvite);

    async function hideMessage(id, bubble) {
        if (!confirm('¿Borrar este mensaje? Solo desaparece para ti: tu amigo lo seguirá viendo.')) {
            return;
        }
        showError('');
        try {
            await MgSocial.api(apiPath + '/messages/' + id + '/hide', { method: 'POST' });
            bubble.remove();
            if (!box.querySelector('.mg-msg')) {
                empty.textContent = 'No hay mensajes.';
                empty.classList.remove('d-none');
            }
        } catch (e) {
            showError(e.message);
        }
    }

    async function send() {
        const content = input.value.trim();
        if (!content || sending) {
            return;
        }
        sending = true;
        showError('');
        try {
            const message = await MgSocial.api(apiPath, {
                method: 'POST',
                headers: { 'Content-Type': 'application/x-www-form-urlencoded' },
                body: new URLSearchParams({ content: content })
            });
            input.value = '';
            updateCount();
            append([message]);
        } catch (e) {
            showError(e.message);
        } finally {
            sending = false;
            input.focus();
        }
    }

    function updateCount() {
        const length = Array.from(input.value).length; // cuenta emojis como 1, igual que el servidor
        count.textContent = length;
        count.classList.toggle('text-danger', length > maxLength);
    }

    form.addEventListener('submit', function (e) {
        e.preventDefault();
        send();
    });
    input.addEventListener('keydown', function (e) {
        if (e.key === 'Enter' && !e.shiftKey) {
            e.preventDefault();
            send();
        }
    });
    input.addEventListener('input', updateCount);

    poll().then(function () { box.scrollTop = box.scrollHeight; });
    setInterval(poll, POLL_MS);
    input.focus();
})();
