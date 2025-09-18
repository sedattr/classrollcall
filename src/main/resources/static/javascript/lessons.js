let logged = false;
const savedSection = sessionStorage.getItem('lessons_section') || null;
let attendanceList = {};
let errorList = {};

async function loadSections() {
    try {
        const response = await fetch('/getSections', {
            method: "POST",
            headers: { "Content-Type": "application/json" },
            credentials: 'include'
        });

        if (!response.ok)
            return;

        const sections = await response.json();
        populateSectionSelect(sections);
        await loadAttendance();
    } catch (error) {
        console.error(error);
        alert('Error loading sections. Please try again.');
    }
}

function populateSectionSelect(sections) {
    const sectionSelect = document.getElementById('sections');
    sectionSelect.innerHTML = '';

    sections.forEach(section => {
        const option = document.createElement('option');
        option.value = section;
        option.textContent = section;

        if (savedSection && section === savedSection) {
            option.selected = true;
        }

        sectionSelect.appendChild(option);
    });
}

function loadLessons(lessons) {
    const lessonSelect = document.getElementById('lessons');
    lessonSelect.innerHTML = '';

    const all = document.createElement('option');
    all.value = "ALL";
    all.textContent = "ALL";
    all.selected = true;
    lessonSelect.appendChild(all);

    for (const [lesson] of Object.entries(lessons)) {
        const option = document.createElement('option');

        let newLessonName = lesson.split("-")[1];
        option.value = newLessonName;
        option.textContent = newLessonName;
        option.selected = false;

        lessonSelect.appendChild(option);
    }
}

async function loadAttendance() {
    const section = document.getElementById('sections').value;
    if (!section) {
        document.getElementById('attendanceTable').style.display = 'none';
        return;
    }

    sessionStorage.setItem("lessons_section", section);

    try {
        const [students, lessons] = await Promise.all([
            fetchStudents(section),
            fetchLessons(section)
        ]);
        loadLessons(lessons);

        const filteredStudents = students.filter(student => student.trim() !== '');
        await buildAttendanceTable(lessons, filteredStudents, section);
    } catch (error) {
        console.error(error);
        alert('Error loading attendance. Please try again.');
    }
}

async function fetchStudents(section) {
    const response = await fetch("/getStudents", {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        credentials: 'include',
        body: JSON.stringify({ section: section })
    });

    if (!response.ok) throw new Error('Failed to fetch students.');
    return await response.json();
}

async function fetchLessons(section) {
    const response = await fetch("/getLessons", {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        credentials: 'include',
        body: JSON.stringify({ section: section })
    });

    if (!response.ok) throw new Error('Failed to fetch lessons.');
    return await response.json();
}

async function buildAttendanceTable(lessons, students, section) {
    const tableHeader = document.getElementById('tableHeader');
    const tableBody = document.getElementById('tableBody');

    tableHeader.innerHTML = '<th>STUDENT NAME</th>';
    tableBody.innerHTML = '';

    await fetchAllAttendances(lessons, section);
    await getStartedLesson();

    const lessonCount = Object.keys(lessons).length;
    const studentCount = students.length;

    if (lessonCount <= 0 || studentCount <= 0)
        return;

    document.getElementById('attendanceTable').style.display = 'block';

    const totalHeader = document.createElement('th');
    totalHeader.textContent = 'ATTENDANCE';
    tableHeader.appendChild(totalHeader);

    for (const [lesson, createTime] of Object.entries(lessons)) {
        const lessonHeader = document.createElement('th');
        const lessonContainer = createLessonHeader(lesson, section, createTime);
        lessonHeader.appendChild(lessonContainer);
        tableHeader.appendChild(lessonHeader);
    }

    populateStudentRow(students, lessons, section, tableBody);
}

async function fetchAllAttendances(lessons, section) {
    for (const lesson of Object.keys(lessons)) {
        const response = await fetch("/getAttendance", {
            method: "POST",
            headers: { "Content-Type": "application/json" },
            credentials: 'include',
            body: JSON.stringify({ lesson: lesson, section: section })
        });

        if (response.ok) {
            attendanceList[lesson] = await response.json();
        } else {
            attendanceList[lesson] = [];
        }

        const errors = await fetch("/getErrors", {
            method: "POST",
            headers: { "Content-Type": "application/json" },
            credentials: 'include',
            body: JSON.stringify({ lesson: lesson, section: section })
        });

        if (errors.ok) {
            errorList[lesson] = await errors.json();
        } else {
            errorList[lesson] = [];
        }
    }
}

let startedLesson;

async function getStartedLesson() {
    const startedResponse = await fetch("/getStartedLesson", {
        method: "POST",
        headers: {
            "Content-Type": "application/json"
        },
        credentials: 'include'
    });

    let data = null;
    if (startedResponse.ok)
        data = await startedResponse.json();

    startedLesson = data;
}

function createLessonHeader(lesson, section, createTime) {
    const lessonContainer = document.createElement('div');
    lessonContainer.style.textAlign = 'center';

    const date = new Date(createTime * 1000);
    const formattedDate = date.toLocaleDateString();

    let newLessonName = lesson.split("-")[1];
    lessonContainer.innerHTML = `
        <div>${newLessonName}</div>
        <div>Attend: ${attendanceList[lesson].length || 0}</div>
        <div>${formattedDate}</div>
    `;

    const actionButton = document.createElement('button');

    let ended = !(startedLesson != null && startedLesson.lessonName === lesson && startedLesson.sectionName === section);
    actionButton.textContent = ended ? 'Start Lesson' : 'End Lesson';
    actionButton.onclick = () => handleLessonAction(lessonContainer, formattedDate, actionButton, lesson, section, ended);

    lessonContainer.appendChild(actionButton);
    return lessonContainer;
}

async function handleLessonAction(lessonContainer, formattedDate, button, lesson, section, ended) {
    const endpoint = ended ? "/startLesson" : "/endLesson";
    const response = await fetch(endpoint, {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        credentials: 'include',
        body: JSON.stringify({
            lesson: lesson,
            section: section
        })
    });

    if (!response.ok) {
        alert("Failed to " + (ended ? "start" : "end") + " the lesson.");
        return;
    }

    button.textContent = ended ? "End Lesson" : "Start Lesson";
    if (!ended) {
        sessionStorage.removeItem("current_lesson");
        sessionStorage.removeItem("current_section");

        lessonContainer.innerHTML = `
            <div>${lesson} (ENDED)</div>
            <div>Attendance: ${attendanceList[lesson].length || 0}</div>
            <div>${formattedDate}</div>
        `;

        const actionButton = document.createElement('button');
        actionButton.textContent = 'Start Lesson';
        actionButton.onclick = () => handleLessonAction(lessonContainer, formattedDate, actionButton, lesson, section, ended);

        lessonContainer.appendChild(actionButton);
    } else {
        const data = await response.json();

        sessionStorage.setItem("current_lesson", data.lessonName);
        sessionStorage.setItem("current_section", section);

        window.location.href = "lesson";
    }
}

function populateStudentRow(students, lessons, section, tableBody) {
    const studentAttendance = new Map();

    students.forEach(student => {
        studentAttendance.set(student.trim().toUpperCase(), { attendanceCount: 0, attendedLessons: new Map() });
    });

    Object.keys(lessons).forEach(lesson => {
        const attendees = attendanceList[lesson] || [];
        attendees.forEach(attendee => {
            const studentKey = attendee.name.trim().toUpperCase();
            if (studentAttendance.has(studentKey)) {
                studentAttendance.get(studentKey).attendanceCount++;
                studentAttendance.get(studentKey).attendedLessons.set(lesson, attendee);
            }
        });
    });

    const sortedAttendance = Array.from(studentAttendance.entries()).sort((a, b) => b[1].attendanceCount - a[1].attendanceCount);
    tableBody.innerHTML = '';

    const fragment = document.createDocumentFragment();

    sortedAttendance.forEach(([student, { attendanceCount, attendedLessons }]) => {
        const row = document.createElement('tr');
        const studentCell = document.createElement('td');
        studentCell.textContent = student;
        row.appendChild(studentCell);

        const totalCell = document.createElement('td');
        totalCell.textContent = `${attendanceCount} / ${Object.keys(lessons).length}`;
        row.appendChild(totalCell);

        Object.keys(lessons).forEach(lesson => {
            const lessonCell = document.createElement('td');
            if (attendedLessons.has(lesson)) {
                const attended = attendedLessons.get(lesson);
                updateAttendanceCell(lessonCell, attended);
                removeAttendanceButton(lessonCell, lesson, section, student);
            } else {
                markNotAttended(lessonCell, lesson, student);
                addAttendanceButton(lessonCell, lesson, section, student);
            }
            row.appendChild(lessonCell);
        });

        fragment.appendChild(row);
    });

    tableBody.appendChild(fragment);
}

function updateAttendanceCell(lessonCell, attended) {
    const date = new Date(attended.date * 1000);
    const formattedDate = date.toLocaleString();
    const manual = attended.manual;

    lessonCell.innerHTML = `
        <div>
            ATTENDED ${manual ? "(MANUAL)" : "(QR)"}<br>
            ${"Time: " + formattedDate}
        </div>
    `;
    lessonCell.style.backgroundColor = manual ? 'yellow' : 'lightgreen';
}

function removeAttendanceButton(lessonCell, lesson, section, student) {
    const removeButton = createAttendanceButton("Remove Attendance", async () => {
        if (confirm("Are you sure you want to remove attendance?")) {
            try {
                const response = await fetch("/removeManualAttendance", {
                    method: "POST",
                    headers: { "Content-Type": "application/json" },
                    credentials: 'include',
                    body: JSON.stringify({
                        lesson: lesson,
                        section: section,
                        student: student
                    })
                });

                if (!response.ok)
                    return;

                lessonCell.innerHTML = `<div>NOT ATTENDED</div>`;
                lessonCell.style.backgroundColor = 'lightcoral';

                addAttendanceButton(lessonCell, lesson, section, student);
            } catch (error) {
                alert(error.message);
            }
        }
    });

    lessonCell.appendChild(removeButton);
}

function addAttendanceButton(lessonCell, lesson, section, student) {
    const manualButton = createAttendanceButton("Add Attendance", async () => {
        try {
            const addResponse = await fetch("/addManualAttendance", {
                method: "POST",
                headers: { "Content-Type": "application/json" },
                credentials: 'include',
                body: JSON.stringify({
                    lesson: lesson,
                    section: section,
                    student: student
                })
            });

            if (!addResponse.ok)
                return;

            const date = new Date();
            lessonCell.innerHTML = `
                    <div>ATTENDED MANUAL<br>Time: ${date.toLocaleString()}</div>
                `;
            lessonCell.style.backgroundColor = 'yellow';
            removeAttendanceButton(lessonCell, lesson, section, student);
        } catch (error) {
            alert(error.message);
        }
    });
    lessonCell.appendChild(manualButton);
}

function createAttendanceButton(text, callback) {
    const button = document.createElement('button');
    button.textContent = text;
    button.onclick = callback;
    return button;
}

function markNotAttended(lessonCell, lesson, student) {
    let error = (errorList[lesson] || []).find(e => student.includes(e.id));
    if (error) {
        lessonCell.innerHTML = `
                    <div>
                        NOT ATTENDED<br>
                        ${"Reason: " + error.message}
                    </div>
                `;
        lessonCell.style.backgroundColor = 'orange';
    } else {
        lessonCell.innerHTML = `<div>NOT ATTENDED</div>`;
        lessonCell.style.backgroundColor = 'lightcoral';
    }
}

window.onload = async function() {
    const response = await fetch("/isLogged", {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        credentials: 'include'
    });

    if (!response.ok) {
        location.href = "login";
        return;
    }

    logged = true;
    await loadSections();
}

document.getElementById('searchButton').addEventListener('click', () => {
    const searchValue = document.getElementById('searchInput').value.trim().toLowerCase();
    const tableBody = document.getElementById('tableBody');
    const rows = tableBody.getElementsByTagName('tr');

    Array.from(rows).forEach(row => {
        const studentNameCell = row.getElementsByTagName('td')[0];
        const studentName = studentNameCell ? studentNameCell.textContent.trim().toLowerCase() : '';

        if (studentName.includes(searchValue)) {
            row.style.display = '';
        } else {
            row.style.display = 'none';
        }
    });
});

let showAllStudents = true;

function toggleStudentsWithReasons() {
    const tableBody = document.getElementById('tableBody');
    const rows = Array.from(tableBody.getElementsByTagName('tr'));

    if (showAllStudents) {
        rows.forEach(row => {
            const studentName = row.cells[0]?.textContent?.trim();
            console.log(studentName)

            let showRow = false;

            for (const [lesson, errors] of Object.entries(errorList)) {
                let error = errors.find(e => studentName.includes(e.id));
                if (error) {
                    showRow = true;
                    break;
                }
            }

            row.style.display = showRow ? "" : "none";
        });
    } else {
        rows.forEach(row => {
            row.style.display = "";
        });
    }

    showAllStudents = !showAllStudents;
}

async function filterLessons() {
    const selectedLesson = document.getElementById('lessons').value;

    const tableHeader = document.getElementById('tableHeader');
    const tableBody = document.getElementById('tableBody');

    const lessonHeaders = Array.from(tableHeader.getElementsByTagName('th')).slice(2);
    const lessonRows = tableBody.getElementsByTagName('tr');

    if (selectedLesson === "ALL") {
        Array.from(lessonHeaders).forEach(header => {
            header.style.display = '';
        });
        Array.from(lessonRows).forEach(row => {
            Array.from(row.getElementsByTagName('td')).slice(2).forEach(cell => {
                cell.style.display = '';
            });
        });
    } else {
        Array.from(lessonHeaders).forEach((header) => {
            const lessonCell = header.querySelector('div');
            if (lessonCell && lessonCell.textContent.includes(selectedLesson)) {
                header.style.display = '';
            } else {
                header.style.display = 'none';
            }
        });

        Array.from(lessonRows).forEach(row => {
            Array.from(row.getElementsByTagName('td')).slice(2).forEach((cell, index) => {
                const headerCell = lessonHeaders[index];
                if (headerCell.style.display === 'none') {
                    cell.style.display = 'none';
                } else {
                    cell.style.display = '';
                }
            });
        });
    }
}

function exportToExcel() {
    const tableBody = document.getElementById('tableBody');
    const rows = Array.from(tableBody.getElementsByTagName('tr'));
    const data = [];
    const headerRow = ['STUDENT NAME', 'STUDENT ID', 'ATTENDANCE'];

    const lessonHeaders = document.querySelectorAll('#tableHeader th');
    lessonHeaders.forEach((header, index) => {
        if (index >= 2) {
            let text = header.textContent.trim();
            if (text.includes("Attend")) {
                text = text.replace(/\s+/g, ' ').split(" ");
                text = text[3] + " (" + text[2] + " attended)"
            }

            headerRow.push(text);
        }
    });

    data.push(headerRow);
    rows.forEach(row => {
        const cells = Array.from(row.getElementsByTagName('td'));

        const studentInfo = cells[0].textContent.trim().split(' - ');
        const studentName = studentInfo[0];
        const studentID = studentInfo[1] || 'N/A';
        const attendanceStatus = cells[1].textContent.trim().split(" / ")[0];

        const rowData = [studentName, studentID, attendanceStatus];

        cells.slice(2).forEach(cell => {
            let text = cell.textContent.trim();
            let value = text;

            if (text.includes("(QR)") || text.includes("(MANUAL)")) {
                value = 1;
            } else if (text.includes("NOT ATTENDED")) {
                value = 0;
            }
            rowData.push(value);
        });
        data.push(rowData);
    });

    const wb = XLSX.utils.book_new();
    const ws = XLSX.utils.aoa_to_sheet(data);

    ws['!cols'] = headerRow.map(header => ({wch: header.length + 5}));

    const section = document.getElementById('sections').value;
    const fileName = section ? section + " Attendance.xlsx" : "Attendance.xlsx";

    XLSX.utils.book_append_sheet(wb, ws, 'Attendance');
    XLSX.writeFile(wb, fileName);
}

document.getElementById('exportButton').addEventListener('click', exportToExcel);

document.getElementById('toggleStudents').addEventListener('click', toggleStudentsWithReasons);

document.getElementById('clearButton').addEventListener('click', () => {
    const tableBody = document.getElementById('tableBody');
    const rows = tableBody.getElementsByTagName('tr');

    Array.from(rows).forEach(row => {
        row.style.display = '';
    });
});

let debounceTimer;
document.getElementById("sections").addEventListener("change", function() {
    if (!logged) return;

    clearTimeout(debounceTimer);
    debounceTimer = setTimeout(() => loadAttendance(), 300);
});

document.getElementById("lessons").addEventListener("change", function() {
    if (!logged)
        return;

    clearTimeout(debounceTimer);
    debounceTimer = setTimeout(() => filterLessons(), 300);
});

document.getElementById("dashboardButton").addEventListener("click", function() {
    if (!logged)
        return;

    window.location.href = 'dashboard';
});