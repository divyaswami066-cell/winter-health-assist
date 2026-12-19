const API_ROOT = "/api";

async function getCsrfToken() {
    const response = await fetch(`${API_ROOT}/csrf`);
    if (!response.ok) {
        throw new Error("Could not start a secure request. Please refresh and try again.");
    }
    return response.json();
}

function showMessage(element, message, type) {
    element.textContent = message;
    element.className = `message message-${type}`;
    element.hidden = false;
}

function setLoading(button, loading) {
    button.disabled = loading;
    button.querySelector(".button-label").textContent = loading ? "Please wait…" : button.dataset.label;
    button.querySelector(".button-spinner").hidden = !loading;
}

function formatDate(value) {
    return new Date(`${value}T00:00:00`).toLocaleDateString(undefined, {
        year: "numeric", month: "long", day: "numeric"
    });
}

function statusClass(status) {
    return `status-badge status-${status}`;
}

function escapeHtml(value) {
    return String(value).replace(/[&<>"']/g, (character) => ({
        "&": "&amp;", "<": "&lt;", ">": "&gt;", '"': "&quot;", "'": "&#39;"
    })[character]);
}

document.querySelectorAll(".submit-button").forEach((button) => {
    button.dataset.label = button.querySelector(".button-label").textContent;
});

const bookingForm = document.querySelector("#booking-form");
if (bookingForm) {
    const today = new Date();
    const localToday = new Date(today.getTime() - today.getTimezoneOffset() * 60000).toISOString().slice(0, 10);
    bookingForm.elements.appointmentDate.min = localToday;

    bookingForm.addEventListener("submit", async (event) => {
        event.preventDefault();
        const button = bookingForm.querySelector('button[type="submit"]');
        const message = document.querySelector("#booking-message");
        const confirmation = document.querySelector("#booking-confirmation");
        message.hidden = true;
        confirmation.hidden = true;
        setLoading(button, true);

        const formData = new FormData(bookingForm);
        const payload = Object.fromEntries(formData.entries());
        payload.age = Number(payload.age);

        try {
            const csrf = await getCsrfToken();
            const response = await fetch(`${API_ROOT}/appointments`, {
                method: "POST",
                headers: { "Content-Type": "application/json", [csrf.headerName]: csrf.token },
                body: JSON.stringify(payload)
            });
            const result = await response.json();
            if (!response.ok) {
                throw new Error(result.message || "We couldn't create your appointment. Check the details and try again.");
            }

            confirmation.innerHTML = `
                <h3>Your appointment is booked ✓</h3>
                <p>Token number: <strong>${result.tokenNumber}</strong></p>
                <p>Private verification code: <strong>${result.verificationCode}</strong></p>
                <p>${escapeHtml(result.doctorName)} · ${formatDate(result.appointmentDate)} at ${result.appointmentTime}</p>
                <p>Save both codes. You will need them to privately track this appointment.</p>`;
            confirmation.hidden = false;
            bookingForm.reset();
            bookingForm.elements.appointmentDate.min = localToday;
        } catch (error) {
            showMessage(message, error.message, "error");
        } finally {
            setLoading(button, false);
        }
    });
}

const trackingForm = document.querySelector("#tracking-form");
if (trackingForm) {
    trackingForm.addEventListener("submit", async (event) => {
        event.preventDefault();
        const button = trackingForm.querySelector('button[type="submit"]');
        const message = document.querySelector("#tracking-message");
        const resultElement = document.querySelector("#tracking-result");
        message.hidden = true;
        resultElement.hidden = true;
        setLoading(button, true);

        try {
            const csrf = await getCsrfToken();
            const response = await fetch(`${API_ROOT}/appointments/track`, {
                method: "POST",
                headers: { "Content-Type": "application/json", [csrf.headerName]: csrf.token },
                body: JSON.stringify(Object.fromEntries(new FormData(trackingForm).entries()))
            });
            const result = await response.json();
            if (!response.ok) {
                throw new Error(result.message || "We couldn't find an appointment with those details.");
            }
            resultElement.innerHTML = `
                <div><span>Token</span><strong>${result.tokenNumber}</strong></div>
                <div><span>Doctor</span><strong>${escapeHtml(result.doctorName)}</strong></div>
                <div><span>Appointment</span><strong>${formatDate(result.appointmentDate)} · ${result.appointmentTime}</strong></div>
                <div><span>Status</span><strong><span class="${statusClass(result.status)}">${result.status}</span></strong></div>
                <p class="tracking-note">Estimated waiting time: ${result.estimatedWaitingTimeMinutes} minutes. ${result.waitingTimeNote}</p>`;
            resultElement.hidden = false;
        } catch (error) {
            showMessage(message, error.message, "error");
        } finally {
            setLoading(button, false);
        }
    });
}

document.querySelectorAll(".nav-toggle").forEach((toggle) => {
    toggle.addEventListener("click", () => {
        const links = toggle.parentElement.querySelector(".nav-links");
        const isOpen = links.classList.toggle("is-open");
        toggle.setAttribute("aria-expanded", String(isOpen));
    });
});
