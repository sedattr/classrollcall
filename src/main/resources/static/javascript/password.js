let logged = false;

async function handleChange(event) {
    event.preventDefault();

    const oldPassword = document.getElementById("oldPassword").value.trim();
    const newPassword = document.getElementById("newPassword").value.trim();

    const response = await fetch("/changePassword", {
        method: "POST",
        headers: {
            "Content-Type": "application/json"
        },
        credentials: 'include',
        body: JSON.stringify({
            oldPassword: oldPassword,
            newPassword: newPassword
        })
    });

    const errorMessage = document.getElementById("errorMessage");
    if (response.ok) {
        errorMessage.style.color = "limegreen";
        errorMessage.textContent = "Your password is changed!";

        document.getElementById("oldPassword").value = "";
        document.getElementById("newPassword").value = "";
    } else {
        errorMessage.style.color = "red";
        errorMessage.textContent = "Invalid credentials!";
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

    if (!response.ok) {
        window.location.href = "login";
        return;
    }

    logged = true;
}

document.getElementById("passwordForm").addEventListener("submit", function() {
    if (!logged)
        return;

    handleChange(event);
});

document.getElementById("dashboardButton").addEventListener("click", function() {
    if (!logged)
        return;

    window.location.href = 'dashboard';
});