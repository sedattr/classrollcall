let logged = false;

document.getElementById("dashboardButton").addEventListener("click", function() {
    if (!logged)
        return;

    window.location.href = 'dashboard';
});

window.onload = async function() {
    const response = await fetch("/isLogged", {
        method: "POST",
        headers: {
            "Content-Type": "application/json",
            "Credentials": "include"
        },
        credentials: 'include'
    });

    if (!response.ok) {
        window.location.href = "login";
        return;
    }

    logged = true;
}