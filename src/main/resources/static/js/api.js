let authToken = null;

export function setToken(token) {
    authToken = token || null;
}

export function getToken() {
    return authToken;
}

export class ApiError extends Error {
    constructor(message, status, code, payload) {
        super(message);
        this.name = 'ApiError';
        this.status = status;
        this.code = code;
        this.payload = payload;
    }
}

export async function api(method, path, body) {
    const headers = {};
    if (authToken) {
        headers.Authorization = `Bearer ${authToken}`;
    }
    if (body !== undefined) {
        headers['Content-Type'] = 'application/json';
    }

    const response = await fetch(path, {
        method,
        headers,
        body: body !== undefined ? JSON.stringify(body) : undefined
    });

    const text = await response.text();
    let data = null;
    if (text) {
        try {
            data = JSON.parse(text);
        } catch {
            data = text;
        }
    }

    if (!response.ok) {
        const message = data && data.error ? data.error : `Error HTTP ${response.status}`;
        const code = data && data.codigo ? data.codigo : 'ERROR';
        throw new ApiError(message, response.status, code, data);
    }

    return data;
}
