let logged = false;

async function logout(event) {
    event.preventDefault();

    const response = await fetch("/logout", {
        method: "POST",
        headers: {
            "Content-Type": "application/json"
        },
        credentials: 'include'
    });

    if (response.ok) {
        window.location.href = "index";
    }
}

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
};

document.getElementById("help").addEventListener("click", function() {
    if (!logged)
        return;

    window.location.href = 'help';
});


document.getElementById("lesson").addEventListener("click", function() {
    if (!logged)
        return;

    window.location.href = 'lesson';
});

document.getElementById("lessons").addEventListener("click", function() {
    if (!logged)
        return;

    window.location.href = 'lessons';
});

document.getElementById("classes").addEventListener("click", function() {
    if (!logged)
        return;

    window.location.href = 'classes';
});

document.getElementById("password").addEventListener("click", function() {
    if (!logged)
        return;

    window.location.href = 'password';
});

document.getElementById("logout").addEventListener("click", function() {
    if (!logged)
        return;

    logout(event);
});