let logged = false;

const classSelect = document.getElementById("classSelect");
const startLessonBtn = document.getElementById("startLessonBtn");
const endLessonBtn = document.getElementById("endLessonBtn");
const errorMessageDiv = document.getElementById("errorMessage");
const qrCode = document.getElementById("qrcode");
const lessonCode = document.getElementById('lessonCode');

let currentLesson = sessionStorage.getItem("current_lesson") || null;
let currentSection = sessionStorage.getItem("current_section") || null;
let lessonTimeout;
let updateCount = 1;

function setupLessonTimeout() {
    if (lessonTimeout)
        clearTimeout(lessonTimeout);

    lessonTimeout = setTimeout(updateLesson, 15000);
}

async function updateLesson() {
    if (!currentSection || !currentLesson) {
        errorMessageDiv.textContent = "Failed to start lesson.";
        return;
    }

    if (updateCount >= 30) {
        await endLesson();
        return;
    }

    const response = await fetch("/startLesson", {
        method: "POST",
        headers: {
            "Content-Type": "application/json"
        },
        credentials: 'include',
        body: JSON.stringify({
            section: currentSection,
            lesson: currentLesson
        })
    });

    if (response.ok) {
        const data = await response.json();
        await start(data);

        updateCount++;
    } else {
        errorMessageDiv.textContent = "Failed to update lesson.";
        clearTimeout(lessonTimeout);
    }
}

async function loadClasses() {
    const response = await fetch("/getSections", {
        method: "POST",
        headers: {
            "Content-Type": "application/json"
        },
        credentials: 'include'
    });

    if (!response.ok) {
        throw new Error(`HTTP error! status: ${response.status}`);
    }

    const classes = await response.json();
    classSelect.innerHTML = '';
    lessonCode.style.display = 'none';

    classes.forEach(className => {
        const option = document.createElement("option");
        option.value = className;
        option.textContent = className;
        classSelect.appendChild(option);
    });

    if (!currentSection && classSelect) {
        currentSection = classSelect.value;
        sessionStorage.setItem("current_section", classSelect.value);
    }

    endLessonBtn.disabled = true;
    startLessonBtn.disabled = false;

    const startedResponse = await fetch("/getStartedLesson", {
        method: "POST",
        headers: {
            "Content-Type": "application/json"
        },
        credentials: 'include'
    });

    if (startedResponse.ok) {
        const data = await startedResponse.json();
        await start(data);
    }
}

async function start(data) {
    errorMessageDiv.style.color = "green";
    errorMessageDiv.textContent = `Lesson "${data.lessonName}" is started successfully!`;

    currentLesson = data.lessonName;
    currentSection = data.sectionName;

    lessonCode.style.display = 'block';
    lessonCode.textContent = `Lesson Code: ${data.lessonNumber}`

    qrCode.innerHTML = '';

    new QRCode(qrCode, {
        text: `https://www.aguattendance.com/student?code=${data.lessonNumber}`,
        width: 550,
        height: 550,
    });

    endLessonBtn.disabled = false;
    startLessonBtn.disabled = true;

    setupLessonTimeout();
}

async function startLesson() {
    const response = await fetch("/createLesson", {
        method: "POST",
        headers: {
            "Content-Type": "application/json"
        },
        credentials: 'include',
        body: JSON.stringify({
            section: classSelect.value
        })
    });

    if (response.ok) {
        const data = await response.json();
        await start(data);
    } else {
        errorMessageDiv.textContent = "Failed to start lesson.";
    }
}

async function endLesson() {
    if (!currentLesson && !currentSection) {
        errorMessageDiv.textContent = "No lesson is currently running.";
        return;
    }

    const response = await fetch("/endLesson", {
        method: "POST",
        headers: {
            "Content-Type": "application/json"
        },
        credentials: 'include',
        body: JSON.stringify({
            lesson: currentLesson,
            section: currentSection
        })
    });

    if (response.ok) {
        errorMessageDiv.style.color = "green";
        errorMessageDiv.textContent = `Lesson "${currentLesson}" is ended successfully!`;

        sessionStorage.removeItem("current_lesson");
        sessionStorage.removeItem("current_class");

        currentLesson = null;
        currentSection = null;

        lessonCode.style.display = 'none';
        qrCode.innerHTML = '';

        startLessonBtn.disabled = false;
        endLessonBtn.disabled = true;

        clearTimeout(lessonTimeout);
    } else {
        errorMessageDiv.style.color = "red";
        errorMessageDiv.textContent = "Failed to end lesson.";
    }
}

startLessonBtn.addEventListener("click", function() {
    if (!logged)
        return;

    startLesson();
});
endLessonBtn.addEventListener("click", function() {
    if (!logged)
        return;

    endLesson();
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
    await loadClasses();
}

document.getElementById("dashboardButton").addEventListener("click", function() {
    if (!logged)
        return;

    window.location.href = 'dashboard';
});