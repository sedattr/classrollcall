let logged = false;

async function loadTeachers() {
    try {
        const response = await fetch("/getTeachers", {
            method: "POST",
            headers: {
                "Content-Type": "application/json"
            },
            credentials: 'include'
        });

        if (!response.ok) {
            console.error('Failed to load teachers:', response.statusText);
            return;
        }

        const text = await response.text();
        const teachers = text ? JSON.parse(text) : [];

        const teachersList = document.getElementById('teachersList');
        teachersList.innerHTML = '';

        teachers.forEach(teacher => {
            const row = document.createElement('tr');
            row.innerHTML = `
                <td>${teacher}</td>
                <td><button onclick="deleteTeacher('${teacher}')">Remove</button></td>
            `;
            teachersList.appendChild(row);
        });
    } catch (error) {
        console.error('Error loading teachers:', error);
    }
}

async function logout(event) {
    event.preventDefault();

    const response = await fetch("/adminLogout", {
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

async function deleteTeacher(username) {
    if (confirm(`Are you sure you want to delete ${username}?`)) {
        try {
            const response = await fetch("/deleteTeacher", {
                method: 'POST',
                headers: {
                    'Content-Type': 'application/json'
                },
                credentials: 'include',
                body: JSON.stringify({ username: username })
            });

            if (response.ok) {
                alert(`${username} has been removed.`);
                await loadTeachers();
            } else {
                alert(`Error deleting ${username}`);
            }
        } catch (error) {
            console.error('Error deleting teacher:', error);
        }
    }
}

async function createTeacher(event) {
    event.preventDefault();

    const username = document.getElementById('username').value;
    const password = document.getElementById('password').value;

    if (username === '' || password === '') {
        alert('Please enter both username and password.');
        return;
    }

    try {
        const response = await fetch("/createTeacher", {
            method: 'POST',
            headers: {
                'Content-Type': 'application/json'
            },
            credentials: 'include',
            body: JSON.stringify({
                username: username,
                password: password
            })
        });

        if (response.ok) {
            alert('Teacher created successfully!');
            await loadTeachers();

            document.getElementById('username').value = '';
            document.getElementById('password').value = '';
        } else {
            alert('Error creating teacher');
        }
    } catch (error) {
        console.error('Error creating teacher:', error);
    }
}

window.onload = async function() {
    const response = await fetch("/isAdmin", {
        method: "POST",
        headers: {
            "Content-Type": "application/json"
        },
        credentials: 'include'
    });

    if (!response.ok) {
        window.location.href = "admin";
        return;
    }

    logged = true;
    await loadTeachers();
}

document.getElementById("createTeacher").addEventListener("click", function() {
    if (!logged)
        return;

    createTeacher(event);
});
document.getElementById("logout").addEventListener("click", function() {
    if (!logged)
        return;

    logout(event);
});