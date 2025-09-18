const feedback = document.getElementById("feedback");

function showFeedback(message, color = "red") {
    feedback.style.color = color;
    feedback.textContent = message;
}

function enableSubmit(submitButton) {
    submitButton.textContent = "Attend";
    submitButton.disabled = false;
}

async function handleSubmit(event) {
    event.preventDefault();

    const submitButton = document.getElementById("submitBtn");
    submitButton.disabled = true;
    submitButton.textContent = "Submitting...";

    const studentId = document.getElementById("studentId").value.trim();
    const lessonCode = document.getElementById("lessonCode").value.trim();

    const response = await fetch("/getLessonInfo", {
        method: "POST",
        headers: {
            "Content-Type": "application/json"
        },
        credentials: 'include',
        body: JSON.stringify({
            number: lessonCode
        })
    });

    if (!response.ok) {
        showFeedback("This lesson is not found! The code may have changed.");

        enableSubmit(submitButton);
        return;
    }

    let text = await response.json();
    if (!text.teacher || !text.lesson || !text.section) {
        showFeedback("Invalid lesson data received! (Report to the instructor.)");

        enableSubmit(submitButton);
        return;
    }

    const teacherName = text.teacher;
    const lessonName = text.lesson;
    const sectionName = text.section;

    let item = `${teacherName}_${sectionName}_${lessonName}`;

    let usedNumber = localStorage.getItem(item) || sessionStorage.getItem(item);
    if (usedNumber && usedNumber !== studentId) {
        await addError("Device used for: " + usedNumber, studentId, teacherName, sectionName, lessonName);
    }

    if (navigator.geolocation) {
        showFeedback("Fetching location... (This may take long!)", "orange");
        await addError("Trying attend", studentId, teacherName, sectionName, lessonName);

        navigator.geolocation.getCurrentPosition(
            (position) => {
                const latitude = position.coords.latitude;
                const longitude = position.coords.longitude;

                submitAttendance(studentId, latitude, longitude, teacherName, sectionName, lessonName);
                enableSubmit(submitButton);
            },
            (error) => {
                handleGeolocationError(error, studentId, teacherName, sectionName, lessonName);
                enableSubmit(submitButton);
            },
            {
                timeout: 30000,
                maximumAge: 0,
                enableHighAccuracy: true
            }
        );
    } else {
        showFeedback("Geolocation is not supported by this browser!");
        await addError("Geolocation not supported", studentId, teacherName, sectionName, lessonName);

        enableSubmit(submitButton);
    }
}

async function handleGeolocationError(error, studentId, teacherName, sectionName, lessonName) {
    let errorMessage;

    switch (error.code) {
        case error.PERMISSION_DENIED:
            showFeedback("Location permission denied. Please try enabling it in settings. " +
                "If you have it enabled, refresh the page. " +
                "(ANDROID = Left of the website > Page Info > Permissions > Location) " +
                "(IOS = Settings > Privacy > Location Services > Safari)")

            errorMessage = "Location denied"
            break;
        case error.POSITION_UNAVAILABLE:
            showFeedback("Unable to determine your location.");
            errorMessage = "Location unavailable"
            break;
        case error.TIMEOUT:
            showFeedback("Location request timed out, try again.");
            errorMessage = "Location timeout"
            break;
        default:
            showFeedback("An unknown error occurred while fetching your location.");
            errorMessage = "Location unknown error"
            break;
    }

    await addError(errorMessage, studentId, teacherName, sectionName, lessonName);
}

async function addError(errorMessage, studentId, teacherName, sectionName, lessonName) {
    await fetch("/addError", {
        method: "POST",
        headers: {
            "Content-Type": "application/json"
        },
        credentials: 'include',
        body: JSON.stringify({
            teacher: teacherName,
            section: sectionName,
            lesson: lessonName,
            id: studentId,
            error: errorMessage
        })
    });
}

async function submitAttendance(studentId, latitude, longitude, teacherName, sectionName, lessonName) {
    const response = await fetch("/attend", {
        method: "POST",
        headers: {
            "Content-Type": "application/json"
        },
        credentials: 'include',
        body: JSON.stringify({
            teacher: teacherName,
            section: sectionName,
            lesson: lessonName,
            id: studentId,
            latitude: latitude,
            longitude: longitude
        })
    });

    const text = await response.text();
    if (response.ok) {
        let item = `${teacherName}_${sectionName}_${lessonName}`;

        sessionStorage.setItem(item, studentId);
        localStorage.setItem(item, studentId);

        showFeedback(text, "limegreen");
    } else {
        showFeedback(text);
    }
}

function getUrlParameter(name) {
    const regex = new RegExp('[?&]' + name + '=([^&#]*)');
    const results = regex.exec(window.location.href);
    return results ? decodeURIComponent(results[1].replace(/\+/g, ' ')) : null;
}

window.onload = function() {
    const lessonCodeFromURL = getUrlParameter('code');
    if (lessonCodeFromURL) {
        document.getElementById("lessonCode").value = lessonCodeFromURL;
    }
}

document.getElementById("studentForm").addEventListener("submit", handleSubmit);

document.getElementById("homePage").addEventListener("click", function() {
    window.location.href = 'index';
});