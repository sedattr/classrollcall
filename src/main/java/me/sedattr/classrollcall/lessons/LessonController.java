package me.sedattr.classrollcall.lessons;

import jakarta.servlet.http.HttpSession;
import me.sedattr.classrollcall.AttendanceApplication;
import me.sedattr.classrollcall.managers.LessonInfo;
import me.sedattr.classrollcall.managers.Section;
import me.sedattr.classrollcall.sections.SectionHandler;
import me.sedattr.classrollcall.teachers.TeacherHandler;
import me.sedattr.classrollcall.managers.Lesson;
import org.json.JSONObject;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Collectors;

@RestController
@CrossOrigin(origins = {"https://aguattendance.com", "https://www.aguattendance.com"}, allowCredentials = "true")
public class LessonController {
    private final LessonHandler lessonHandler;
    private final TeacherHandler teacherHandler;
    private final SectionHandler sectionHandler;

    @Autowired
    public LessonController(LessonHandler lesson, TeacherHandler teacherHandler, SectionHandler sectionHandler) {
        this.lessonHandler = lesson;
        this.teacherHandler = teacherHandler;
        this.sectionHandler = sectionHandler;
    }

    @PostMapping("/addError")
    public void addError(@RequestBody String text) {
        CompletableFuture.runAsync(() -> {
            try {
                JSONObject object = new JSONObject(text);

                String teacherName = object.getString("teacher");
                String sectionName = object.getString("section");
                String lessonName = object.getString("lesson");

                long id = object.getLong("id");
                String error = object.getString("error");

                LocalDate today = LocalDate.now();
                DateTimeFormatter formatter = DateTimeFormatter.ofPattern("dd/MM/yyyy");
                String formattedDate = today.format(formatter);
                System.out.println("Student ID (" + id + ") attend error for " + lessonName + " (" + formattedDate + "): " + error);

                CompletableFuture<LessonInfo> lessonInfoFuture = CompletableFuture.supplyAsync(() ->
                        AttendanceApplication.getLessonInfo(teacherName, sectionName, lessonName)
                );

                CompletableFuture<Section> sectionFuture = CompletableFuture.supplyAsync(() ->
                        AttendanceApplication.getSection(teacherName, sectionName)
                );

                CompletableFuture<Lesson> lessonFuture = CompletableFuture.supplyAsync(() ->
                        AttendanceApplication.getLesson(sectionName, lessonName)
                );

                CompletableFuture.allOf(lessonInfoFuture, sectionFuture, lessonFuture).thenRunAsync(() -> {
                    try {
                        LessonInfo lessonInfo = lessonInfoFuture.join();
                        Section section = sectionFuture.join();
                        Lesson lesson = lessonFuture.join();

                        if (lessonInfo == null || section == null || lesson == null)
                            return;

                        Set<String> students = section.getStudents();
                        if (!students.isEmpty()) {
                            String fullName = "";

                            for (String student : students) {
                                long studentNumber = this.lessonHandler.getStudentNumber(student, false);
                                if (id > 0 && id == studentNumber) {
                                    fullName = student;
                                    break;
                                }
                            }

                            if (!fullName.isEmpty() && lesson.getStudents().containsKey(fullName.toUpperCase(AttendanceApplication.turkish)))
                                return;
                        }

                        lesson.addError(id, error);
                    } catch (Exception e) {
                        System.out.println("Error while processing: " + e.getMessage());
                    }
                }).exceptionally(ex -> {
                    System.out.println("Error while adding error: " + ex);
                    return null;
                });

            } catch (Exception e) {
                System.out.println("Error while adding error: (" + text + ") " + e.getMessage());
            }
        });
    }


    @PostMapping("/getLessonInfo")
    public ResponseEntity<Map<String, String>> getLessonInfo(@RequestBody String text) {
        try {
            JSONObject object = new JSONObject(text);
            int number = object.getInt("number");

            LessonInfo lessonInfo = AttendanceApplication.getLessonInfo(number);
            if (lessonInfo == null)
                return new ResponseEntity<>(HttpStatus.NOT_FOUND);

            Map<String, String> map = new HashMap<>();
            map.put("teacher", lessonInfo.getTeacher());
            map.put("section", lessonInfo.getSection());
            map.put("lesson", lessonInfo.getLesson());

            return new ResponseEntity<>(map, HttpStatus.OK);
        } catch(Exception e) {
            System.out.println("Error while attending: (" + text + ") " + e.getMessage());
            return new ResponseEntity<>(HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    @PostMapping("/attend")
    public CompletableFuture<ResponseEntity<String>> attend(@RequestBody String text, HttpSession session) {
        return CompletableFuture.supplyAsync(() -> {
            try {
                JSONObject object = new JSONObject(text);

                long id = Long.parseLong(object.getString("id"));

                String teacherName = object.getString("teacher");
                String sectionName = object.getString("section");
                String lessonName = object.getString("lesson");

                double latitude = object.getDouble("latitude");
                double longitude = object.getDouble("longitude");

                ResponseEntity<String> status = this.lessonHandler.attend(session, teacherName, sectionName, lessonName, id, latitude, longitude);

                LocalDate today = LocalDate.now();
                DateTimeFormatter formatter = DateTimeFormatter.ofPattern("dd/MM/yyyy");
                String formattedDate = today.format(formatter);

                System.out.println("Student ID (" + id + ") attend result for lesson " + lessonName + " (" + formattedDate + "):" + status.getBody());

                return status;
            } catch(Exception e) {
                System.out.println("Error while attending: (" + text + ") " + e.getMessage());
                return ResponseEntity.status(HttpStatus.BAD_REQUEST).body("An error occurred!");
            }
        });
    }

    @PostMapping("/startLesson")
    public ResponseEntity<Map<String, String>> startLesson(@RequestBody String text, HttpSession session) {
        String teacher = this.teacherHandler.getLoggedUsername(session);
        if (teacher == null || teacher.isEmpty() || AttendanceApplication.getTeacher(teacher) == null)
            return new ResponseEntity<>(HttpStatus.UNAUTHORIZED);

        JSONObject object = new JSONObject(text);
        String lesson = object.getString("lesson");
        String section = object.getString("section");

        Map<String, String> status = this.lessonHandler.startLesson(lesson, section, teacher);
        return ResponseEntity.ok(status);
    }

    @PostMapping("/getStartedLesson")
    public ResponseEntity<Map<String, String>> getStartedLesson(HttpSession session) {
        String teacher = this.teacherHandler.getLoggedUsername(session);
        if (teacher == null || teacher.isEmpty() || AttendanceApplication.getTeacher(teacher) == null)
            return new ResponseEntity<>(HttpStatus.UNAUTHORIZED);

        Map<String, String> status = this.lessonHandler.getStartedLesson(teacher);
        if (status == null)
            return ResponseEntity.badRequest().body(null);

        return ResponseEntity.ok(status);
    }

    @PostMapping("/isLessonEnded")
    public ResponseEntity<String> isLessonEnded(@RequestBody String text, HttpSession session) {
        if (!this.teacherHandler.isLogged(session))
            return new ResponseEntity<>(HttpStatus.UNAUTHORIZED);

        JSONObject object = new JSONObject(text);
        String lesson = object.getString("lesson");
        String section = object.getString("section");

        boolean status = this.lessonHandler.isEnded(lesson, section);
        return new ResponseEntity<>(status ? HttpStatus.OK : HttpStatus.BAD_REQUEST);
    }

    @PostMapping("/endLesson")
    public ResponseEntity<String> endLesson(@RequestBody String text, HttpSession session) {
        String teacher = this.teacherHandler.getLoggedUsername(session);
        if (teacher == null || teacher.isEmpty() || AttendanceApplication.getTeacher(teacher) == null)
            return new ResponseEntity<>(HttpStatus.UNAUTHORIZED);

        JSONObject object = new JSONObject(text);
        String lesson = object.getString("lesson");
        String section = object.getString("section");

        boolean status = this.lessonHandler.endLesson(lesson, section, teacher);
        return new ResponseEntity<>(status ? HttpStatus.OK : HttpStatus.BAD_REQUEST);
    }

    @PostMapping("/createLesson")
    public ResponseEntity<Map<String, String>> addLesson(@RequestBody String text, HttpSession session) {
        String teacher = this.teacherHandler.getLoggedUsername(session);
        if (teacher == null || teacher.isEmpty() || AttendanceApplication.getTeacher(teacher) == null)
            return new ResponseEntity<>(HttpStatus.UNAUTHORIZED);

        JSONObject object = new JSONObject(text);
        String section = object.getString("section");

        Map<String, String> status = this.lessonHandler.addLesson(section, teacher);
        return ResponseEntity.ok(status);
    }

    @PostMapping("/deleteLesson")
    public ResponseEntity<String> removeLesson(@RequestBody String text, HttpSession session) {
        String teacher = this.teacherHandler.getLoggedUsername(session);
        if (teacher == null || teacher.isEmpty() || AttendanceApplication.getTeacher(teacher) == null)
            return new ResponseEntity<>(HttpStatus.UNAUTHORIZED);

        JSONObject object = new JSONObject(text);
        String lesson = object.getString("lesson");
        String section = object.getString("section");

        boolean status = this.lessonHandler.removeLesson(lesson, section, teacher);
        return new ResponseEntity<>(status ? HttpStatus.OK : HttpStatus.BAD_REQUEST);
    }

    @PostMapping("/getLessons")
    public CompletableFuture<ResponseEntity<Map<String, Long>>> getLessons(@RequestBody String text, HttpSession session) {
        return CompletableFuture.supplyAsync(() -> {
            String teacher = this.teacherHandler.getLoggedUsername(session);
            if (teacher == null || teacher.isEmpty() || AttendanceApplication.getTeacher(teacher) == null)
                return new ResponseEntity<>(HttpStatus.UNAUTHORIZED);

            JSONObject object = new JSONObject(text);
            String section = object.getString("section");

            Map<String, Lesson> lessons = this.sectionHandler.getLessons(section, teacher);

            Map<String, Long> newLessons = new HashMap<>();
            for (Lesson lesson : lessons.values())
                newLessons.put(lesson.getName(), lesson.getCreate());

            Map<String, Long> sortedLessons = newLessons.entrySet()
                    .stream()
                    .sorted(Map.Entry.comparingByValue())
                    .collect(Collectors.toMap(
                            Map.Entry::getKey,
                            Map.Entry::getValue,
                            (e1, e2) -> e1,
                            LinkedHashMap::new
                    )).reversed();

            return ResponseEntity.ok(sortedLessons);
        });
    }

    @PostMapping("/addManualAttendance")
    public ResponseEntity<String> addManualAttendance(@RequestBody String text, HttpSession session) {
        if (!this.teacherHandler.isLogged(session))
            return new ResponseEntity<>(HttpStatus.UNAUTHORIZED);

        JSONObject json = new JSONObject(text);
        String lessonName = json.getString("lesson");
        String sectionName = json.getString("section");
        String studentName = json.getString("student").toUpperCase(AttendanceApplication.turkish).replace(" - ", "|");

        Lesson lesson = this.lessonHandler.getLesson(lessonName, sectionName);
        if (lesson == null)
            return new ResponseEntity<>(HttpStatus.NOT_FOUND);

        boolean status = this.lessonHandler.addAttendance(studentName, lesson, sectionName, true);
        if (!status)
            return new ResponseEntity<>(HttpStatus.BAD_REQUEST);

        return new ResponseEntity<>(HttpStatus.OK);
    }

    @PostMapping("/removeManualAttendance")
    public ResponseEntity<String> removeManualAttendance(@RequestBody String text, HttpSession session) {
        if (!this.teacherHandler.isLogged(session))
            return new ResponseEntity<>(HttpStatus.UNAUTHORIZED);

        JSONObject json = new JSONObject(text);
        String lessonName = json.getString("lesson");
        String sectionName = json.getString("section");
        String studentName = json.getString("student").toUpperCase(AttendanceApplication.turkish).replace(" - ", "|");

        Lesson lesson = this.lessonHandler.getLesson(lessonName, sectionName);
        if (lesson == null)
            return new ResponseEntity<>(HttpStatus.NOT_FOUND);

        this.lessonHandler.removeAttendance(studentName, lesson, sectionName);
        return new ResponseEntity<>(HttpStatus.OK);
    }

    @PostMapping("/getAttendance")
    public CompletableFuture<ResponseEntity<String>> getAttendance(@RequestBody String text, HttpSession session) {
        return CompletableFuture.supplyAsync(() -> {
            if (!this.teacherHandler.isLogged(session)) {
                return new ResponseEntity<>(HttpStatus.UNAUTHORIZED);
            }

            JSONObject json = new JSONObject(text);
            String lessonName = json.getString("lesson");
            String sectionName = json.getString("section");

            Lesson lesson = this.lessonHandler.getLesson(lessonName, sectionName);
            if (lesson == null) {
                return new ResponseEntity<>(HttpStatus.NOT_FOUND);
            }

            List<JSONObject> objects = new ArrayList<>();
            lesson.getStudents().values().forEach(student -> {
                JSONObject object = new JSONObject();
                object.put("name", student.getName() + " - " + student.getNumber());
                object.put("manual", student.isManual());
                object.put("date", student.getAttend());

                objects.add(object);
            });

            String jsonString = objects.toString();
            return ResponseEntity.ok(jsonString);
        });
    }

    @PostMapping("/getErrors")
    public ResponseEntity<String> getErrors(@RequestBody String text, HttpSession session) {
        if (!this.teacherHandler.isLogged(session))
            return new ResponseEntity<>(HttpStatus.UNAUTHORIZED);

        JSONObject json = new JSONObject(text);
        String lessonName = json.getString("lesson");
        String sectionName = json.getString("section");

        Lesson lesson = this.lessonHandler.getLesson(lessonName, sectionName);
        if (lesson == null)
            return new ResponseEntity<>(HttpStatus.NOT_FOUND);

        List<JSONObject> objects = new ArrayList<>();

        lesson.getErrors().forEach((key, value) -> {
            JSONObject object = new JSONObject();
            object.put("id", key);
            object.put("message", value);

            objects.add(object);
        });

        String jsonString = objects.toString();
        return ResponseEntity.ok(jsonString);
    }
}
