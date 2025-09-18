package me.sedattr.classrollcall.others;

import me.sedattr.classrollcall.AttendanceApplication;
import me.sedattr.classrollcall.managers.Lesson;
import me.sedattr.classrollcall.managers.Section;
import me.sedattr.classrollcall.managers.Student;
import me.sedattr.classrollcall.managers.Teacher;

import java.sql.*;
import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Collectors;

public class MySQLDatabase {
    private Connection connection;
    private final String user;
    private final String password;
    private final String url;

    public MySQLDatabase() {
        this.url = "jdbc:mysql://127.0.0.1:3306/class_roll_call";
        this.user = "root";
        this.password = "mysql_password";

        System.out.println("MySQL is connecting...");
        this.connection = getConnection();
        if (this.connection == null) {
            System.out.println("MySQL is not connected!");
            return;
        }
        System.out.println("MySQL is connected!");

        try (
                Connection connection = getConnection();
                PreparedStatement statement1 = connection.prepareStatement("CREATE TABLE IF NOT EXISTS " + "rc_teachers" + " (" +
                        "username VARCHAR(255) PRIMARY KEY, " +
                        "password TEXT);");

                PreparedStatement statement2 = connection.prepareStatement("CREATE TABLE IF NOT EXISTS " + "rc_sections" + " (" +
                        "name VARCHAR(255), " +
                        "teacher VARCHAR(255), " +
                        "students TEXT, " +
                        "PRIMARY KEY(name, teacher), " +
                        "CONSTRAINT sections_fk_teacher FOREIGN KEY (teacher) REFERENCES rc_teachers(username) ON DELETE CASCADE" +
                        ");");

                PreparedStatement statement3 = connection.prepareStatement("CREATE TABLE IF NOT EXISTS " + "rc_lessons" + " (" +
                        "name VARCHAR(255), " +
                        "teacher VARCHAR(255), " +
                        "section VARCHAR(255), " +
                        "time BIGINT, " +
                        "PRIMARY KEY(name, teacher, section), " +
                        "CONSTRAINT lessons_fk_teacher FOREIGN KEY (teacher) REFERENCES rc_teachers(username) ON DELETE CASCADE, " +
                        "CONSTRAINT lessons_fk_section FOREIGN KEY (section) REFERENCES rc_sections(name) ON DELETE CASCADE" +
                        ");");

                PreparedStatement statement4 = connection.prepareStatement("CREATE TABLE IF NOT EXISTS " + "rc_students" + " (" +
                        "name VARCHAR(255), " +
                        "number BIGINT, " +
                        "section VARCHAR(255), " +
                        "lesson VARCHAR(255), " +
                        "attend BIGINT, " +
                        "manual BOOL, " +
                        "PRIMARY KEY(name, number, section, lesson), " +
                        "CONSTRAINT students_fk_section FOREIGN KEY (section) REFERENCES rc_sections(name) ON DELETE CASCADE, " +
                        "CONSTRAINT students_fk_lesson FOREIGN KEY (lesson) REFERENCES rc_lessons(name) ON DELETE CASCADE" +
                        ");")
        ) {
            statement1.execute();
            statement2.execute();
            statement3.execute();
            statement4.execute();
        } catch (SQLException e) {
            e.printStackTrace();
        }

        System.out.println("INFO: Teachers are getting loaded...");
        CompletableFuture<Map<String, Teacher>> teachers = loadAllTeachers();

        teachers.thenAccept(allTeachers -> {
            System.out.println("INFO: All teachers are loaded! (" + allTeachers.size() + " teachers)");
            AttendanceApplication.teachers = allTeachers;

            System.out.println("INFO: Sections are getting loaded...");
            CompletableFuture<Map<String, Section>> sections = loadAllSections();

            sections.thenAccept(allSections -> {
                System.out.println("INFO: All sections are loaded! (" + allSections.size() + " sections)");
                AttendanceApplication.sections = allSections;

                System.out.println("INFO: Lessons are getting loaded...");
                CompletableFuture<Map<String, Lesson>> lessons = loadAllLessons();

                lessons.thenAccept(allLessons -> {
                    System.out.println("INFO: All lessons are loaded! (" + allLessons.size() + " lessons)");
                    AttendanceApplication.lessons = allLessons;

                    System.out.println("INFO: Students are getting loaded...");
                    CompletableFuture<Map<String, Student>> students = loadAllStudents();

                    students.thenAccept(allStudents -> {
                        System.out.println("INFO: All students are loaded! (" + allStudents.size() + " students)");
                        AttendanceApplication.students = allStudents;
                    });
                });
            });
        });
    }

    private void checkMissingStudents(String text, String lessonName, String sectionName) {
        Lesson lesson = AttendanceApplication.getLesson(sectionName, lessonName);

        for (Student student : lesson.getStudents().values()) {
            String number = String.valueOf(student.getNumber());

            if (!text.contains(number))
                System.out.println(number + " is missing in " + lessonName);
        }
    }

    public Connection getConnection() {
        try {
            if (isConnected())
                return this.connection;

            Class.forName("com.mysql.cj.jdbc.Driver");
            return this.connection = DriverManager.getConnection(this.url, this.user, this.password);
        } catch (SQLException | ClassNotFoundException e) {
            e.printStackTrace();
        }

        return null;
    }

    public boolean isConnected() {
        if (this.connection != null)
            try {
                return !this.connection.isClosed();
            } catch (Exception e) {
                e.printStackTrace();
            }

        return false;
    }

    public CompletableFuture<Map<String, Teacher>> loadAllTeachers() {
        return CompletableFuture.supplyAsync(() -> {
        String query = "SELECT * FROM rc_teachers";
        Map<String, Teacher> teachers = new HashMap<>();

        try (
                Connection connection = getConnection();
                PreparedStatement statement = connection.prepareStatement(query)
        ) {
            ResultSet set = statement.executeQuery();

            while (set.next()) {
                String username = set.getString("username");
                String password = set.getString("password");

                teachers.put(username, new Teacher(username, password));
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }

        return teachers;
        });
    }

    public CompletableFuture<Map<String, Section>> loadAllSections() {
        return CompletableFuture.supplyAsync(() -> {
            String query = "SELECT * FROM rc_sections";
            Map<String, Section> sections = new HashMap<>();

            try (
                    Connection connection = getConnection();
                    PreparedStatement statement = connection.prepareStatement(query)
            ) {
                ResultSet set = statement.executeQuery();

                while (set.next()) {
                    String name = set.getString("name");
                    String teacherName = set.getString("teacher");
                    String studentsString = set.getString("students");

                    Set<String> students = Arrays.stream(studentsString.split("\\|" + "\\|"))
                            .collect(Collectors.toSet());

                    Section section;
                    if (!students.isEmpty())
                        section = new Section(name, teacherName, students);
                    else
                        section = new Section(name, teacherName);

                    Teacher teacher = AttendanceApplication.getTeacher(teacherName);
                    if (teacher != null)
                        teacher.addSection(section);

                    sections.put(teacherName + "_" + name, section);
                }
            } catch (SQLException e) {
                e.printStackTrace();
            }

            return sections;
        });
    }

    public CompletableFuture<Map<String, Lesson>> loadAllLessons() {
        return CompletableFuture.supplyAsync(() -> {
            String query = "SELECT * FROM rc_lessons";
            Map<String, Lesson> lessons = new HashMap<>();

            try (
                    Connection connection = getConnection();
                    PreparedStatement statement = connection.prepareStatement(query)
            ) {
                ResultSet set = statement.executeQuery();

                while (set.next()) {
                    String name = set.getString("name");
                    String teacher = set.getString("teacher");
                    String sectionName = set.getString("section");
                    int time = set.getInt("time");

                    Lesson lesson = new Lesson(name, teacher, sectionName, time);
                    Section section = AttendanceApplication.getSection(teacher, sectionName);
                    if (section != null)
                        section.addLesson(lesson);

                    lessons.put(sectionName + "_" + name, lesson);
                }
            } catch (SQLException e) {
                e.printStackTrace();
            }

            return lessons;
        });
    }

    public CompletableFuture<Map<String, Student>> loadAllStudents() {
        return CompletableFuture.supplyAsync(() -> {
            String query = "SELECT * FROM rc_students";
            Map<String, Student> students = new HashMap<>();

            try (
                    Connection connection = getConnection();
                    PreparedStatement statement = connection.prepareStatement(query)
            ) {
                ResultSet set = statement.executeQuery();

                while (set.next()) {
                    String name = set.getString("name");
                    long number = set.getLong("number");
                    String sectionName = set.getString("section");
                    String lessonName = set.getString("lesson");
                    int attend = set.getInt("attend");
                    boolean manual = set.getBoolean("manual");

                    Student student = new Student(name, number, manual, sectionName, lessonName, attend);
                    Lesson lesson = AttendanceApplication.getLesson(sectionName, lessonName);
                    if (lesson != null)
                        lesson.addStudent(student);

                    students.put(lessonName + "_" + name, student);
                }
            } catch (SQLException e) {
                e.printStackTrace();
            }

            return students;
        });
    }

    public void deleteLesson(String lessonName) {
        String sql = "DELETE FROM rc_lessons WHERE name = ?";

        try (
                Connection connection = getConnection();
                PreparedStatement statement = connection.prepareStatement(sql);
        ) {
            statement.setString(1, lessonName);

            statement.execute();
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    public void createLesson(Lesson lesson) {
        String sql = "INSERT INTO rc_lessons (name, teacher, section, time) VALUES (?, ?, ?, ?)";

        try (
                Connection connection = getConnection();
                PreparedStatement statement = connection.prepareStatement(sql);
        ) {
            statement.setString(1, lesson.getName());
            statement.setString(2, lesson.getTeacher());
            statement.setString(3, lesson.getSection());
            statement.setLong(4, lesson.getCreate());

            statement.execute();
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    public void addTeacher(Teacher teacher) {
        String sql = "INSERT INTO rc_teachers (username, password) VALUES (?, ?)";

        try (
                Connection connection = getConnection();
                PreparedStatement statement = connection.prepareStatement(sql);
        ) {
            statement.setString(1, teacher.getUsername());
            statement.setString(2, teacher.getPassword());

            statement.execute();
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    public void removeTeacher(String username) {
        String sql = "DELETE FROM rc_teachers WHERE username = ?";

        try (
                Connection connection = getConnection();
                PreparedStatement statement = connection.prepareStatement(sql);
        ) {
            statement.setString(1, username);
            statement.execute();
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    public void removeStudent(long studentId, String lessonName, String sectionName) {
        String sql = "DELETE FROM rc_students WHERE number = ? AND lesson = ? AND section = ?";

        try (
                Connection connection = getConnection();
                PreparedStatement statement = connection.prepareStatement(sql);
        ) {
            statement.setLong(1, studentId);
            statement.setString(2, lessonName);
            statement.setString(3, sectionName);

            statement.execute();
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    public CompletableFuture<Boolean> addStudent(Student student) {
        return CompletableFuture.supplyAsync(() -> {
            String sql = "INSERT INTO rc_students (name, number, section, lesson, attend, manual) VALUES (?, ?, ?, ?, ?, ?)";

            try (
                    Connection connection = getConnection();
                    PreparedStatement statement = connection.prepareStatement(sql);
            ) {
                statement.setString(1, student.getName());
                statement.setLong(2, student.getNumber());
                statement.setString(3, student.getSection());
                statement.setString(4, student.getLesson());
                statement.setLong(5, student.getAttend());
                statement.setBoolean(6, student.isManual());

                int rowsAffected = statement.executeUpdate();
                return rowsAffected > 0;
            } catch (SQLException e) {
                e.printStackTrace();
            }

            return false;
        });
    }

    public void addSection(Section section) {
        String sql = "INSERT INTO rc_sections (name, teacher, students) VALUES (?, ?, ?)";

        try (
                Connection connection = getConnection();
                PreparedStatement statement = connection.prepareStatement(sql);
        ) {
            statement.setString(1, section.getName());
            statement.setString(2, section.getTeacher());

            String studentsString = section.getStudents() != null ? String.join("|", section.getStudents()) : null;
            statement.setString(3, studentsString);

            statement.executeUpdate();
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    public void removeSection(String name) {
        String sql = "DELETE FROM rc_sections WHERE name = ?";

        try (
                Connection connection = getConnection();
                PreparedStatement statement = connection.prepareStatement(sql);
        ) {
            statement.setString(1, name);

            statement.execute();
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    public void changePassword(String teacher, String password) {
        String sql = "UPDATE rc_teachers SET password = ? WHERE username = ?";

        try (
                Connection connection = getConnection();
                PreparedStatement statement = connection.prepareStatement(sql);
        ) {
            statement.setString(1, password);
            statement.setString(2, teacher);

            statement.execute();
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    public void updateSection(Section section) {
        String sql = "UPDATE rc_sections SET students = ? WHERE name = ?";

        try (
                Connection connection = getConnection();
                PreparedStatement statement = connection.prepareStatement(sql);
        ) {
            String studentsString = section.getStudents() != null ? String.join("||", section.getStudents()) : null;
            statement.setString(1, studentsString);
            statement.setString(2, section.getName());

            statement.execute();
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }
}