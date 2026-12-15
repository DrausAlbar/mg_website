/* Chat con un amigo: carga el historial, busca mensajes nuevos cada 3 s y envía sin recargar. */
(function () {
    const script = document.currentScript;
    const friend = script.dataset.friend;
    const maxLength = parseInt(script.dataset.max || '500', 10);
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
            const time = document.createElement('div');
            time.className = 'mg-msg-time';
            time.textContent = formatTime(m.sentAtEpochMs);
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
