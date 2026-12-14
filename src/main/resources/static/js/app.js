import { api, ApiError, setToken } from './api.js';

const SESSION_KEY = 'coworkhub.session';

const VIEW_META = {
    dashboard: ['Inicio', 'Resumen general de la operación'],
    bookings: ['Reservas', 'Crea, consulta y gestiona las reservas'],
    availability: ['Disponibilidad', 'Encuentra salas libres por sede, fecha y horario'],
    members: ['Miembros', 'Registro, planes y estado de los miembros'],
    catalogs: ['Catálogos', 'Consulta sedes, salas, equipamiento, servicios y planes'],
    consumption: ['Mi consumo', 'Horas incluidas, usadas, restantes y excedentes']
};

const NAV_ITEMS = [
    { id: 'dashboard', label: 'Inicio', icon: '◈' },
    { id: 'bookings', label: 'Reservas', icon: '▤' },
    { id: 'availability', label: 'Disponibilidad', icon: '◇' },
    { id: 'members', label: 'Miembros', icon: '◎', roles: ['ADMIN', 'RECEPTIONIST'] },
    { id: 'catalogs', label: 'Catálogos', icon: '▦' },
    { id: 'consumption', label: 'Mi consumo', icon: '◔', roles: ['MEMBER'] }
];

const ROOM_TYPES = {
    MEETING_ROOM: 'Sala de reuniones',
    PRIVATE_OFFICE: 'Oficina privada',
    DESK: 'Escritorio'
};

const STATUS_LABEL = {
    PENDING: 'Pendiente',
    CONFIRMED: 'Confirmada',
    COMPLETED: 'Completada',
    CANCELLED: 'Cancelada'
};

const state = {
    session: null,
    view: 'dashboard',
    catalogTab: 'sedes',
    catalogs: null,
    catalogEditingId: null,
    memberFilters: { nombre: '', estado: '' },
    bookingFilters: { miembroId: '', salaId: '', fecha: '', estado: '' }
};

const refs = {};

document.addEventListener('DOMContentLoaded', init);

async function init() {
    refs.loginView = document.getElementById('loginView');
    refs.appView = document.getElementById('appView');
    refs.loginForm = document.getElementById('loginForm');
    refs.loginError = document.getElementById('loginError');
    refs.loginButton = document.getElementById('loginButton');
    refs.loginUsername = document.getElementById('loginUsername');
    refs.loginPassword = document.getElementById('loginPassword');
    refs.mainNav = document.getElementById('mainNav');
    refs.content = document.getElementById('content');
    refs.pageTitle = document.getElementById('pageTitle');
    refs.pageSubtitle = document.getElementById('pageSubtitle');
    refs.roleChip = document.getElementById('roleChip');
    refs.clockChip = document.getElementById('clockChip');
    refs.sidebarName = document.getElementById('sidebarName');
    refs.sidebarRole = document.getElementById('sidebarRole');
    refs.sidebarAvatar = document.getElementById('sidebarAvatar');
    refs.modalRoot = document.getElementById('modalRoot');
    refs.modalTitle = document.getElementById('modalTitle');
    refs.modalBody = document.getElementById('modalBody');
    refs.modalFooter = document.getElementById('modalFooter');
    refs.modalClose = document.querySelectorAll('[data-close-modal]');
    refs.toastRoot = document.getElementById('toastRoot');

    refs.loginForm.addEventListener('submit', onLogin);
    document.getElementById('logoutButton').addEventListener('click', () => logout());
    document.querySelectorAll('[data-demo-user]').forEach(button => {
        button.addEventListener('click', () => {
            refs.loginUsername.value = button.dataset.demoUser;
            refs.loginPassword.value = button.dataset.demoPass;
            loginWith(button.dataset.demoUser, button.dataset.demoPass);
        });
    });
    refs.modalClose.forEach(element => element.addEventListener('click', closeModal));
    document.addEventListener('keydown', event => {
        if (event.key === 'Escape') {
            closeModal();
        }
    });

    updateClock();
    setInterval(updateClock, 30000);
    await restoreSession();
}

function updateClock() {
    refs.clockChip.textContent = new Intl.DateTimeFormat('es', {
        weekday: 'short', day: '2-digit', month: 'short', hour: '2-digit', minute: '2-digit'
    }).format(new Date());
}

/* ------------------------------------------------------------------ */
/* Session                                                             */
/* ------------------------------------------------------------------ */

function readSession() {
    try {
        return JSON.parse(localStorage.getItem(SESSION_KEY) || 'null');
    } catch {
        return null;
    }
}

function saveSession() {
    localStorage.setItem(SESSION_KEY, JSON.stringify(state.session));
}

function clearSession() {
    state.session = null;
    setToken(null);
    localStorage.removeItem(SESSION_KEY);
}

async function restoreSession() {
    const stored = readSession();
    if (!stored || !stored.token) {
        showLogin();
        return;
    }
    state.session = stored;
    setToken(stored.token);
    try {
        const profile = await api('GET', '/auth/perfil');
        state.session = { ...stored, ...profile };
        saveSession();
        showApp();
    } catch {
        clearSession();
        showLogin();
    }
}

async function onLogin(event) {
    event.preventDefault();
    await loginWith(refs.loginUsername.value.trim(), refs.loginPassword.value);
}

async function loginWith(username, password) {
    refs.loginError.classList.add('hidden');
    refs.loginButton.disabled = true;
    refs.loginButton.querySelector('span').textContent = 'Conectando…';
    try {
        const response = await api('POST', '/auth/login', { username, password });
        state.session = {
            token: response.token,
            username: response.username,
            role: response.role,
            miembroId: response.miembroId,
            expiresInSeconds: response.expiresInSeconds
        };
        setToken(response.token);
        saveSession();
        refs.loginPassword.value = '';
        showApp();
        toast(`Bienvenido, ${response.username}`, 'success');
    } catch (error) {
        refs.loginError.textContent = error.message || 'No se pudo iniciar sesión';
        refs.loginError.classList.remove('hidden');
    } finally {
        refs.loginButton.disabled = false;
        refs.loginButton.querySelector('span').textContent = 'Entrar';
    }
}

function logout() {
    clearSession();
    closeModal();
    refs.mainNav.innerHTML = '';
    refs.content.innerHTML = '';
    showLogin();
}

function showLogin() {
    refs.appView.classList.add('hidden');
    refs.loginView.classList.remove('hidden');
    refs.loginUsername.focus();
}

function showApp() {
    refs.loginView.classList.add('hidden');
    refs.appView.classList.remove('hidden');
    renderUser();
    renderNav();
    navigate('dashboard');
}

function renderUser() {
    const { username, role } = state.session;
    const initials = (username || '?').slice(0, 2).toUpperCase();
    refs.sidebarAvatar.textContent = initials;
    refs.sidebarName.textContent = username;
    refs.sidebarRole.textContent = roleLabel(role);
    refs.roleChip.textContent = roleLabel(role);
}

function renderNav() {
    const role = state.session.role;
    const items = NAV_ITEMS.filter(item => !item.roles || item.roles.includes(role));
    refs.mainNav.innerHTML = items.map(item => `
        <button class="nav-item ${state.view === item.id ? 'active' : ''}" data-view="${item.id}" type="button">
            <span class="nav-icon">${item.icon}</span>
            <span>${item.label}</span>
        </button>
    `).join('');
    refs.mainNav.querySelectorAll('[data-view]').forEach(button => {
        button.addEventListener('click', () => navigate(button.dataset.view));
    });
}

async function navigate(view) {
    state.view = view;
    renderNav();
    const [title, subtitle] = VIEW_META[view] || ['CoWorkHub', ''];
    refs.pageTitle.textContent = title;
    refs.pageSubtitle.textContent = subtitle;
    refs.content.innerHTML = '<div class="loading"><span class="spinner"></span><span>Cargando…</span></div>';
    try {
        if (view === 'dashboard') await renderDashboard();
        if (view === 'bookings') await renderBookings();
        if (view === 'availability') await renderAvailability();
        if (view === 'members') await renderMembers();
        if (view === 'catalogs') await renderCatalogs();
        if (view === 'consumption') await renderConsumption();
    } catch (error) {
        refs.content.innerHTML = errorPanel(error);
        handleError(error);
    }
}

/* ------------------------------------------------------------------ */
/* Dashboard                                                           */
/* ------------------------------------------------------------------ */

async function renderDashboard() {
    const role = state.session.role;
    const staff = isStaff();
    const requests = [
        api('GET', '/api/sedes'),
        api('GET', '/api/salas'),
        api('GET', '/api/reservas')
    ];
    if (staff) {
        requests.push(api('GET', '/api/miembros'));
    }
    const [sedes, salas, reservas, miembros] = await Promise.all(requests);
    const activeRooms = salas.filter(room => room.active).length;
    const upcoming = reservas
        .filter(reservation => ['PENDING', 'CONFIRMED'].includes(reservation.status)
            && new Date(reservation.startTime) >= new Date())
        .sort((a, b) => a.startTime.localeCompare(b.startTime))
        .slice(0, 5);

    let stats = '';
    let extraCard = '';

    if (staff) {
        stats = `
            ${statCard('Sedes', sedes.length, 'Espacios disponibles', 'teal')}
            ${statCard('Salas activas', activeRooms, `${salas.length} salas registradas`, 'blue')}
            ${statCard('Miembros', miembros.length, `${miembros.filter(m => m.status === 'ACTIVE').length} activos`, 'amber')}
            ${statCard('Reservas', reservas.length, 'Histórico total', 'rose')}
        `;
    } else {
        const consumption = await api('GET', `/api/miembros/${state.session.miembroId}/consumo`);
        stats = `
            ${statCard('Reservas próximas', upcoming.length, 'Pendientes o confirmadas', 'teal')}
            ${statCard('Horas usadas', number(consumption.usedHours), `${number(consumption.includedHours)} incluidas`, 'blue')}
            ${statCard('Horas restantes', number(consumption.remainingHours), 'Del plan actual', 'amber')}
            ${statCard('Horas excedentes', number(consumption.overageHours), `Plan ${consumption.planName}`, 'rose')}
        `;
        extraCard = `
            <section class="card">
                <div class="card-head">
                    <div><h2>Mi plan este mes</h2><p>${escapeHtml(consumption.month)}</p></div>
                    <button class="btn btn-secondary btn-sm" data-goto="consumption" type="button">Ver detalle</button>
                </div>
                <div class="card-body">
                    <div class="total-line"><span>Plan</span><strong>${escapeHtml(consumption.planName)}</strong></div>
                    <div class="total-line"><span>Horas incluidas</span><strong>${number(consumption.includedHours)} h</strong></div>
                    <div class="total-line"><span>Horas usadas</span><strong>${number(consumption.usedHours)} h</strong></div>
                    <div class="total-line"><span>Horas restantes</span><strong>${number(consumption.remainingHours)} h</strong></div>
                    <div class="total-line grand"><span>Excedentes</span><span>${number(consumption.overageHours)} h</span></div>
                </div>
            </section>
        `;
    }

    refs.content.innerHTML = `
        <div class="grid grid-4">${stats}</div>
        <div class="grid ${extraCard ? 'grid-2' : ''}">
            <section class="card">
                <div class="card-head">
                    <div><h2>Próximas reservas</h2><p>Las siguientes reservas activas</p></div>
                    <button class="btn btn-primary btn-sm" data-action="new-booking" type="button">+ Nueva reserva</button>
                </div>
                <div class="table-wrap">
                    ${upcoming.length ? `
                    <table>
                        <thead><tr><th>Sala</th><th>Miembro</th><th>Inicio</th><th>Estado</th><th></th></tr></thead>
                        <tbody>
                            ${upcoming.map(reservation => `
                                <tr>
                                    <td><strong>${escapeHtml(reservation.roomName)}</strong><br><span class="muted">${escapeHtml(reservation.locationName)}</span></td>
                                    <td>${escapeHtml(reservation.memberName)}</td>
                                    <td class="mono">${formatDateTime(reservation.startTime)}</td>
                                    <td>${statusBadge(reservation.status)}</td>
                                    <td><button class="btn btn-secondary btn-sm" data-booking-id="${reservation.id}" type="button">Ver</button></td>
                                </tr>
                            `).join('')}
                        </tbody>
                    </table>` : '<div class="empty">No hay reservas próximas.</div>'}
                </div>
            </section>
            ${extraCard || `
            <section class="card">
                <div class="card-head"><div><h2>Accesos rápidos</h2><p>Operaciones frecuentes</p></div></div>
                <div class="card-body" style="display:grid;gap:10px">
                    <button class="btn btn-primary" data-goto="bookings" type="button">Gestionar reservas</button>
                    <button class="btn btn-secondary" data-goto="availability" type="button">Buscar disponibilidad</button>
                    ${isAdmin() ? '<button class="btn btn-secondary" data-goto="catalogs" type="button">Administrar catálogos</button>' : '<button class="btn btn-secondary" data-goto="catalogs" type="button">Consultar catálogos</button>'}
                    ${isStaff() ? '<button class="btn btn-secondary" data-goto="members" type="button">Ver miembros</button>' : ''}
                </div>
            </section>`}
        </div>
    `;

    refs.content.querySelectorAll('[data-goto]').forEach(button => {
        button.addEventListener('click', () => navigate(button.dataset.goto));
    });
    refs.content.querySelectorAll('[data-action="new-booking"]').forEach(button => {
        button.addEventListener('click', () => openBookingModal());
    });
    refs.content.querySelectorAll('[data-booking-id]').forEach(button => {
        button.addEventListener('click', () => openBookingDetail(Number(button.dataset.bookingId)));
    });
}

/* ------------------------------------------------------------------ */
/* Availability                                                        */
/* ------------------------------------------------------------------ */

async function renderAvailability() {
    const [sedes, equipment] = await Promise.all([
        api('GET', '/api/sedes'),
        api('GET', '/api/equipamientos')
    ]);
    const defaultDate = isoDate(addDays(new Date(), 1));

    refs.content.innerHTML = `
        <section class="card">
            <div class="card-head">
                <div><h2>Buscar salas libres</h2><p>Filtra por sede, fecha, horario, capacidad y equipamiento</p></div>
            </div>
            <div class="card-body">
                <form id="availabilityForm" class="filter-form">
                    <label class="field">
                        <span>Sede</span>
                        <select name="sedeId" required>
                            ${sedes.map(sede => `<option value="${sede.id}">${escapeHtml(sede.name)} · ${escapeHtml(sede.city)}</option>`).join('')}
                        </select>
                    </label>
                    <label class="field narrow"><span>Fecha</span><input type="date" name="fecha" value="${defaultDate}" required></label>
                    <label class="field narrow"><span>Inicio</span><input type="time" name="horaInicio" value="10:00" step="1800" required></label>
                    <label class="field narrow"><span>Fin</span><input type="time" name="horaFin" value="12:00" step="1800" required></label>
                    <label class="field narrow"><span>Capacidad mín.</span><input type="number" name="capacidadMinima" min="1" placeholder="0"></label>
                    <div class="actions"><button class="btn btn-primary" type="submit">Buscar salas</button></div>
                </form>
                ${equipment.length ? `
                <div class="checks-grid" style="margin-top:14px">
                    ${equipment.map(item => `
                        <label class="check-card"><input type="checkbox" name="equipamiento" value="${item.id}"><span>${escapeHtml(item.name)}</span></label>
                    `).join('')}
                </div>` : ''}
            </div>
        </section>
        <section id="availabilityResults" class="grid"><div class="empty">Elige un rango horario y pulsa “Buscar salas”.</div></section>
    `;

    const form = document.getElementById('availabilityForm');
    form.addEventListener('submit', async event => {
        event.preventDefault();
        const data = new FormData(form);
        const params = new URLSearchParams();
        params.set('sedeId', data.get('sedeId'));
        params.set('fecha', data.get('fecha'));
        params.set('horaInicio', data.get('horaInicio'));
        params.set('horaFin', data.get('horaFin'));
        if (data.get('capacidadMinima')) {
            params.set('capacidadMinima', data.get('capacidadMinima'));
        }
        form.querySelectorAll('input[name="equipamiento"]:checked').forEach(input => {
            params.append('equipamientoIds', input.value);
        });

        const results = document.getElementById('availabilityResults');
        results.innerHTML = '<div class="loading"><span class="spinner"></span><span>Buscando…</span></div>';
        try {
            const rooms = await api('GET', `/api/disponibilidad?${params.toString()}`);
            const context = {
                date: data.get('fecha'),
                start: data.get('horaInicio'),
                end: data.get('horaFin')
            };
            if (!rooms.length) {
                results.innerHTML = '<div class="empty">No hay salas libres con esos criterios.</div>';
                return;
            }
            results.innerHTML = `
                <div class="card">
                    <div class="card-head">
                        <div><h2>${rooms.length} sala${rooms.length === 1 ? '' : 's'} disponible${rooms.length === 1 ? '' : 's'}</h2>
                        <p>${escapeHtml(context.date)} · ${context.start} a ${context.end}</p></div>
                    </div>
                    <div class="card-body">
                        <div class="room-grid">
                            ${rooms.map(room => roomCard(room, context)).join('')}
                        </div>
                    </div>
                </div>
            `;
            results.querySelectorAll('[data-book-room]').forEach(button => {
                button.addEventListener('click', () => openBookingModal({
                    roomId: Number(button.dataset.bookRoom),
                    date: context.date,
                    start: context.start,
                    end: context.end
                }));
            });
        } catch (error) {
            results.innerHTML = errorPanel(error);
            handleError(error);
        }
    });
}

function roomCard(room, context) {
    return `
        <article class="room-card">
            <div>
                <h3>${escapeHtml(room.name)}</h3>
                <p class="muted" style="margin:4px 0 0;font-size:12px">${escapeHtml(room.locationName)}</p>
            </div>
            <div class="room-meta">
                <span>${ROOM_TYPES[room.type] || room.type}</span>
                <span>Cap. ${room.capacity}</span>
                <span>${formatMoney(room.hourlyRate)}/h</span>
            </div>
            <div class="room-equipment">
                ${(room.equipment || []).map(item => `<span>${escapeHtml(item.name)}</span>`).join('') || '<span>Sin equipamiento</span>'}
            </div>
            <div class="room-price">
                <div><strong>${formatMoney(room.hourlyRate)}</strong><small> por hora</small></div>
                <button class="btn btn-primary btn-sm" data-book-room="${room.id}" type="button">Reservar</button>
            </div>
        </article>
    `;
}

/* ------------------------------------------------------------------ */
/* Bookings                                                            */
/* ------------------------------------------------------------------ */

async function renderBookings() {
    const staff = isStaff();
    const requests = [api('GET', '/api/salas'), api('GET', '/api/servicios-adicionales')];
    if (staff) {
        requests.push(api('GET', '/api/miembros'));
    }
    const [rooms, services, members] = await Promise.all(requests);
    const filters = state.bookingFilters;
    const params = new URLSearchParams();
    if (filters.miembroId) params.set('miembroId', filters.miembroId);
    if (filters.salaId) params.set('salaId', filters.salaId);
    if (filters.fecha) params.set('fecha', filters.fecha);
    if (filters.estado) params.set('estado', filters.estado);
    const bookings = await api('GET', `/api/reservas${params.toString() ? `?${params}` : ''}`);

    refs.content.innerHTML = `
        <section class="card">
            <div class="card-head">
                <div><h2>Filtros</h2><p>${staff ? 'Consulta las reservas de cualquier miembro' : 'Solo se muestran tus reservas'}</p></div>
                <button class="btn btn-primary btn-sm" id="newBookingButton" type="button">+ Nueva reserva</button>
            </div>
            <div class="card-body">
                <form id="bookingFilters" class="filter-form">
                    ${staff ? `
                    <label class="field">
                        <span>Miembro</span>
                        <select name="miembroId">
                            <option value="">Todos</option>
                            ${members.map(member => `<option value="${member.id}" ${String(filters.miembroId) === String(member.id) ? 'selected' : ''}>${escapeHtml(member.fullName)}</option>`).join('')}
                        </select>
                    </label>` : ''}
                    <label class="field">
                        <span>Sala</span>
                        <select name="salaId">
                            <option value="">Todas</option>
                            ${rooms.map(room => `<option value="${room.id}" ${String(filters.salaId) === String(room.id) ? 'selected' : ''}>${escapeHtml(room.name)} · ${escapeHtml(room.locationName)}</option>`).join('')}
                        </select>
                    </label>
                    <label class="field narrow"><span>Fecha</span><input type="date" name="fecha" value="${filters.fecha}"></label>
                    <label class="field narrow"><span>Estado</span>
                        <select name="estado">
                            <option value="">Todos</option>
                            ${Object.entries(STATUS_LABEL).map(([value, label]) => `<option value="${value}" ${filters.estado === value ? 'selected' : ''}>${label}</option>`).join('')}
                        </select>
                    </label>
                    <div class="actions">
                        <button class="btn btn-secondary" type="submit">Filtrar</button>
                        <button class="btn btn-ghost" id="clearBookingFilters" type="button" style="color:#234156;background:#eef4f8;border-color:#dce6ee">Limpiar</button>
                    </div>
                </form>
            </div>
        </section>

        <section class="card">
            <div class="card-head"><div><h2>Reservas</h2><p>${bookings.length} resultado${bookings.length === 1 ? '' : 's'}</p></div></div>
            <div class="table-wrap">
                ${bookings.length ? `
                <table>
                    <thead><tr><th>#</th><th>Sala</th><th>Miembro</th><th>Horario</th><th>Asistentes</th><th>Total</th><th>Estado</th><th></th></tr></thead>
                    <tbody>
                        ${bookings.map(booking => `
                            <tr>
                                <td class="mono">${booking.id}</td>
                                <td><strong>${escapeHtml(booking.roomName)}</strong><br><span class="muted">${escapeHtml(booking.locationName)}</span></td>
                                <td>${escapeHtml(booking.memberName)}</td>
                                <td class="mono">${formatDateTime(booking.startTime)}<br><span class="muted">${formatDateTime(booking.endTime)}</span></td>
                                <td>${booking.attendees}</td>
                                <td class="mono">${formatMoney(booking.totalCost)}</td>
                                <td>${statusBadge(booking.status)}</td>
                                <td><button class="btn btn-secondary btn-sm" data-booking-id="${booking.id}" type="button">Ver</button></td>
                            </tr>
                        `).join('')}
                    </tbody>
                </table>` : '<div class="empty">No hay reservas con esos filtros.</div>'}
            </div>
        </section>
    `;

    document.getElementById('newBookingButton').addEventListener('click', () => openBookingModal());
    document.getElementById('bookingFilters').addEventListener('submit', event => {
        event.preventDefault();
        const data = new FormData(event.target);
        state.bookingFilters = {
            miembroId: data.get('miembroId') || '',
            salaId: data.get('salaId') || '',
            fecha: data.get('fecha') || '',
            estado: data.get('estado') || ''
        };
        navigate('bookings');
    });
    document.getElementById('clearBookingFilters').addEventListener('click', () => {
        state.bookingFilters = { miembroId: '', salaId: '', fecha: '', estado: '' };
        navigate('bookings');
    });
    refs.content.querySelectorAll('[data-booking-id]').forEach(button => {
        button.addEventListener('click', () => openBookingDetail(Number(button.dataset.bookingId)));
    });
}

async function openBookingModal(prefill = {}) {
    const staff = isStaff();
    const requests = [
        api('GET', '/api/salas'),
        api('GET', '/api/servicios-adicionales')
    ];
    if (staff) requests.push(api('GET', '/api/miembros?estado=ACTIVE'));
    const [rooms, services, members] = await Promise.all(requests);
    const date = prefill.date || isoDate(addDays(new Date(), 1));
    const start = prefill.start || '10:00';
    const end = prefill.end || '11:00';

    const formHtml = `
        <form id="bookingForm">
            <div class="form-grid">
                <label class="field full">
                    <span>Sala</span>
                    <select name="roomId" required>
                        <option value="">Selecciona una sala</option>
                        ${rooms.map(room => `<option value="${room.id}" ${Number(prefill.roomId) === room.id ? 'selected' : ''}>${escapeHtml(room.name)} · ${escapeHtml(room.locationName)} · cap. ${room.capacity} · ${formatMoney(room.hourlyRate)}/h</option>`).join('')}
                    </select>
                </label>
                ${staff ? `
                <label class="field full">
                    <span>Miembro</span>
                    <select name="memberId" required>
                        <option value="">Selecciona un miembro activo</option>
                        ${members.map(member => `<option value="${member.id}">${escapeHtml(member.fullName)} · ${escapeHtml(member.documentNumber)}</option>`).join('')}
                    </select>
                </label>` : ''}
                <label class="field"><span>Fecha</span><input type="date" name="date" value="${date}" required></label>
                <label class="field"><span>Asistentes</span><input type="number" name="attendees" min="1" value="2" required></label>
                <label class="field"><span>Hora de inicio</span><input type="time" name="start" value="${start}" step="1800" required></label>
                <label class="field"><span>Hora de fin</span><input type="time" name="end" value="${end}" step="1800" required></label>
                <div class="field full">
                    <span>Servicios adicionales</span>
                    <div class="checks-grid">
                        ${services.map(service => `
                            <label class="check-card" style="justify-content:space-between">
                                <input type="checkbox" name="service" value="${service.id}">
                                <span style="flex:1">${escapeHtml(service.name)} · ${formatMoney(service.unitPrice)}</span>
                                <input type="number" name="qty-${service.id}" min="1" value="1" style="width:58px;padding:4px 5px;border:1px solid #d7e0eb;border-radius:6px">
                            </label>
                        `).join('') || '<span class="muted">No hay servicios adicionales registrados.</span>'}
                    </div>
                    <small class="muted">Las horas excedentes y los servicios se calculan automáticamente al crear la reserva.</small>
                </div>
            </div>
        </form>
    `;

    openModal({
        title: 'Nueva reserva',
        body: formHtml,
        footer: `
            <button class="btn btn-secondary" type="button" data-close-modal>Cancelar</button>
            <button class="btn btn-primary" id="saveBookingButton" type="button">Crear reserva</button>
        `
    });

    document.querySelectorAll('[data-close-modal]').forEach(element => element.addEventListener('click', closeModal));
    document.getElementById('saveBookingButton').addEventListener('click', async event => {
        const form = document.getElementById('bookingForm');
        if (!form.reportValidity()) return;
        const data = new FormData(form);
        const selectedServices = [];
        form.querySelectorAll('input[name="service"]:checked').forEach(checkbox => {
            selectedServices.push({
                serviceId: Number(checkbox.value),
                quantity: Number(form.querySelector(`input[name="qty-${checkbox.value}"]`).value || 1)
            });
        });
        const body = {
            roomId: Number(data.get('roomId')),
            startTime: `${data.get('date')}T${data.get('start')}:00`,
            endTime: `${data.get('date')}T${data.get('end')}:00`,
            attendees: Number(data.get('attendees')),
            services: selectedServices
        };
        if (staff) {
            body.memberId = Number(data.get('memberId'));
        }
        event.target.disabled = true;
        try {
            const created = await api('POST', '/api/reservas', body);
            closeModal();
            toast(`Reserva #${created.id} creada por ${formatMoney(created.totalCost)}`, 'success');
            state.bookingFilters = { miembroId: '', salaId: '', fecha: '', estado: '' };
            navigate('bookings');
        } catch (error) {
            handleError(error);
        } finally {
            event.target.disabled = false;
        }
    });
}

async function openBookingDetail(bookingId) {
    const services = await api('GET', '/api/servicios-adicionales');
    const booking = await api('GET', `/api/reservas/${bookingId}`);
    const isOwner = state.session.role === 'MEMBER' && booking.memberId === state.session.miembroId;
    const canModify = isStaff() || isOwner;
    const canChangeServices = booking.status === 'PENDING' && canModify;
    const canCancel = ['PENDING', 'CONFIRMED'].includes(booking.status) && canModify;

    const itemsHtml = booking.items.length ? `
        <div class="table-wrap">
            <table>
                <thead><tr><th>Servicio</th><th>Cantidad</th><th>Precio</th><th>Subtotal</th>${canChangeServices ? '<th></th>' : ''}</tr></thead>
                <tbody>
                    ${booking.items.map(item => `
                        <tr>
                            <td>${escapeHtml(item.serviceName)}</td>
                            <td>${item.quantity}</td>
                            <td class="mono">${formatMoney(item.appliedUnitPrice)}</td>
                            <td class="mono">${formatMoney(item.subtotal)}</td>
                            ${canChangeServices ? `<td><button class="btn btn-danger btn-sm" data-remove-service="${item.serviceId}" type="button">Quitar</button></td>` : ''}
                        </tr>
                    `).join('')}
                </tbody>
            </table>
        </div>
    ` : '<div class="empty">Esta reserva no tiene servicios adicionales.</div>';

    const addServiceHtml = canChangeServices ? `
        <div class="card" style="margin-top:16px">
            <div class="card-head"><div><h3>Agregar servicio</h3><p>Solo mientras la reserva está pendiente</p></div></div>
            <div class="card-body">
                <div class="inline-form">
                    <label class="field"><span>Servicio</span>
                        <select id="addServiceSelect">
                            ${services.map(service => `<option value="${service.id}">${escapeHtml(service.name)} · ${formatMoney(service.unitPrice)}</option>`).join('')}
                        </select>
                    </label>
                    <label class="field narrow"><span>Cantidad</span><input id="addServiceQty" type="number" min="1" value="1"></label>
                    <div class="actions"><button class="btn btn-primary" id="addServiceButton" type="button">Agregar</button></div>
                </div>
            </div>
        </div>` : '';

    const footerButtons = [];
    if (booking.status === 'PENDING' && isStaff()) {
        footerButtons.push('<button class="btn btn-primary" id="confirmBookingButton" type="button">Confirmar</button>');
    }
    if (booking.status === 'CONFIRMED' && isStaff()) {
        footerButtons.push('<button class="btn btn-primary" id="completeBookingButton" type="button">Marcar completada</button>');
    }
    if (canCancel) {
        footerButtons.push('<button class="btn btn-danger" id="cancelBookingButton" type="button">Cancelar reserva</button>');
    }
    footerButtons.push('<button class="btn btn-secondary" type="button" data-close-modal>Cerrar</button>');

    openModal({
        title: `Reserva #${booking.id}`,
        wide: true,
        body: `
            <div class="detail-grid">
                <div class="detail-item"><span>Sala</span><strong>${escapeHtml(booking.roomName)}</strong></div>
                <div class="detail-item"><span>Sede</span><strong>${escapeHtml(booking.locationName)}</strong></div>
                <div class="detail-item"><span>Miembro</span><strong>${escapeHtml(booking.memberName)}</strong></div>
                <div class="detail-item"><span>Estado</span><strong>${statusBadge(booking.status)}</strong></div>
                <div class="detail-item"><span>Inicio</span><strong>${formatDateTime(booking.startTime)}</strong></div>
                <div class="detail-item"><span>Fin</span><strong>${formatDateTime(booking.endTime)}</strong></div>
                <div class="detail-item"><span>Asistentes</span><strong>${booking.attendees}</strong></div>
                <div class="detail-item"><span>Cargo por cancelación</span><strong>${formatMoney(booking.cancellationFee)}</strong></div>
            </div>
            <h3 style="margin:22px 0 10px;font-size:15px">Servicios</h3>
            ${itemsHtml}
            <div style="margin-top:18px">
                <div class="total-line"><span>Costo de sala</span><strong>${formatMoney(booking.roomCost)}</strong></div>
                <div class="total-line"><span>Servicios</span><strong>${formatMoney(booking.servicesCost)}</strong></div>
                <div class="total-line grand"><span>Total</span><span>${formatMoney(booking.totalCost)}</span></div>
            </div>
            ${addServiceHtml}
        `,
        footer: footerButtons.join('')
    });

    document.querySelectorAll('[data-close-modal]').forEach(element => element.addEventListener('click', closeModal));

    const refresh = async () => {
        closeModal();
        await openBookingDetail(bookingId);
    };

    const removeHandler = async serviceId => {
        try {
            await api('DELETE', `/api/reservas/${bookingId}/servicios/${serviceId}`);
            toast('Servicio quitado y costo recalculado', 'success');
            await refresh();
        } catch (error) {
            handleError(error);
        }
    };
    document.querySelectorAll('[data-remove-service]').forEach(button => {
        button.addEventListener('click', () => removeHandler(Number(button.dataset.removeService)));
    });

    const addButton = document.getElementById('addServiceButton');
    if (addButton) {
        addButton.addEventListener('click', async () => {
            try {
                const serviceId = Number(document.getElementById('addServiceSelect').value);
                const quantity = Number(document.getElementById('addServiceQty').value || 1);
                await api('POST', `/api/reservas/${bookingId}/servicios`, { serviceId, quantity });
                toast('Servicio agregado y costo recalculado', 'success');
                await refresh();
            } catch (error) {
                handleError(error);
            }
        });
    }

    const confirmButton = document.getElementById('confirmBookingButton');
    if (confirmButton) {
        confirmButton.addEventListener('click', async () => {
            try {
                await api('POST', `/api/reservas/${bookingId}/confirmar`);
                toast('Reserva confirmada', 'success');
                await refresh();
            } catch (error) {
                handleError(error);
            }
        });
    }

    const completeButton = document.getElementById('completeBookingButton');
    if (completeButton) {
        completeButton.addEventListener('click', async () => {
            try {
                await api('POST', `/api/reservas/${bookingId}/completar`);
                toast('Reserva completada', 'success');
                await refresh();
            } catch (error) {
                handleError(error);
            }
        });
    }

    const cancelButton = document.getElementById('cancelBookingButton');
    if (cancelButton) {
        cancelButton.addEventListener('click', async () => {
            if (!window.confirm('¿Confirmas la cancelación de esta reserva?')) return;
            try {
                const cancelled = await api('POST', `/api/reservas/${bookingId}/cancelar`);
                const fee = Number(cancelled.cancellationFee || 0);
                toast(fee > 0 ? `Reserva cancelada. Cargo: ${formatMoney(fee)}` : 'Reserva cancelada sin cargo', 'success');
                await refresh();
            } catch (error) {
                handleError(error);
            }
        });
    }
}

/* ------------------------------------------------------------------ */
/* Members                                                             */
/* ------------------------------------------------------------------ */

async function renderMembers() {
    const plans = await api('GET', '/api/planes');
    const params = new URLSearchParams();
    if (state.memberFilters.nombre) params.set('nombre', state.memberFilters.nombre);
    if (state.memberFilters.estado) params.set('estado', state.memberFilters.estado);
    const members = await api('GET', `/api/miembros${params.toString() ? `?${params}` : ''}`);

    refs.content.innerHTML = `
        <section class="card">
            <div class="card-head">
                <div><h2>Filtros</h2><p>Busca por nombre o estado</p></div>
                <button class="btn btn-primary btn-sm" id="newMemberButton" type="button">+ Registrar miembro</button>
            </div>
            <div class="card-body">
                <form id="memberFilters" class="filter-form">
                    <label class="field"><span>Nombre</span><input type="search" name="nombre" value="${escapeAttr(state.memberFilters.nombre)}" placeholder="Ej. Ana"></label>
                    <label class="field narrow"><span>Estado</span>
                        <select name="estado">
                            <option value="">Todos</option>
                            <option value="ACTIVE" ${state.memberFilters.estado === 'ACTIVE' ? 'selected' : ''}>Activo</option>
                            <option value="SUSPENDED" ${state.memberFilters.estado === 'SUSPENDED' ? 'selected' : ''}>Suspendido</option>
                        </select>
                    </label>
                    <div class="actions">
                        <button class="btn btn-secondary" type="submit">Filtrar</button>
                        <button class="btn btn-ghost" id="clearMemberFilters" type="button" style="color:#234156;background:#eef4f8;border-color:#dce6ee">Limpiar</button>
                    </div>
                </form>
            </div>
        </section>

        <section class="card">
            <div class="card-head"><div><h2>Miembros</h2><p>${members.length} resultado${members.length === 1 ? '' : 's'}</p></div></div>
            <div class="table-wrap">
                ${members.length ? `
                <table>
                    <thead><tr><th>Documento</th><th>Miembro</th><th>Email</th><th>Plan</th><th>Usuario</th><th>Estado</th><th>Acciones</th></tr></thead>
                    <tbody>
                        ${members.map(member => `
                            <tr>
                                <td class="mono">${escapeHtml(member.documentNumber)}</td>
                                <td><strong>${escapeHtml(member.fullName)}</strong></td>
                                <td>${escapeHtml(member.email)}</td>
                                <td>${escapeHtml(member.membershipPlanName)}</td>
                                <td>${member.username ? `<code>${escapeHtml(member.username)}</code>` : '<span class="muted">Sin cuenta</span>'}</td>
                                <td>${statusBadge(member.status)}</td>
                                <td>
                                    <div class="table-actions">
                                        <button class="btn btn-secondary btn-sm" data-edit-member="${member.id}" type="button">Editar</button>
                                        <button class="btn btn-secondary btn-sm" data-consumption-member="${member.id}" type="button">Consumo</button>
                                        ${member.status === 'ACTIVE'
                                            ? `<button class="btn btn-danger btn-sm" data-suspend-member="${member.id}" type="button">Suspender</button>`
                                            : `<button class="btn btn-primary btn-sm" data-activate-member="${member.id}" type="button">Activar</button>`}
                                        <button class="btn btn-danger btn-sm" data-delete-member="${member.id}" type="button">Eliminar</button>
                                    </div>
                                </td>
                            </tr>
                        `).join('')}
                    </tbody>
                </table>` : '<div class="empty">No hay miembros con esos filtros.</div>'}
            </div>
        </section>
    `;

    document.getElementById('newMemberButton').addEventListener('click', () => openMemberModal(null, plans));
    document.getElementById('memberFilters').addEventListener('submit', event => {
        event.preventDefault();
        const data = new FormData(event.target);
        state.memberFilters = { nombre: data.get('nombre') || '', estado: data.get('estado') || '' };
        navigate('members');
    });
    document.getElementById('clearMemberFilters').addEventListener('click', () => {
        state.memberFilters = { nombre: '', estado: '' };
        navigate('members');
    });

    refs.content.querySelectorAll('[data-edit-member]').forEach(button => {
        const member = members.find(item => item.id === Number(button.dataset.editMember));
        button.addEventListener('click', () => openMemberModal(member, plans));
    });
    refs.content.querySelectorAll('[data-consumption-member]').forEach(button => {
        const member = members.find(item => item.id === Number(button.dataset.consumptionMember));
        button.addEventListener('click', () => openConsumptionModal(member));
    });
    refs.content.querySelectorAll('[data-suspend-member]').forEach(button => {
        button.addEventListener('click', () => changeMemberStatus(Number(button.dataset.suspendMember), 'suspender'));
    });
    refs.content.querySelectorAll('[data-activate-member]').forEach(button => {
        button.addEventListener('click', () => changeMemberStatus(Number(button.dataset.activateMember), 'activar'));
    });
    refs.content.querySelectorAll('[data-delete-member]').forEach(button => {
        button.addEventListener('click', () => deleteMember(Number(button.dataset.deleteMember)));
    });
}

async function openMemberModal(member, plans) {
    const editing = Boolean(member);
    const body = `
        <form id="memberForm">
            <div class="form-grid">
                ${editing ? '' : `
                <label class="field"><span>Documento</span><input name="documentNumber" value="${escapeAttr(member?.documentNumber || '')}" required></label>
                <label class="field"><span>Usuario</span><input name="username" value="${escapeAttr(member?.username || '')}" minlength="3" required></label>`}
                <label class="field"><span>Nombre completo</span><input name="fullName" value="${escapeAttr(member?.fullName || '')}" required></label>
                <label class="field"><span>Email</span><input type="email" name="email" value="${escapeAttr(member?.email || '')}" required></label>
                <label class="field"><span>Plan de membresía</span>
                    <select name="membershipPlanId" required>
                        ${plans.map(plan => `<option value="${plan.id}" ${member?.membershipPlanId === plan.id ? 'selected' : ''}>${escapeHtml(plan.name)} · ${plan.includedHoursPerMonth} h · máx. ${plan.maxActiveBookings} reservas</option>`).join('')}
                    </select>
                </label>
                ${editing ? '' : `
                <label class="field"><span>Contraseña inicial</span><input type="password" name="password" minlength="6" required></label>`}
            </div>
            <p class="muted" style="font-size:12px;margin:4px 0 0">Los datos del documento, email y usuario son únicos. El miembro recibe una cuenta MEMBER al registrarse.</p>
        </form>
    `;
    openModal({
        title: editing ? `Editar miembro #${member.id}` : 'Registrar miembro',
        body,
        footer: `
            <button class="btn btn-secondary" type="button" data-close-modal>Cancelar</button>
            <button class="btn btn-primary" id="saveMemberButton" type="button">${editing ? 'Guardar cambios' : 'Registrar miembro'}</button>
        `
    });
    document.querySelectorAll('[data-close-modal]').forEach(element => element.addEventListener('click', closeModal));

    document.getElementById('saveMemberButton').addEventListener('click', async event => {
        const form = document.getElementById('memberForm');
        if (!form.reportValidity()) return;
        const data = new FormData(form);
        const payload = {
            fullName: data.get('fullName'),
            email: data.get('email'),
            membershipPlanId: Number(data.get('membershipPlanId'))
        };
        event.target.disabled = true;
        try {
            if (editing) {
                await api('PUT', `/api/miembros/${member.id}`, payload);
                toast('Miembro actualizado', 'success');
            } else {
                payload.documentNumber = data.get('documentNumber');
                payload.username = data.get('username');
                payload.password = data.get('password');
                const created = await api('POST', '/api/miembros', payload);
                toast(`Miembro ${created.fullName} registrado`, 'success');
            }
            closeModal();
            navigate('members');
        } catch (error) {
            handleError(error);
        } finally {
            event.target.disabled = false;
        }
    });
}

async function changeMemberStatus(memberId, action) {
    try {
        await api('PATCH', `/api/miembros/${memberId}/${action}`);
        toast(action === 'suspender' ? 'Miembro suspendido' : 'Miembro reactivado', 'success');
        navigate('members');
    } catch (error) {
        handleError(error);
    }
}

async function deleteMember(memberId) {
    if (!window.confirm('¿Eliminar este miembro? La operación falla si tiene reservas.')) return;
    try {
        await api('DELETE', `/api/miembros/${memberId}`);
        toast('Miembro eliminado', 'success');
        navigate('members');
    } catch (error) {
        handleError(error);
    }
}

async function openConsumptionModal(member) {
    const month = isoMonth(new Date());
    const show = async selectedMonth => {
        try {
            const consumption = await api('GET', `/api/miembros/${member.id}/consumo?mes=${selectedMonth}`);
            openModal({
                title: `Consumo de ${member.fullName}`,
                body: `
                    <div class="filter-form" style="margin-bottom:16px">
                        <label class="field narrow"><span>Mes</span><input id="consumptionMonth" type="month" value="${selectedMonth}"></label>
                        <div class="actions"><button class="btn btn-secondary" id="consumptionSearch" type="button">Consultar</button></div>
                    </div>
                    <div class="grid grid-2">
                        ${statCard('Incluidas', number(consumption.includedHours), 'Horas del plan', 'teal')}
                        ${statCard('Usadas', number(consumption.usedHours), 'Reservas del mes', 'blue')}
                        ${statCard('Restantes', number(consumption.remainingHours), 'Disponibles', 'amber')}
                        ${statCard('Excedentes', number(consumption.overageHours), 'Fuera del plan', 'rose')}
                    </div>
                    <p class="muted" style="font-size:12px;margin:14px 0 0">Plan: ${escapeHtml(consumption.planName)} · Mes: ${escapeHtml(consumption.month)}</p>
                `,
                footer: '<button class="btn btn-secondary" type="button" data-close-modal>Cerrar</button>'
            });
            document.querySelectorAll('[data-close-modal]').forEach(element => element.addEventListener('click', closeModal));
            document.getElementById('consumptionSearch').addEventListener('click', () => {
                const value = document.getElementById('consumptionMonth').value;
                if (value) show(value);
            });
        } catch (error) {
            handleError(error);
        }
    };
    await show(month);
}

/* ------------------------------------------------------------------ */
/* Catalogs                                                            */
/* ------------------------------------------------------------------ */

const CATALOG_DEFS = {
    sedes: {
        label: 'Sedes',
        endpoint: '/api/sedes',
        columns: [
            { label: 'ID', render: item => `<span class="mono">${item.id}</span>` },
            { label: 'Nombre', render: item => `<strong>${escapeHtml(item.name)}</strong>` },
            { label: 'Ciudad', render: item => escapeHtml(item.city) },
            { label: 'Dirección', render: item => escapeHtml(item.address) },
            { label: 'Horario', render: item => `${item.openingTime} – ${item.closingTime}` }
        ],
        fields: [
            { name: 'name', label: 'Nombre', type: 'text', required: true, full: true },
            { name: 'city', label: 'Ciudad', type: 'text', required: true },
            { name: 'address', label: 'Dirección', type: 'text', required: true },
            { name: 'openingTime', label: 'Apertura', type: 'time', required: true },
            { name: 'closingTime', label: 'Cierre', type: 'time', required: true }
        ]
    },
    salas: {
        label: 'Salas',
        endpoint: '/api/salas',
        columns: [
            { label: 'ID', render: item => `<span class="mono">${item.id}</span>` },
            { label: 'Sala', render: item => `<strong>${escapeHtml(item.name)}</strong><br><span class="muted">${escapeHtml(item.locationName)}</span>` },
            { label: 'Tipo', render: item => ROOM_TYPES[item.type] || item.type },
            { label: 'Capacidad', render: item => item.capacity },
            { label: 'Tarifa/h', render: item => `<span class="mono">${formatMoney(item.hourlyRate)}</span>` },
            { label: 'Equipamiento', render: item => (item.equipment || []).map(e => escapeHtml(e.name)).join(', ') || '<span class="muted">Sin equipamiento</span>' },
            { label: 'Estado', render: item => item.active ? '<span class="badge badge-active">Activa</span>' : '<span class="badge badge-inactive">Inactiva</span>' }
        ],
        fields: [
            { name: 'name', label: 'Nombre', type: 'text', required: true },
            { name: 'type', label: 'Tipo', type: 'select', required: true, options: () => Object.entries(ROOM_TYPES).map(([value, label]) => ({ value, label })) },
            { name: 'capacity', label: 'Capacidad', type: 'number', required: true, min: 1 },
            { name: 'hourlyRate', label: 'Tarifa por hora', type: 'number', required: true, min: 0.01, step: 0.01 },
            { name: 'locationId', label: 'Sede', type: 'select', required: true, options: () => state.catalogs.sedes.map(sede => ({ value: sede.id, label: `${sede.name} · ${sede.city}` })) },
            { name: 'active', label: 'Sala activa', type: 'checkbox' },
            { name: 'equipmentIds', label: 'Equipamiento', type: 'equipment', full: true }
        ]
    },
    equipamientos: {
        label: 'Equipamiento',
        endpoint: '/api/equipamientos',
        columns: [
            { label: 'ID', render: item => `<span class="mono">${item.id}</span>` },
            { label: 'Nombre', render: item => `<strong>${escapeHtml(item.name)}</strong>` }
        ],
        fields: [{ name: 'name', label: 'Nombre', type: 'text', required: true, full: true }]
    },
    servicios: {
        label: 'Servicios',
        endpoint: '/api/servicios-adicionales',
        columns: [
            { label: 'ID', render: item => `<span class="mono">${item.id}</span>` },
            { label: 'Servicio', render: item => `<strong>${escapeHtml(item.name)}</strong>` },
            { label: 'Precio unitario', render: item => `<span class="mono">${formatMoney(item.unitPrice)}</span>` }
        ],
        fields: [
            { name: 'name', label: 'Nombre', type: 'text', required: true },
            { name: 'unitPrice', label: 'Precio unitario', type: 'number', required: true, min: 0, step: 0.01 }
        ]
    },
    planes: {
        label: 'Planes',
        endpoint: '/api/planes',
        columns: [
            { label: 'ID', render: item => `<span class="mono">${item.id}</span>` },
            { label: 'Plan', render: item => `<strong>${escapeHtml(item.name)}</strong>` },
            { label: 'Horas incluidas', render: item => `${item.includedHoursPerMonth} h` },
            { label: 'Descuento excedente', render: item => `${item.overageDiscount}%` },
            { label: 'Máx. reservas activas', render: item => item.maxActiveBookings }
        ],
        fields: [
            { name: 'name', label: 'Nombre', type: 'text', required: true, full: true },
            { name: 'includedHoursPerMonth', label: 'Horas incluidas por mes', type: 'number', required: true, min: 0 },
            { name: 'overageDiscount', label: 'Descuento excedente (%)', type: 'number', required: true, min: 0, max: 100, step: 0.01 },
            { name: 'maxActiveBookings', label: 'Máx. reservas activas', type: 'number', required: true, min: 1 }
        ]
    }
};

async function renderCatalogs() {
    if (!state.catalogs) {
        const [sedes, salas, equipamientos, servicios, planes] = await Promise.all([
            api('GET', '/api/sedes'),
            api('GET', '/api/salas'),
            api('GET', '/api/equipamientos'),
            api('GET', '/api/servicios-adicionales'),
            api('GET', '/api/planes')
        ]);
        state.catalogs = { sedes, salas, equipamientos, servicios, planes };
    }
    const active = state.catalogTab;
    const current = state.catalogs[active];
    const definition = CATALOG_DEFS[active];

    const admin = isAdmin();

    refs.content.innerHTML = `
        <div class="tabs">
            ${Object.entries(CATALOG_DEFS).map(([key, def]) => `
                <button class="tab ${key === active ? 'active' : ''}" data-catalog-tab="${key}" type="button">${def.label}</button>
            `).join('')}
        </div>

        <section class="card">
            <div class="card-head">
                <div><h2>${definition.label}</h2><p>${current.length} registro${current.length === 1 ? '' : 's'}</p></div>
                ${admin
                    ? '<button class="btn btn-primary btn-sm" id="newCatalogButton" type="button">+ Nuevo</button>'
                    : '<span class="chip">Solo lectura</span>'}
            </div>
            <div class="table-wrap">
                ${current.length ? `
                <table>
                    <thead><tr>${definition.columns.map(column => `<th>${column.label}</th>`).join('')}${admin ? '<th>Acciones</th>' : ''}</tr></thead>
                    <tbody>
                        ${current.map(item => `
                            <tr>
                                ${definition.columns.map(column => `<td>${column.render(item)}</td>`).join('')}
                                ${admin ? `
                                <td>
                                    <div class="table-actions">
                                        <button class="btn btn-secondary btn-sm" data-edit-catalog="${item.id}" type="button">Editar</button>
                                        <button class="btn btn-danger btn-sm" data-delete-catalog="${item.id}" type="button">Eliminar</button>
                                    </div>
                                </td>` : ''}
                            </tr>
                        `).join('')}
                    </tbody>
                </table>` : '<div class="empty">No hay registros en este catálogo.</div>'}
            </div>
        </section>

        ${admin ? `
        <section class="card">
            <div class="card-head">
                <div><h2 id="catalogFormTitle">Nuevo registro</h2><p>Completa los datos y guarda los cambios</p></div>
            </div>
            <div class="card-body">
                <form id="catalogForm">
                    <div class="form-grid">
                        ${definition.fields.map(field => catalogField(field, null)).join('')}
                    </div>
                    <div class="actions" style="display:flex;gap:8px;margin-top:6px">
                        <button class="btn btn-primary" type="submit">Guardar</button>
                        <button class="btn btn-secondary" id="cancelCatalogEdit" type="button">Limpiar</button>
                    </div>
                </form>
            </div>
        </section>` : `
        <section class="card">
            <div class="card-head">
                <div><h2>Solo lectura</h2><p>El ADMIN es el único que crea, modifica o elimina catálogos.</p></div>
            </div>
            <div class="card-body">
                <p class="muted">Puedes consultar sedes, salas, equipamiento, servicios y planes, y usarlos al buscar disponibilidad o crear reservas.</p>
            </div>
        </section>`}
    `;

    refs.content.querySelectorAll('[data-catalog-tab]').forEach(button => {
        button.addEventListener('click', () => {
            state.catalogTab = button.dataset.catalogTab;
            state.catalogEditingId = null;
            renderCatalogs();
        });
    });

    const form = document.getElementById('catalogForm');
    if (form) {
        const fillForm = record => {
            state.catalogEditingId = record ? record.id : null;
            document.getElementById('catalogFormTitle').textContent = record ? `Editar ${definition.label.toLowerCase()} #${record.id}` : 'Nuevo registro';
            definition.fields.forEach(field => {
                const element = form.elements.namedItem(field.name);
                if (field.type === 'equipment') {
                    const selected = new Set((record?.equipment || []).map(item => item.id));
                    form.querySelectorAll(`input[name="${field.name}"]`).forEach(input => {
                        input.checked = selected.has(Number(input.value));
                    });
                } else if (field.type === 'checkbox') {
                    if (element) element.checked = record ? Boolean(record[field.name]) : true;
                } else if (element) {
                    let value = record ? record[field.name] : '';
                    if (field.type === 'time' && value) value = String(value).slice(0, 5);
                    element.value = value ?? '';
                }
            });
        };

        document.getElementById('newCatalogButton').addEventListener('click', () => fillForm(null));
        document.getElementById('cancelCatalogEdit').addEventListener('click', () => fillForm(null));

        refs.content.querySelectorAll('[data-edit-catalog]').forEach(button => {
            const record = current.find(item => item.id === Number(button.dataset.editCatalog));
            button.addEventListener('click', () => fillForm(record));
        });
        refs.content.querySelectorAll('[data-delete-catalog]').forEach(button => {
            button.addEventListener('click', () => deleteCatalogRecord(active, Number(button.dataset.deleteCatalog)));
        });

        form.addEventListener('submit', async event => {
            event.preventDefault();
            const payload = buildCatalogPayload(definition, form);
            try {
                if (state.catalogEditingId) {
                    await api('PUT', `${definition.endpoint}/${state.catalogEditingId}`, payload);
                    toast('Registro actualizado', 'success');
                } else {
                    await api('POST', definition.endpoint, payload);
                    toast('Registro creado', 'success');
                }
                state.catalogs = null;
                state.catalogEditingId = null;
                navigate('catalogs');
            } catch (error) {
                handleError(error);
            }
        });
    }
}

function catalogField(field, record) {
    const value = record ? record[field.name] : '';
    const full = field.full ? 'full' : '';
    if (field.type === 'select') {
        return `
            <label class="field ${full}">
                <span>${field.label}</span>
                <select name="${field.name}" ${field.required ? 'required' : ''}>
                    <option value="">Selecciona…</option>
                    ${field.options().map(option => `<option value="${option.value}" ${String(value) === String(option.value) ? 'selected' : ''}>${escapeHtml(option.label)}</option>`).join('')}
                </select>
            </label>`;
    }
    if (field.type === 'checkbox') {
        return `
            <label class="field ${full}">
                <span>${field.label}</span>
                <span class="field-check"><input type="checkbox" name="${field.name}" ${value === false ? '' : 'checked'}> Activo</span>
            </label>`;
    }
    if (field.type === 'equipment') {
        return `
            <div class="field full">
                <span>${field.label}</span>
                <div class="checks-grid">
                    ${state.catalogs.equipamientos.map(item => `
                        <label class="check-card"><input type="checkbox" name="${field.name}" value="${item.id}"><span>${escapeHtml(item.name)}</span></label>
                    `).join('') || '<span class="muted">No hay equipamiento registrado.</span>'}
                </div>
            </div>`;
    }
    const type = field.type === 'time' ? 'time' : field.type;
    const step = field.step ? `step="${field.step}"` : '';
    const min = field.min !== undefined ? `min="${field.min}"` : '';
    const max = field.max !== undefined ? `max="${field.max}"` : '';
    let displayValue = value;
    if (field.type === 'time' && value) displayValue = String(value).slice(0, 5);
    return `
        <label class="field ${full}">
            <span>${field.label}</span>
            <input type="${type}" name="${field.name}" value="${escapeAttr(displayValue ?? '')}" ${field.required ? 'required' : ''} ${step} ${min} ${max}>
        </label>`;
}

function buildCatalogPayload(definition, form) {
    const payload = {};
    definition.fields.forEach(field => {
        if (field.type === 'equipment') {
            payload[field.name] = Array.from(form.querySelectorAll(`input[name="${field.name}"]:checked`))
                .map(input => Number(input.value));
            return;
        }
        if (field.type === 'checkbox') {
            payload[field.name] = form.elements.namedItem(field.name).checked;
            return;
        }
        const raw = form.elements.namedItem(field.name).value;
        if (field.type === 'number') {
            payload[field.name] = Number(raw);
        } else if (field.type === 'time') {
            payload[field.name] = raw.length === 5 ? `${raw}:00` : raw;
        } else {
            payload[field.name] = raw;
        }
    });
    if (definition === CATALOG_DEFS.salas && payload.active === undefined) {
        payload.active = false;
    }
    return payload;
}

async function deleteCatalogRecord(tab, id) {
    if (!window.confirm(`¿Eliminar el registro #${id}? La operación falla si está en uso.`)) return;
    try {
        await api('DELETE', `${CATALOG_DEFS[tab].endpoint}/${id}`);
        toast('Registro eliminado', 'success');
        state.catalogs = null;
        navigate('catalogs');
    } catch (error) {
        handleError(error);
    }
}

/* ------------------------------------------------------------------ */
/* Consumption                                                         */
/* ------------------------------------------------------------------ */

async function renderConsumption() {
    if (!isMember() || !state.session.miembroId) {
        refs.content.innerHTML = '<div class="empty">Esta vista está disponible para miembros con cuenta.</div>';
        return;
    }
    const month = isoMonth(new Date());
    await renderConsumptionFor(state.session.miembroId, month);
}

async function renderConsumptionFor(memberId, month) {
    const consumption = await api('GET', `/api/miembros/${memberId}/consumo?mes=${month}`);
    refs.content.innerHTML = `
        <section class="card">
            <div class="card-head">
                <div><h2>Consumo mensual</h2><p>${escapeHtml(consumption.memberName)} · ${escapeHtml(consumption.planName)}</p></div>
            </div>
            <div class="card-body">
                <div class="filter-form" style="margin-bottom:18px">
                    <label class="field narrow"><span>Mes</span><input id="monthInput" type="month" value="${month}"></label>
                    <div class="actions"><button class="btn btn-secondary" id="monthButton" type="button">Consultar</button></div>
                </div>
                <div class="grid grid-4">
                    ${statCard('Incluidas', number(consumption.includedHours), 'Horas del plan', 'teal')}
                    ${statCard('Usadas', number(consumption.usedHours), 'Reservas del mes', 'blue')}
                    ${statCard('Restantes', number(consumption.remainingHours), 'Disponibles', 'amber')}
                    ${statCard('Excedentes', number(consumption.overageHours), 'Fuera del plan', 'rose')}
                </div>
                <div class="total-line" style="margin-top:18px"><span>Mes consultado</span><strong>${escapeHtml(consumption.month)}</strong></div>
                <div class="total-line"><span>Plan</span><strong>${escapeHtml(consumption.planName)}</strong></div>
            </div>
        </section>
    `;
    document.getElementById('monthButton').addEventListener('click', () => {
        const value = document.getElementById('monthInput').value;
        if (value) renderConsumptionFor(memberId, value);
    });
}

/* ------------------------------------------------------------------ */
/* Modal, toast and helpers                                            */
/* ------------------------------------------------------------------ */

function openModal({ title, body, footer = '', wide = false }) {
    refs.modalTitle.textContent = title;
    refs.modalBody.innerHTML = body;
    refs.modalFooter.innerHTML = footer;
    refs.modalRoot.querySelector('.modal').classList.toggle('wide', wide);
    refs.modalRoot.classList.remove('hidden');
    document.body.style.overflow = 'hidden';
}

function closeModal() {
    refs.modalRoot.classList.add('hidden');
    refs.modalBody.innerHTML = '';
    refs.modalFooter.innerHTML = '';
    document.body.style.overflow = '';
}

function toast(message, type = 'info', title = '') {
    const element = document.createElement('div');
    element.className = `toast ${type}`;
    element.innerHTML = `<div><strong>${escapeHtml(title || (type === 'error' ? 'Error' : type === 'success' ? 'Listo' : 'Aviso'))}</strong>${escapeHtml(message)}</div>`;
    refs.toastRoot.appendChild(element);
    setTimeout(() => {
        element.style.opacity = '0';
        element.style.transform = 'translateY(6px)';
        element.style.transition = 'opacity .2s, transform .2s';
        setTimeout(() => element.remove(), 220);
    }, 4200);
}

function handleError(error) {
    console.error(error);
    if (error instanceof ApiError && error.status === 401) {
        toast('La sesión expiró. Vuelve a iniciar sesión.', 'error');
        logout();
        return;
    }
    const code = error && error.code ? ` (${error.code})` : '';
    toast(`${error.message || 'Ocurrió un error'}${code}`, 'error');
}

function errorPanel(error) {
    return `<div class="card"><div class="empty"><strong>No se pudo cargar la información.</strong><br>${escapeHtml(error.message || 'Error desconocido')}</div></div>`;
}

function statCard(label, value, foot, accent) {
    return `
        <article class="stat-card accent-${accent}">
            <div class="stat-label">${escapeHtml(label)}</div>
            <div class="stat-value">${value}</div>
            <div class="stat-foot">${escapeHtml(foot || '')}</div>
        </article>`;
}

function statusBadge(status) {
    return `<span class="badge badge-${String(status).toLowerCase()}">${STATUS_LABEL[status] || status}</span>`;
}

function roleLabel(role) {
    return { ADMIN: 'Administrador', RECEPTIONIST: 'Recepción', MEMBER: 'Miembro' }[role] || role;
}

function isAdmin() {
    return state.session?.role === 'ADMIN';
}

function isStaff() {
    return state.session?.role === 'ADMIN' || state.session?.role === 'RECEPTIONIST';
}

function isMember() {
    return state.session?.role === 'MEMBER';
}

function number(value) {
    return Number(value || 0).toLocaleString('es', { maximumFractionDigits: 2 });
}

function formatMoney(value) {
    return new Intl.NumberFormat('es', { style: 'currency', currency: 'USD', maximumFractionDigits: 2 }).format(Number(value || 0));
}

function formatDateTime(value) {
    if (!value) return '—';
    return String(value).replace('T', ' ').slice(0, 16);
}

function isoDate(date) {
    const year = date.getFullYear();
    const month = String(date.getMonth() + 1).padStart(2, '0');
    const day = String(date.getDate()).padStart(2, '0');
    return `${year}-${month}-${day}`;
}

function isoMonth(date) {
    return `${date.getFullYear()}-${String(date.getMonth() + 1).padStart(2, '0')}`;
}

function addDays(date, days) {
    const copy = new Date(date);
    copy.setDate(copy.getDate() + days);
    return copy;
}

function escapeHtml(value) {
    return String(value ?? '')
        .replaceAll('&', '&amp;')
        .replaceAll('<', '&lt;')
        .replaceAll('>', '&gt;')
        .replaceAll('"', '&quot;')
        .replaceAll("'", '&#39;');
}

function escapeAttr(value) {
    return escapeHtml(value);
}
