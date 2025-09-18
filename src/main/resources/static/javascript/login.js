async function handleLogin(event) {
    event.preventDefault();

    const username = document.getElementById("username").value.trim();
    const password = document.getElementById("password").value.trim();

    const response = await fetch("/login", {
        method: "POST",
        headers: {
            "Content-Type": "application/json"
        },
        credentials: 'include',
        body: JSON.stringify({
            username: username,
            password: password
        })
    });

    if (response.ok) {
        document.getElementById("errorMessage").textContent = "Logged!";
        window.location.href = "dashboard";
    } else {
        document.getElementById("errorMessage").textContent = "Invalid credentials!";
    }
}

window.onload = async function() {
    const response = await fetch("/isLogged", {
        method: "POST",
        headers: {
            "Content-Type": "application/json"
        },
        credentials: 'include'
    });

    if (response.ok) {
        window.location.href = "dashboard";
    }
}

document.getElementById("loginForm").addEventListener("submit", handleLogin);