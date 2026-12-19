const loginForm = document.querySelector("#login-form");
if (loginForm) {
    const loginMessage = document.querySelector("#login-message");
    const query = new URLSearchParams(window.location.search);
    if (query.has("error")) {
        loginMessage.textContent = "The username or password was not accepted. Please try again.";
        loginMessage.className = "message message-error";
        loginMessage.hidden = false;
    } else if (query.has("logout")) {
        loginMessage.textContent = "You have been securely logged out.";
        loginMessage.className = "message message-success";
        loginMessage.hidden = false;
    }

    loginForm.addEventListener("submit", async (event) => {
        event.preventDefault();
        const button = loginForm.querySelector('button[type="submit"]');
        button.disabled = true;
        button.querySelector(".button-label").textContent = "Signing in…";
        button.querySelector(".button-spinner").hidden = false;
        loginMessage.hidden = true;

        try {
            const csrfResponse = await fetch("/api/csrf");
            if (!csrfResponse.ok) {
                throw new Error("Could not start a secure login. Refresh the page and try again.");
            }
            const csrf = await csrfResponse.json();
            const response = await fetch("/login", {
                method: "POST",
                headers: {
                    "Content-Type": "application/x-www-form-urlencoded",
                    [csrf.headerName]: csrf.token
                },
                body: new URLSearchParams(new FormData(loginForm))
            });

            if (response.url.includes("/admin.html")) {
                window.location.assign("/admin.html");
                return;
            }
            if (response.url.includes("error")) {
                throw new Error("The username or password was not accepted. Please try again.");
            }
            throw new Error("Login did not complete. Please check the server configuration.");
        } catch (error) {
            loginMessage.textContent = error.message;
            loginMessage.className = "message message-error";
            loginMessage.hidden = false;
            button.disabled = false;
            button.querySelector(".button-label").textContent = "Sign in securely";
            button.querySelector(".button-spinner").hidden = true;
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

document.querySelector("#logout-button")?.addEventListener("click", async () => {
    try {
        const csrfResponse = await fetch("/api/csrf");
        const csrf = await csrfResponse.json();
        await fetch("/logout", { method: "POST", headers: { [csrf.headerName]: csrf.token } });
        window.location.assign("/login.html?logout");
    } catch (error) {
        window.alert("Could not log out cleanly. Please refresh and try again.");
    }
});
