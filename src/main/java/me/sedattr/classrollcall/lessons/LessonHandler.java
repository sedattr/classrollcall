package me.sedattr.classrollcall.lessons;

import jakarta.servlet.http.HttpSession;
import me.sedattr.classrollcall.AttendanceApplication;
import me.sedattr.classrollcall.others.MySQLDatabase;
import me.sedattr.classrollcall.managers.Lesson;
import me.sedattr.classrollcall.managers.LessonInfo;
import me.sedattr.classrollcall.managers.Section;
import me.sedattr.classrollcall.managers.Student;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;

import java.time.ZonedDateTime;
import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ThreadLocalRandom;

@Service
public class LessonHandler {
    private static final double SCHOOL_LAT = 38.7361715;
    private static final double SCHOOL_LON = 35.4741616;
    private static final double DISTANCE_THRESHOLD = 1;

    private final MySQLDatabase mySQLDatabase;

    public LessonHandler(MySQLDatabase mySQLDatabase) {
        this.mySQLDatabase = mySQLDatabase;
    }

    public double calculateDistance(double userLat, double userLon) {
        final int R = 6371;

        double latDistance = Math.toRadians(SCHOOL_LAT - userLat);
        double lonDistance = Math.toRadians(SCHOOL_LON - userLon);

        double a = Math.sin(latDistance / 2) * Math.sin(latDistance / 2) + Math.cos(Math.toRadians(userLat)) * Math.cos(Math.toRadians(SCHOOL_LAT)) * Math.sin(lonDistance / 2) * Math.sin(lonDistance / 2);

        double c = 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
        return R * c;
    }

    public boolean isInSchool(double latitude, double longitude) {
        double distance = calculateDistance(latitude, longitude);

        boolean status = distance < DISTANCE_THRESHOLD;
        if (!status)
            System.out.println("Latitude - Longitude - Distance: " + latitude + " - " + longitude + " - " + distance);

        return status;
    }

    public Lesson getLesson(String lessonName, String sectionName) {
        return AttendanceApplication.getLesson(sectionName, lessonName);
    }

    public ResponseEntity<String> attend(HttpSession session, String teacherName, String sectionName, String lessonName, long studentNumber, double latitude, double longitude) {
        Lesson lesson = AttendanceApplication.getLesson(sectionName, lessonName);
        if (lesson == null)
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body("Lesson is not found!");

        if (lesson.isEnded()) {
            lesson.addError(studentNumber, "Lesson is ended");
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body("This lesson is already ended!");
        }

        Section section = AttendanceApplication.getSection(teacherName, sectionName);
        if (section == null) {
            lesson.addError(studentNumber, "Section is not found");
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body("Section is not found!");
        }

        Set<String> students = section.getStudents();
        String fullName = "";

        for (String student : students) {
            long id = getStudentNumber(student, false);

            if (id > 0 && id == studentNumber) {
                fullName = student;
                break;
            }
        }

        if (fullName.isEmpty())
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body("You are not in the lesson's student list!");

        if (!isInSchool(latitude, longitude)) {
            lesson.addError(studentNumber, "Not in school");
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body("You are not in the school!");
        }

        Object object = session.getAttribute(teacherName + "_" + sectionName + "_" + lessonName);
        if (object != null) {
            if (((long) object) == studentNumber)
                return ResponseEntity.ok("Your attendance is already given!");

            lesson.addError(studentNumber, "Device used for: " + object);
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body("This student is already attended!");
        }

        if (lesson.getStudents().containsKey(fullName.toUpperCase(AttendanceApplication.turkish)))
            return ResponseEntity.ok("Your attendance is already given!");

        boolean status = addAttendance(fullName, lesson, sectionName, false);
        if (!status) {
            lesson.addError(studentNumber, "Unknown error");
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body("There is a problem while attending!");
        }

        session.setAttribute(teacherName + "_" + sectionName + "_" + lessonName, studentNumber);
        session.setMaxInactiveInterval(30 * 60);
        lesson.removeError(studentNumber);

        return ResponseEntity.ok("Attendance registered successfully!");
    }

    public void removeAttendance(String studentName, Lesson lesson, String sectionName) {
        if (!lesson.getStudents().containsKey(studentName))
            return;

        Student student = lesson.getStudents().get(studentName);
        if (student == null)
            return;

        this.mySQLDatabase.removeStudent(student.getNumber(), lesson.getName(), sectionName);
        lesson.removeStudent(studentName);
    }

    public long getStudentNumber(String student, boolean isSpace) {
        String[] args = student.split(isSpace ? "\\s+" : "\\|");
        try {
            return Long.parseLong(args[0]);
        } catch (NumberFormatException e) {
            try {
                return Long.parseLong(args[args.length - 1]);
            } catch (NumberFormatException ex) {
                return 0;
            }
        }
    }

    public String getStudentName(String student, boolean isSpace) {
        String[] args = student.split(isSpace ? "\\s+" : "\\|");
        try {
            Long.parseLong(args[0]);
            return String.join(" ", Arrays.copyOfRange(args, 1, args.length));
        } catch (NumberFormatException e) {
            try {
                Long.parseLong(args[args.length - 1]);
                return String.join(" ", Arrays.copyOfRange(args, 0, args.length - 1));
            } catch (NumberFormatException ex) {
                return "";
            }
        }
    }

    public boolean addAttendance(String fullName, Lesson lesson, String sectionName, boolean manual) {
        if (lesson.getStudents().containsKey(fullName))
            return false;

        String studentName = getStudentName(fullName, false);
        long studentNumber = getStudentNumber(fullName, false);
        if (studentNumber <= 0 || studentName.isEmpty())
            return false;

        Student student = new Student(studentName, studentNumber, manual, sectionName, lesson.getName(), ZonedDateTime.now().toEpochSecond());

        CompletableFuture<Boolean> status = this.mySQLDatabase.addStudent(student);
        if (!status.join())
            return false;

        lesson.addStudent(student);
        lesson.removeError(studentNumber);

        return true;
    }

    public boolean isEnded(String lessonName, String sectionName) {
        Lesson lesson = AttendanceApplication.getLesson(sectionName, lessonName);
        if (lesson == null)
            return false;

        return lesson.isEnded();
    }

    public Map<String, String> getStartedLesson(String teacherName) {
        for (LessonInfo lessonInfo : AttendanceApplication.lessonInfos.values()) {
            if (lessonInfo.getTeacher().equals(teacherName)) {
                Map<String, String> response = new HashMap<>();
                response.put("lessonName", lessonInfo.getLesson());
                response.put("sectionName", lessonInfo.getSection());
                response.put("lessonNumber", String.valueOf(lessonInfo.getNumber()));

                return response;
            }
        }

        return null;
    }

    public Map<String, String> addLesson(String sectionName, String teacherName) {
        Section section = AttendanceApplication.getSection(teacherName, sectionName);
        if (section == null)
            return null;

        String lessonName = sectionName + "_" + (section.getLessons().size() + 1);

        int number = 2;
        while (AttendanceApplication.getLesson(sectionName, lessonName) != null) {
            lessonName = sectionName + "_" + (section.getLessons().size() + number);
            number++;
        }

        for (LessonInfo lessonInfo : AttendanceApplication.lessonInfos.values()) {
            if (lessonInfo.getTeacher().equals(teacherName)) {
                endLesson(lessonInfo.getLesson(), lessonInfo.getSection(), teacherName);
                AttendanceApplication.removeLessonInfo(lessonInfo.getNumber());

                break;
            }
        }

        int value = ThreadLocalRandom.current().nextInt(100, 1000);
        while (AttendanceApplication.getLessonInfo(value) != null) {
            value = ThreadLocalRandom.current().nextInt(100, 1000);
        }

        LessonInfo lessonInfo = new LessonInfo(value, teacherName, sectionName, lessonName);
        AttendanceApplication.addLessonInfo(lessonInfo);

        Lesson lesson = new Lesson(lessonName, teacherName, sectionName);

        section.addLesson(lesson);
        AttendanceApplication.addLesson(sectionName, lesson);
        this.mySQLDatabase.createLesson(lesson);

        Map<String, String> response = new HashMap<>();
        response.put("lessonName", lessonName);
        response.put("sectionName", lessonInfo.getSection());
        response.put("lessonNumber", String.valueOf(value));

        startThread(lessonName, sectionName, teacherName);
        return response;
    }

    public boolean removeLesson(String lessonName, String sectionName, String teacherName) {
        Section section = AttendanceApplication.getSection(teacherName, sectionName);
        if (section == null)
            return false;
        Lesson lesson = AttendanceApplication.getLesson(sectionName, lessonName);
        if (lesson == null)
            return false;

        section.removeLesson(lessonName);
        AttendanceApplication.removeLesson(sectionName, lessonName);
        this.mySQLDatabase.deleteLesson(lessonName);

        for (Student student : lesson.getStudents().values())
            this.mySQLDatabase.removeStudent(student.getNumber(), lessonName, sectionName);

        return true;
    }

    public Map<String, String> startLesson(String lessonName, String sectionName, String teacherName) {
        Lesson lesson = AttendanceApplication.getLesson(sectionName, lessonName);
        if (lesson == null)
            return null;

        Section section = AttendanceApplication.getSection(teacherName, sectionName);
        if (section == null)
            return null;

        for (LessonInfo info : AttendanceApplication.lessonInfos.values()) {
            if (info.getTeacher().equals(teacherName)) {
                if (info.getLesson().equals(lessonName)) {
                    AttendanceApplication.removeLessonInfo(info.getNumber());

                    int value = ThreadLocalRandom.current().nextInt(100, 1000);
                    while (AttendanceApplication.getLessonInfo(value) != null) {
                        value = ThreadLocalRandom.current().nextInt(100, 1000);
                    }

                    info.setNumber(value);

                    Map<String, String> response = new HashMap<>();
                    response.put("lessonName", lessonName);
                    response.put("sectionName", sectionName);
                    response.put("lessonNumber", String.valueOf(value));

                    AttendanceApplication.addLessonInfo(info);
                    return response;
                }

                Lesson oldLesson = AttendanceApplication.getLesson(info.getSection(), info.getLesson());
                if (oldLesson != null && !oldLesson.isEnded()) {
                    oldLesson.setEnded(true);

                    section.addLesson(oldLesson);
                    AttendanceApplication.addLesson(sectionName, oldLesson);
                    AttendanceApplication.removeLessonInfo(info.getNumber());
                    break;
                }
            }
        }

        int value = ThreadLocalRandom.current().nextInt(100, 1000);
        while (AttendanceApplication.getLessonInfo(value) != null) {
            value = ThreadLocalRandom.current().nextInt(100, 1000);
        }

        LessonInfo lessonInfo = new LessonInfo(value, teacherName, sectionName, lessonName);
        AttendanceApplication.addLessonInfo(lessonInfo);

        lesson.setEnded(false);

        section.addLesson(lesson);
        AttendanceApplication.addLesson(sectionName, lesson);

        Map<String, String> response = new HashMap<>();
        response.put("lessonName", lessonName);
        response.put("sectionName", sectionName);
        response.put("lessonNumber", String.valueOf(value));

        startThread(lessonName, sectionName, teacherName);
        return response;
    }

    private void startThread(String lessonName, String sectionName, String teacherName) {
        new Thread(() -> {
            try {
                Thread.sleep(10 * 60000);
            } catch (InterruptedException e) {
                e.printStackTrace();
            }

            endLesson(lessonName, sectionName, teacherName);
        }).start();
    }

    public boolean endLesson(String lessonName, String sectionName, String teacherName) {
        Lesson lesson = AttendanceApplication.getLesson(sectionName, lessonName);
        if (lesson == null)
            return false;

        Section section = AttendanceApplication.getSection(teacherName, sectionName);
        if (section == null)
            return false;

        for (LessonInfo info : AttendanceApplication.lessonInfos.values()) {
            if (info.getTeacher().equals(teacherName) && info.getLesson().equals(lessonName) && info.getSection().equals(sectionName)) {
                AttendanceApplication.removeLessonInfo(info.getNumber());
                break;
            }
        }

        lesson.setEnded(true);

        AttendanceApplication.addLesson(sectionName, lesson);
        section.addLesson(lesson);

        return true;
    }
}
