const apiBase = "/api/admin/appointments";
const allStatusValues = ["WAITING", "CONSULTING", "COMPLETED", "CANCELLED"];
let appointments = [];

function showDashboardMessage(text, type = "error") {
    const message = document.querySelector("#dashboard-message");
    message.textContent = text;
    message.className = `message message-${type}`;
    message.hidden = false;
}

async function requestJson(url, options = {}) {
    const response = await fetch(url, options);
    const contentType = response.headers.get("content-type") || "";
    const result = contentType.includes("application/json") ? await response.json() : null;
    if (response.status === 401) {
        window.location.assign("/login.html");
        throw new Error("Your admin session has expired. Please sign in again.");
    }
    if (!response.ok) {
        throw new Error(result?.message || "The request could not be completed.");
    }
    return result;
}

async function secureOptions(method, body) {
    const csrfResponse = await fetch("/api/csrf");
    if (!csrfResponse.ok) {
        throw new Error("Could not start a secure request. Refresh and sign in again.");
    }
    const csrf = await csrfResponse.json();
    const options = { method, headers: { [csrf.headerName]: csrf.token } };
    if (body !== undefined) {
        options.headers["Content-Type"] = "application/json";
        options.body = JSON.stringify(body);
    }
    return options;
}

function formatDate(value) {
    return new Date(`${value}T00:00:00`).toLocaleDateString(undefined, {
        year: "numeric", month: "short", day: "numeric"
    });
}

function escapeHtml(value) {
    return String(value).replace(/[&<>"']/g, (character) => ({
        "&": "&amp;", "<": "&lt;", ">": "&gt;", '"': "&quot;", "'": "&#39;"
    })[character]);
}

function updateStats() {
    document.querySelector("#stat-total").textContent = appointments.length;
    document.querySelector("#stat-waiting").textContent = appointments.filter((item) => item.status === "WAITING").length;
    document.querySelector("#stat-consulting").textContent = appointments.filter((item) => item.status === "CONSULTING").length;
    document.querySelector("#stat-completed").textContent = appointments.filter((item) => item.status === "COMPLETED").length;
    document.querySelector("#stat-cancelled").textContent = appointments.filter((item) => item.status === "CANCELLED").length;
}

function renderRows(rows) {
    const tbody = document.querySelector("#appointment-rows");
    document.querySelector("#result-count").textContent = `${rows.length} ${rows.length === 1 ? "appointment" : "appointments"}`;
    if (!rows.length) {
        tbody.innerHTML = '<tr><td class="table-loading" colspan="9">No appointments match those filters.</td></tr>';
        return;
    }

    tbody.innerHTML = rows.map((item) => `
        <tr>
            <td>${item.id}</td>
            <td class="token-cell">${escapeHtml(item.tokenNumber)}</td>
            <td><strong>${escapeHtml(item.patientName)}</strong></td>
            <td>${escapeHtml(item.doctorName)}</td>
            <td>${escapeHtml(item.department)}</td>
            <td>${formatDate(item.appointmentDate)}</td>
            <td>${escapeHtml(item.appointmentTime)}</td>
            <td><span class="status-badge status-${item.status}">${item.status}</span></td>
            <td><div class="action-cell">
                <button class="action-button" data-action="edit" data-id="${item.id}" type="button">Edit</button>
                <select class="status-select" data-status-for="${item.id}" aria-label="Status for ${escapeHtml(item.tokenNumber)}">
                    ${allStatusValues.map((status) => `<option ${status === item.status ? "selected" : ""}>${status}</option>`).join("")}
                </select>
                <button class="action-button" data-action="status" data-id="${item.id}" type="button">Update</button>
                <button class="action-button" data-action="cancel" data-id="${item.id}" type="button">Cancel</button>
                <button class="action-button action-delete" data-action="delete" data-id="${item.id}" type="button">Delete</button>
            </div></td>
        </tr>`).join("");
}

async function loadAppointments() {
    const params = new URLSearchParams();
    const filters = new FormData(document.querySelector("#filter-form"));
    for (const [key, value] of filters.entries()) {
        if (value) params.set(key, value);
    }

    try {
        const [all, filtered] = await Promise.all([
            requestJson(apiBase),
            requestJson(`${apiBase}${params.size ? `?${params}` : ""}`)
        ]);
        appointments = all;
        updateStats();
        renderRows(filtered);
        document.querySelector("#dashboard-message").hidden = true;
    } catch (error) {
        showDashboardMessage(error.message);
        document.querySelector("#appointment-rows").innerHTML =
            '<tr><td class="table-loading" colspan="9">Appointments could not be loaded.</td></tr>';
    }
}

const filterForm = document.querySelector("#filter-form");
filterForm.addEventListener("submit", (event) => {
    event.preventDefault();
    loadAppointments();
});

document.querySelector("#clear-filters").addEventListener("click", () => {
    filterForm.reset();
    loadAppointments();
});

document.querySelector("#appointment-rows").addEventListener("click", async (event) => {
    const button = event.target.closest("button[data-action]");
    if (!button) return;
    const { action, id } = button.dataset;
    const appointment = appointments.find((item) => String(item.id) === id);
    if (!appointment) {
        await loadAppointments();
        return;
    }

    try {
        if (action === "edit") {
            const dialog = document.querySelector("#edit-dialog");
            const form = document.querySelector("#edit-form");
            for (const [key, value] of Object.entries(appointment)) {
                if (form.elements[key]) form.elements[key].value = value ?? "";
            }
            dialog.showModal();
            return;
        }
        if (action === "status") {
            const status = document.querySelector(`[data-status-for="${id}"]`).value;
            await requestJson(`${apiBase}/${id}/status`, await secureOptions("PATCH", { status }));
        } else if (action === "cancel") {
            if (!window.confirm(`Cancel appointment ${appointment.tokenNumber}?`)) return;
            await requestJson(`${apiBase}/${id}/status`, await secureOptions("PATCH", { status: "CANCELLED" }));
        } else if (action === "delete") {
            if (!window.confirm(`Permanently delete appointment ${appointment.tokenNumber}? This cannot be undone.`)) return;
            await requestJson(`${apiBase}/${id}`, await secureOptions("DELETE"));
        }
        await loadAppointments();
        showDashboardMessage(action === "delete" ? "Appointment deleted." : "Appointment updated.", "success");
    } catch (error) {
        showDashboardMessage(error.message);
    }
});

const editDialog = document.querySelector("#edit-dialog");
document.querySelectorAll(".dialog-close").forEach((button) => {
    button.addEventListener("click", () => editDialog.close());
});

document.querySelector("#edit-form").addEventListener("submit", async (event) => {
    event.preventDefault();
    const form = event.currentTarget;
    const payload = Object.fromEntries(new FormData(form).entries());
    const id = payload.id;
    delete payload.id;
    payload.age = Number(payload.age);
    try {
        await requestJson(`${apiBase}/${id}`, await secureOptions("PUT", payload));
        editDialog.close();
        await loadAppointments();
        showDashboardMessage("Appointment details saved.", "success");
    } catch (error) {
        showDashboardMessage(error.message);
    }
});

document.querySelector("#logout-button").addEventListener("click", async () => {
    try {
        const csrf = await fetch("/api/csrf").then((response) => response.json());
        await fetch("/logout", { method: "POST", headers: { [csrf.headerName]: csrf.token } });
        window.location.assign("/login.html?logout");
    } catch (error) {
        showDashboardMessage("Could not log out cleanly. Please refresh and try again.");
    }
});

document.querySelectorAll(".nav-toggle").forEach((toggle) => {
    toggle.addEventListener("click", () => {
        const links = toggle.parentElement.querySelector(".nav-links");
        const isOpen = links.classList.toggle("is-open");
        toggle.setAttribute("aria-expanded", String(isOpen));
    });
});

loadAppointments();
