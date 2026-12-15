/* Utilidades compartidas por social.js y chat.js. */
window.MgSocial = (function () {
    function meta(name) {
        const el = document.querySelector('meta[name="' + name + '"]');
        return el ? el.getAttribute('content') : null;
    }

    // Ruta base de la app (incluye el context path si la web está desplegada bajo uno)
    const base = (meta('mg-base') || '/').replace(/\/?$/, '/');

    /**
     * Llama a la API social. Devuelve el JSON, o lanza un Error con el mensaje del servidor.
     * Si la sesión ha caducado, el servidor redirige al login: entonces se recarga la página.
     */
    async function api(path, options) {
        const opts = Object.assign({ headers: {} }, options || {});
        opts.headers['Accept'] = 'application/json';
        if (opts.method && opts.method !== 'GET') {
            const header = meta('mg-csrf-header');
            const token = meta('mg-csrf-token');
            if (header && token) {
                opts.headers[header] = token;
            }
        }
        const response = await fetch(base + path.replace(/^\//, ''), opts);
        if (response.status === 204) {
            return null; // acción sin respuesta (borrar un mensaje)
        }
        const type = response.headers.get('Content-Type') || '';
        if (response.redirected || !type.includes('application/json')) {
            if (response.ok || response.redirected) {
                window.location.reload();
            }
            throw new Error('No se pudo conectar con el servidor.');
        }
        const data = await response.json();
        if (!response.ok) {
            throw new Error(data.error || 'Ha ocurrido un error.');
        }
        return data;
    }

    /** Nombre del parámetro y valor del token CSRF, para los formularios que crean los scripts (null sin sesión). */
    function csrf() {
        const param = meta('mg-csrf-param');
        const token = meta('mg-csrf-token');
        return param && token ? { param: param, token: token } : null;
    }

    return { base: base, api: api, csrf: csrf };
})();
