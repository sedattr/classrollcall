let logged = false;

const classSelect = document.getElementById("classSelect");
const newClassInput = document.getElementById("newClass");
const addClassBtn = document.getElementById("addClassBtn");
const removeClassBtn = document.getElementById("removeClassBtn");
const studentNameInput = document.getElementById("studentName");
const addStudentBtn = document.getElementById("addStudentBtn");
const errorMessageDiv = document.getElementById("errorMessage");
const studentListContainer = document.getElementById("studentListContainer");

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

    classes.forEach(className => {
        const option = document.createElement("option");
        option.value = className;
        option.textContent = className;
        classSelect.appendChild(option);
    });

    await loadStudents();
}

async function loadStudents() {
    const selectedClass = classSelect.value;
    if (!selectedClass) {
        studentListContainer.textContent = "Class is not selected!";
        return;
    }

    const response = await fetch("/getStudents", {
        method: "POST",
        headers: {
            "Content-Type": "application/json"
        },
        credentials: 'include',
        body: JSON.stringify({ section: selectedClass })
    });

    if (!response.ok) {
        console.error("Error fetching students");
        return;
    }

    const students = await response.json();
    const filteredStudents = students.filter(student => student.trim() !== "");

    studentListContainer.innerHTML = '';

    let studentCount = 0;
    filteredStudents.forEach(student => {
        const studentItem = document.createElement("div");
        studentItem.className = "student-item";
        studentItem.innerHTML = `
                <span>${student}</span>
                <button onclick="removeStudent('${student}')">Remove</button>
            `;
        studentListContainer.appendChild(studentItem);
        studentCount++;
    });

    document.getElementById("studentList").textContent = "Student Count: " + studentCount;
}

async function removeStudent(studentName) {
    const selectedClass = classSelect.value;

    if (!selectedClass) {
        errorMessageDiv.textContent = "Please select a class.";
        return;
    }

    const response = await fetch("/removeStudent", {
        method: "POST",
        headers: {
            "Content-Type": "application/json"
        },
        credentials: 'include',
        body: JSON.stringify({ section: selectedClass, student: studentName })
    });

    if (response.ok) {
        errorMessageDiv.textContent = "Student removed.";
        await loadStudents();
    } else {
        errorMessageDiv.textContent = "Failed to remove student.";
    }
}

addStudentBtn.addEventListener("click", async () => {
    if (!logged)
        return;

    const selectedClass = classSelect.value;
    const studentName = studentNameInput.value.trim();

    if (!selectedClass || !studentName) {
        errorMessageDiv.textContent = "Please select a class and enter a student name.";
        return;
    }

    const namesArray = studentName.split(/\r?\n/).filter(name => name);
    const response = await fetch("/addStudent", {
        method: "POST",
        headers: {
            "Content-Type": "application/json"
        },
        credentials: 'include',
        body: JSON.stringify({
            section: selectedClass,
            student: namesArray
        })
    });

    if (response.ok) {
        await loadStudents();

        errorMessageDiv.textContent = "Student added.";
        studentNameInput.value = '';
    } else {
        errorMessageDiv.textContent = "Failed to add student.";
    }
});

const studentFileInput = document.getElementById("studentFile");
studentFileInput.addEventListener("change", handleFileUpload);

function handleFileUpload(event) {
    const fileInput = event.target;
    const file = fileInput.files[0];
    if (file) {
        const reader = new FileReader();
        reader.onload = async function (e) {
            const data = new Uint8Array(e.target.result);
            const workbook = XLSX.read(data, { type: "array" });
            const sheetName = workbook.SheetNames[0];
            const sheet = workbook.Sheets[sheetName];
            const rows = XLSX.utils.sheet_to_json(sheet, { header: 1 });

            const header = rows[0];
            const nameIndex = header.findIndex(col => col.toLowerCase().includes('name'));
            const surnameIndex = header.findIndex(col => col.toLowerCase().includes('surname'));
            const idIndex = header.findIndex(col => col.toLowerCase().includes('id'));

            const parsedStudents = rows.slice(1).map(row => ({
                name: row[nameIndex],
                surname: row[surnameIndex],
                id: row[idIndex]
            }));

            await addStudentsFromFile(parsedStudents);
            fileInput.value = '';
        };
        reader.readAsArrayBuffer(file);
    }
}

async function addStudentsFromFile(students) {
    const selectedClass = classSelect.value;
    if (!selectedClass) {
        errorMessageDiv.textContent = "Please select a class.";
        return;
    }

    const studentData = students.map(student => `${student.name} ${student.surname} ${student.id}`);

    const response = await fetch("/addStudent", {
        method: "POST",
        headers: {
            "Content-Type": "application/json"
        },
        credentials: 'include',
        body: JSON.stringify({
            section: selectedClass,
            student: studentData
        })
    });

    if (response.ok) {
        await loadStudents();
        errorMessageDiv.textContent = "Students added successfully.";
    } else {
        errorMessageDiv.textContent = "Failed to add students.";
    }
}

addClassBtn.addEventListener("click", async () => {
    if (!logged)
        return;

    const newClassName = newClassInput.value.trim();

    if (newClassName) {
        const response = await fetch("/createSection", {
            method: "POST",
            headers: {
                "Content-Type": "application/json"
            },
            credentials: 'include',
            body: JSON.stringify({
                section: newClassName
            })
        });

        if (response.ok) {
            const option = document.createElement("option");
            option.value = newClassName;
            option.textContent = newClassName;
            classSelect.appendChild(option);

            newClassInput.value = '';
            errorMessageDiv.textContent = "Class added.";
        } else if (response.status === 409) {
            errorMessageDiv.textContent = "Class name already exists!";
        } else {
            errorMessageDiv.textContent = "Failed to add class.";
        }
    } else {
        errorMessageDiv.textContent = "Class name cannot be empty.";
    }
});

studentNameInput.addEventListener('input', () => {
    if (!logged)
        return;

    studentNameInput.style.height = 'auto';
    studentNameInput.style.height = `${studentNameInput.scrollHeight}px`;
});

removeClassBtn.addEventListener("click", async () => {
    if (!logged)
        return;

    const selectedOption = classSelect.selectedOptions[0];

    if (selectedOption) {
        const response = await fetch("/deleteSection", {
            method: "POST",
            headers: {
                "Content-Type": "application/json"
            },
            credentials: 'include',
            body: JSON.stringify({
                section: selectedOption.value
            })
        });

        errorMessageDiv.textContent = "Class removed.";
        selectedOption.remove();
        await loadStudents();
    } else {
        errorMessageDiv.textContent = "Please select a class to remove.";
    }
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

document.getElementById("classSelect").addEventListener("change", function () {
    if (!logged)
        return;

    loadStudents();
});