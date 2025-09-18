package me.sedattr.classrollcall.sections;

import jakarta.servlet.http.HttpSession;
import me.sedattr.classrollcall.AttendanceApplication;
import me.sedattr.classrollcall.teachers.TeacherHandler;
import me.sedattr.classrollcall.managers.Section;
import org.json.JSONArray;
import org.json.JSONObject;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;
import java.util.Set;

@RestController
@CrossOrigin(origins = {"https://aguattendance.com", "https://www.aguattendance.com"}, allowCredentials = "true")
public class SectionController {
    private final TeacherHandler teacherHandler;
    private final SectionHandler sectionHandler;

    public SectionController(TeacherHandler teacherHandler, SectionHandler sectionHandler) {
        this.teacherHandler = teacherHandler;
        this.sectionHandler = sectionHandler;
    }

    @PostMapping("/addStudent")
    public ResponseEntity<String> addStudent(@RequestBody String text, HttpSession session) {
        String teacher = this.teacherHandler.getLoggedUsername(session);
        if (teacher == null || teacher.isEmpty() || AttendanceApplication.getTeacher(teacher) == null)
            return new ResponseEntity<>(HttpStatus.UNAUTHORIZED);

        JSONObject object = new JSONObject(text);

        JSONArray student = object.getJSONArray("student");
        String section = object.getString("section");

        boolean status = this.sectionHandler.addStudent(student, section, teacher);
        return new ResponseEntity<>(status ? HttpStatus.OK : HttpStatus.BAD_REQUEST);
    }

    @PostMapping("/getSections")
    public ResponseEntity<Set<String>> getClasses(HttpSession session) {
        String teacher = this.teacherHandler.getLoggedUsername(session);
        if (teacher == null || teacher.isEmpty() || AttendanceApplication.getTeacher(teacher) == null)
            return new ResponseEntity<>(HttpStatus.UNAUTHORIZED);

        Map<String, Section> sections = this.teacherHandler.getSections(teacher);
        return ResponseEntity.ok(sections.keySet());
    }

    @PostMapping("/createSection")
    public ResponseEntity<String> addClass(@RequestBody String text, HttpSession session) {
        String teacher = this.teacherHandler.getLoggedUsername(session);
        if (teacher == null || teacher.isEmpty() || AttendanceApplication.getTeacher(teacher) == null)
            return new ResponseEntity<>(HttpStatus.UNAUTHORIZED);

        JSONObject object = new JSONObject(text);
        String section = object.getString("section");

        boolean status = this.sectionHandler.addSection(section, teacher);
        return new ResponseEntity<>(status ? HttpStatus.OK : HttpStatus.BAD_REQUEST);
    }

    @PostMapping("/removeStudent")
    public ResponseEntity<HttpStatus> removeStudent(@RequestBody String text, HttpSession session) {
        String teacher = this.teacherHandler.getLoggedUsername(session);
        if (teacher == null || teacher.isEmpty() || AttendanceApplication.getTeacher(teacher) == null)
            return new ResponseEntity<>(HttpStatus.UNAUTHORIZED);

        JSONObject object = new JSONObject(text);
        String student = object.getString("student").toUpperCase(AttendanceApplication.turkish).replace(" - ", "|");
        String section = object.getString("section");

        boolean status = this.sectionHandler.removeStudent(student, section, teacher);
        return new ResponseEntity<>(status ? HttpStatus.OK : HttpStatus.BAD_REQUEST);
    }

    @PostMapping("/deleteSection")
    public ResponseEntity<HttpStatus> removeClass(@RequestBody String text, HttpSession session) {
        String teacher = this.teacherHandler.getLoggedUsername(session);
        if (teacher == null || teacher.isEmpty() || AttendanceApplication.getTeacher(teacher) == null)
            return new ResponseEntity<>(HttpStatus.UNAUTHORIZED);

        JSONObject object = new JSONObject(text);
        String section = object.getString("section");

        boolean status = this.sectionHandler.removeSection(section, teacher);
        return new ResponseEntity<>(status ? HttpStatus.OK : HttpStatus.BAD_REQUEST);
    }

    @PostMapping("/getStudents")
    public ResponseEntity<Set<String>> getStudents(@RequestBody String text, HttpSession session) {
        String teacher = this.teacherHandler.getLoggedUsername(session);
        if (teacher == null || teacher.isEmpty() || AttendanceApplication.getTeacher(teacher) == null)
            return new ResponseEntity<>(HttpStatus.UNAUTHORIZED);

        JSONObject object = new JSONObject(text);
        String section = object.getString("section");

        Set<String> students = this.sectionHandler.getStudents(section, teacher);
        return ResponseEntity.ok(students);
    }
}
