package me.sedattr.classrollcall.teachers;

import jakarta.servlet.http.HttpSession;
import me.sedattr.classrollcall.AttendanceApplication;
import org.json.JSONObject;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@RestController
@CrossOrigin(origins = {"https://aguattendance.com", "https://www.aguattendance.com"}, allowCredentials = "true")
public class TeacherController {
    private final TeacherHandler teacherHandler;

    @Autowired
    public TeacherController(TeacherHandler teacherHandler) {
        this.teacherHandler = teacherHandler;
    }

    @PostMapping("/login")
    public ResponseEntity<String> login(@RequestBody String text, HttpSession session) {
        JSONObject object = new JSONObject(text);

        String username = object.getString("username");
        String password = object.getString("password");

        boolean status = this.teacherHandler.login(session, username, password);
        return new ResponseEntity<>(status ? HttpStatus.OK : HttpStatus.BAD_REQUEST);
    }

    @PostMapping("/changePassword")
    public ResponseEntity<String> changePassword(@RequestBody String text, HttpSession session) {
        String username = this.teacherHandler.getLoggedUsername(session);
        if (username == null || username.isEmpty() || AttendanceApplication.getTeacher(username) == null)
            return new ResponseEntity<>(HttpStatus.BAD_REQUEST);

        JSONObject object = new JSONObject(text);

        String oldPassword = object.getString("oldPassword");
        String newPassword = object.getString("newPassword");

        boolean status = this.teacherHandler.changePassword(session, username, oldPassword, newPassword);
        return new ResponseEntity<>(status ? HttpStatus.OK : HttpStatus.BAD_REQUEST);
    }

    @PostMapping("/logout")
    public ResponseEntity<String> logout(HttpSession session) {
        boolean status = this.teacherHandler.logout(session);
        return new ResponseEntity<>(status ? HttpStatus.OK : HttpStatus.BAD_REQUEST);
    }

    @PostMapping("/createTeacher")
    public ResponseEntity<String> addTeacher(@RequestBody String text) {
        JSONObject object = new JSONObject(text);

        String username = object.getString("username");
        String password = object.getString("password");

        boolean status = this.teacherHandler.addTeacher(username, password);
        return new ResponseEntity<>(status ? HttpStatus.OK : HttpStatus.BAD_REQUEST);
    }

    @PostMapping("/deleteTeacher")
    public ResponseEntity<String> removeTeacher(@RequestBody String text) {
        JSONObject object = new JSONObject(text);

        String username = object.getString("username");

        boolean status = this.teacherHandler.removeTeacher(username);
        return new ResponseEntity<>(status ? HttpStatus.OK : HttpStatus.BAD_REQUEST);
    }

    @PostMapping("/isLogged")
    public ResponseEntity<Boolean> isLogged(HttpSession session) {
        boolean status = this.teacherHandler.isLogged(session);
        return new ResponseEntity<>(status ? HttpStatus.OK : HttpStatus.UNAUTHORIZED);
    }
}
