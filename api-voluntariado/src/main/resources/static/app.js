const API_URL = "/api/convocatorias";
const AUTH_URL = "/api/usuarios";
let modalDetalle;

document.addEventListener("DOMContentLoaded", () => {
    modalDetalle = new bootstrap.Modal(document.getElementById("modalDetalle"));
    actualizarUIAuth();
    cargarTodas();
});

function getToken() {
    return localStorage.getItem("jwt_token");
}

function getUsuario() {
    const raw = localStorage.getItem("jwt_user");
    return raw ? JSON.parse(raw) : null;
}

function esAdmin() {
    return getUsuario()?.rol === "ADMIN";
}

function authHeaders(extra = {}) {
    const token = getToken();
    return token ? { ...extra, Authorization: `Bearer ${token}` } : extra;
}

function actualizarUIAuth() {
    const usuario = getUsuario();
    const authPanel = document.getElementById("auth-panel");
    const status = document.getElementById("auth-status");
    const btnLogout = document.getElementById("btn-logout");
    const panelAdmin = document.getElementById("panel-admin");
    const panelLista = document.getElementById("panel-lista");

    if (usuario && getToken()) {
        authPanel.classList.add("d-none");
        btnLogout.classList.remove("d-none");
        status.textContent = `${usuario.nombre} (${usuario.rol})`;
        if (usuario.rol === "ADMIN") {
            panelAdmin.classList.remove("d-none");
            panelLista.className = "col-lg-8";
        } else {
            panelAdmin.classList.add("d-none");
            panelLista.className = "col-12";
        }
    } else {
        authPanel.classList.remove("d-none");
        btnLogout.classList.add("d-none");
        status.textContent = "Sin sesión";
        panelAdmin.classList.add("d-none");
        panelLista.className = "col-12";
    }
}

async function iniciarSesion() {
    const correo = document.getElementById("auth-correo").value.trim();
    const password = document.getElementById("auth-password").value;
    if (!correo || !password) return mostrarAlerta("Ingresa correo y contraseña", "warning");

    const res = await fetch(`${AUTH_URL}/login`, {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify({ correo, password })
    });
    if (!res.ok) return mostrarAlerta("Credenciales inválidas", "danger");

    const data = await res.json();
    localStorage.setItem("jwt_token", data.token);
    localStorage.setItem("jwt_user", JSON.stringify(data.usuario));
    actualizarUIAuth();
    cargarTodas();
    mostrarAlerta(`Sesión iniciada como ${data.usuario.rol}`, "success");
}

async function registrarCuenta() {
    const nombre = document.getElementById("auth-nombre").value.trim();
    const correo = document.getElementById("auth-correo").value.trim();
    const password = document.getElementById("auth-password").value;
    if (!nombre || !correo || password.length < 6) {
        return mostrarAlerta("Completa nombre, correo y contraseña (mínimo 6 caracteres)", "warning");
    }

    const res = await fetch(`${AUTH_URL}/registro`, {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify({ nombre, correo, password })
    });
    if (!res.ok) {
        const err = await res.json().catch(() => null);
        return mostrarAlerta(err?.error || `Error al registrar (${res.status})`, "danger");
    }

    const data = await res.json();
    localStorage.setItem("jwt_token", data.token);
    localStorage.setItem("jwt_user", JSON.stringify(data.usuario));
    actualizarUIAuth();
    cargarTodas();
    mostrarAlerta("Cuenta creada correctamente", "success");
}

function cerrarSesion() {
    localStorage.removeItem("jwt_token");
    localStorage.removeItem("jwt_user");
    resetFormulario();
    actualizarUIAuth();
    cargarTodas();
}

function manejarNoAutorizado(status) {
    if (status === 401) {
        cerrarSesion();
        mostrarAlerta("Sesión expirada, vuelve a iniciar sesión", "warning");
        return true;
    }
    return false;
}

async function cargarTodas() {
    document.getElementById("filtro-categoria").value = "";
    document.getElementById("buscar-id").value = "";
    try {
        const res = await fetch(API_URL);
        renderTabla(await res.json());
    } catch {
        mostrarAlerta("No se pudo establecer conexión con el servidor", "danger");
    }
}

async function buscarPorId() {
    const id = document.getElementById("buscar-id").value.trim();
    if (!id) return mostrarAlerta("Ingresa un identificador para buscar", "warning");

    const res = await fetch(`${API_URL}/${encodeURIComponent(id)}`);
    if (!res.ok) return mostrarAlerta(`Convocatoria no encontrada (${res.status})`, "danger");

    const convocatoria = await res.json();
    renderTabla([convocatoria]);
    verDetalle(convocatoria.id);
}

async function filtrarPorCategoria() {
    const cat = document.getElementById("filtro-categoria").value.trim();
    if (!cat) return cargarTodas();

    const res = await fetch(`${API_URL}/categoria/${encodeURIComponent(cat)}`);
    renderTabla(await res.json());
}

document.getElementById("form-convocatoria").addEventListener("submit", async (e) => {
    e.preventDefault();

    const id = document.getElementById("convocatoria-id").value;
    const fechaInput = document.getElementById("fecha").value;
    const payload = {
        titulo: document.getElementById("titulo").value.trim(),
        descripcion: document.getElementById("descripcion").value.trim(),
        organizacion: document.getElementById("organizacion").value.trim(),
        categoria: document.getElementById("categoria").value.trim(),
        ubicacion: {
            ciudad: document.getElementById("ciudad").value.trim(),
            estado: document.getElementById("estadoUbicacion").value.trim()
        },
        fecha: fechaInput ? new Date(fechaInput).toISOString() : "",
        duracion_horas: parseInt(document.getElementById("duracion_horas").value, 10) || 0,
        voluntarios_requeridos: parseInt(document.getElementById("voluntarios_requeridos").value, 10) || 0,
        estado: document.getElementById("estado").value
    };

    const res = await fetch(id ? `${API_URL}/${id}` : API_URL, {
        method: id ? "PUT" : "POST",
        headers: authHeaders({ "Content-Type": "application/json" }),
        body: JSON.stringify(payload)
    });

    if (manejarNoAutorizado(res.status)) return;
    if (!res.ok) {
        const err = await res.json().catch(() => null);
        const detalle = err?.details && Object.keys(err.details).length
            ? Object.values(err.details).join(" | ")
            : (err?.error || "Verifica los campos obligatorios");
        return mostrarAlerta(detalle, "danger");
    }

    mostrarAlerta(id ? "Convocatoria actualizada" : "Convocatoria registrada", "success");
    resetFormulario();
    cargarTodas();
});

async function eliminar(id) {
    if (!confirm("¿Eliminar permanentemente esta convocatoria y sus inscripciones?")) return;

    const res = await fetch(`${API_URL}/${id}`, {
        method: "DELETE",
        headers: authHeaders()
    });
    if (manejarNoAutorizado(res.status)) return;
    if (res.status === 204) {
        mostrarAlerta("Convocatoria eliminada", "success");
        cargarTodas();
    } else {
        mostrarAlerta(`Error al eliminar (${res.status})`, "danger");
    }
}

function renderTabla(lista) {
    const tbody = document.getElementById("tabla-body");
    document.getElementById("contador").textContent = lista.length;
    tbody.innerHTML = "";

    if (lista.length === 0) {
        tbody.innerHTML = `<tr><td colspan="6" class="text-center text-muted py-3">Sin registros disponibles</td></tr>`;
        return;
    }

    lista.forEach(c => {
        const badge = c.estado === "abierta" ? "bg-success" : "bg-secondary";
        const botonesAdmin = esAdmin()
            ? `<button class="btn btn-outline-warning btn-sm" onclick="cargarParaEditar('${c.id}')">Editar</button>
               <button class="btn btn-outline-danger btn-sm" onclick="eliminar('${c.id}')">Borrar</button>`
            : "";

        tbody.innerHTML += `
            <tr>
                <td>
                    <div class="fw-semibold">${escapeHtml(c.titulo)}</div>
                    <small class="text-muted">${escapeHtml(c.organizacion)} • <code>${escapeHtml(c.id)}</code></small>
                </td>
                <td><span class="badge bg-info text-dark">${escapeHtml(c.categoria)}</span></td>
                <td><small>${escapeHtml(c.ubicacion?.ciudad)}, ${escapeHtml(c.ubicacion?.estado)}</small></td>
                <td><small>${c.voluntarios_registrados}/${c.voluntarios_requeridos}</small></td>
                <td><span class="badge ${badge}">${escapeHtml(c.estado)}</span></td>
                <td class="text-end text-nowrap">
                    <button class="btn btn-outline-primary btn-sm" onclick="verDetalle('${c.id}')">Ver</button>
                    ${botonesAdmin}
                </td>
            </tr>
        `;
    });
}

async function verDetalle(id) {
    const res = await fetch(`${API_URL}/${id}`);
    if (!res.ok) return;
    const c = await res.json();

    document.getElementById("modal-titulo").textContent = c.titulo;
    document.getElementById("modal-cuerpo").innerHTML = `
        <p><strong>ID:</strong> <code>${escapeHtml(c.id)}</code></p>
        <p><strong>Descripción:</strong> ${escapeHtml(c.descripcion)}</p>
        <p><strong>Organización:</strong> ${escapeHtml(c.organizacion)}</p>
        <p><strong>Categoría:</strong> ${escapeHtml(c.categoria)}</p>
        <p><strong>Ubicación:</strong> ${escapeHtml(c.ubicacion.ciudad)}, ${escapeHtml(c.ubicacion.estado)}</p>
        <p><strong>Fecha:</strong> ${new Date(c.fecha).toLocaleString()}</p>
        <p><strong>Duración:</strong> ${c.duracion_horas} horas</p>
        <p><strong>Voluntarios:</strong> ${c.voluntarios_registrados} de ${c.voluntarios_requeridos}</p>
        <p class="mb-0"><strong>Estado:</strong> ${escapeHtml(c.estado)}</p>
    `;

    const footer = document.getElementById("modal-footer-acciones");
    footer.innerHTML = "";

    if (getToken()) {
        const resIns = await fetch(`${API_URL}/${id}/inscripcion`, { headers: authHeaders() });
        if (manejarNoAutorizado(resIns.status)) {
            modalDetalle.hide();
            return;
        }
        const { inscrito } = await resIns.json();
        if (inscrito) {
            footer.innerHTML = `<button class="btn btn-danger btn-sm" onclick="toggleInscripcion('${c.id}', true)">Cancelar inscripción</button>`;
        } else if (c.estado === "abierta" && c.voluntarios_registrados < c.voluntarios_requeridos) {
            footer.innerHTML = `<button class="btn btn-success btn-sm" onclick="toggleInscripcion('${c.id}', false)">Postularme</button>`;
        }
    }

    modalDetalle.show();
}

async function toggleInscripcion(id, cancelar) {
    const res = await fetch(`${API_URL}/${id}/inscripcion`, {
        method: cancelar ? "DELETE" : "POST",
        headers: authHeaders()
    });
    if (manejarNoAutorizado(res.status)) return;
    if (!res.ok) {
        const err = await res.json().catch(() => null);
        return mostrarAlerta(err?.error || "No se pudo actualizar la inscripción", "danger");
    }

    mostrarAlerta(cancelar ? "Inscripción cancelada" : "Inscripción registrada", "success");
    modalDetalle.hide();
    cargarTodas();
}

async function cargarParaEditar(id) {
    const res = await fetch(`${API_URL}/${id}`);
    if (!res.ok) return;
    const c = await res.json();

    document.getElementById("convocatoria-id").value = c.id;
    document.getElementById("titulo").value = c.titulo;
    document.getElementById("descripcion").value = c.descripcion;
    document.getElementById("organizacion").value = c.organizacion;
    document.getElementById("categoria").value = c.categoria;
    document.getElementById("ciudad").value = c.ubicacion.ciudad;
    document.getElementById("estadoUbicacion").value = c.ubicacion.estado;
    document.getElementById("fecha").value = c.fecha ? c.fecha.slice(0, 16) : "";
    document.getElementById("duracion_horas").value = c.duracion_horas;
    document.getElementById("voluntarios_requeridos").value = c.voluntarios_requeridos;
    document.getElementById("estado").value = c.estado;

    document.getElementById("form-titulo").textContent = "Editando convocatoria";
    document.getElementById("btn-guardar").textContent = "Actualizar Convocatoria";
    document.getElementById("btn-guardar").classList.replace("btn-success", "btn-warning");
    document.getElementById("btn-cancelar").classList.remove("d-none");
}

function resetFormulario() {
    document.getElementById("form-convocatoria").reset();
    document.getElementById("convocatoria-id").value = "";
    document.getElementById("form-titulo").textContent = "Nueva Convocatoria";
    document.getElementById("btn-guardar").textContent = "Guardar Convocatoria";
    document.getElementById("btn-guardar").classList.replace("btn-warning", "btn-success");
    document.getElementById("btn-cancelar").classList.add("d-none");
}

function mostrarAlerta(mensaje, tipo) {
    const alerta = document.getElementById("alerta");
    alerta.className = `alert alert-${tipo}`;
    alerta.textContent = mensaje;
    setTimeout(() => alerta.classList.add("d-none"), 4000);
}

function escapeHtml(text) {
    if (text == null) return "";
    return String(text)
        .replace(/&/g, "&amp;")
        .replace(/</g, "&lt;")
        .replace(/>/g, "&gt;")
        .replace(/"/g, "&quot;");
}