
const AUTH_API = "/api/v1/auth";

function showMessage(element, message, success = false) {
    element.textContent = message;
    element.style.color = success ? "#16803c" : "#c0392b";
}

function saveSession(data) {
    // Keep the token for this browser session only.
    sessionStorage.setItem("civicpulse_token", data.token);
    sessionStorage.setItem(
        "civicpulse_user",
        JSON.stringify(data.user)
    );
}

// LOGIN
const loginForm = document.getElementById("loginForm");

if (loginForm) {
    loginForm.addEventListener("submit", async (event) => {
        event.preventDefault();

        const email = document.getElementById("email").value.trim();
        const password = document.getElementById("password").value;
        const message = document.getElementById("message");
        const button = document.getElementById("loginButton");

        button.disabled = true;
        button.textContent = "Signing in...";

        try {
            const response = await fetch(`${AUTH_API}/login`, {
                method: "POST",
                headers: {
                    "Content-Type": "application/json"
                },
                body: JSON.stringify({ email, password })
            });

            const data = await response.json();

            if (!response.ok) {
                throw new Error(data.message || "Login failed");
            }

            saveSession(data);
            showMessage(message, "Login successful!", true);

            window.location.href = "/dashboard";

        } catch (error) {
            showMessage(message, error.message);
        } finally {
            button.disabled = false;
            button.textContent = "Sign In";
        }
    });
}


// REGISTRATION
const registerForm = document.getElementById("registerForm");

if (registerForm) {
    registerForm.addEventListener("submit", async (event) => {
        event.preventDefault();

        const name = document.getElementById("name").value.trim();
        const email = document.getElementById("email").value.trim();
        const password = document.getElementById("password").value;
        const confirmPassword =
            document.getElementById("confirmPassword").value;

        const message = document.getElementById("message");
        const button = document.getElementById("registerButton");

        if (password !== confirmPassword) {
            showMessage(message, "Passwords do not match.");
            return;
        }

        button.disabled = true;
        button.textContent = "Creating account...";

        try {
            const response = await fetch(`${AUTH_API}/register`, {
                method: "POST",
                headers: {
                    "Content-Type": "application/json"
                },
                body: JSON.stringify({ name, email, password })
            });

            const data = await response.json();

            if (!response.ok) {
                throw new Error(data.message || "Registration failed");
            }

            saveSession(data);
            showMessage(message, "Account created successfully!", true);

            window.location.href = "/dashboard";

        } catch (error) {
            showMessage(message, error.message);
        } finally {
            button.disabled = false;
            button.textContent = "Create Account";
        }
    });
}
