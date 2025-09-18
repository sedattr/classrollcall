package me.sedattr.classrollcall.admins;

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

import java.util.Set;

@RestController
@CrossOrigin(origins = {"https://aguattendance.com", "https://www.aguattendance.com"}, allowCredentials = "true")
public class AdminController {
    private final AdminHandler adminHandler;

    @Autowired
    public AdminController(AdminHandler adminHandler) {
        this.adminHandler = adminHandler;
    }

    @PostMapping("/adminLogin")
    public ResponseEntity<String> login(@RequestBody String text, HttpSession session) {
        JSONObject object = new JSONObject(text);

        String username = object.getString("username");
        String password = object.getString("password");

        boolean status = this.adminHandler.login(session, username, password);
        return new ResponseEntity<>(status ? HttpStatus.OK : HttpStatus.BAD_REQUEST);
    }

    @PostMapping("/getTeachers")
    public ResponseEntity<Set<String>> getTeachers(HttpSession session) {
        if (!this.adminHandler.isAdmin(session))
            return new ResponseEntity<>(HttpStatus.UNAUTHORIZED);

        return ResponseEntity.ok(AttendanceApplication.teachers.keySet());
    }

    @PostMapping("/adminLogout")
    public ResponseEntity<String> logout(HttpSession session) {
        boolean status = this.adminHandler.logout(session);
        return new ResponseEntity<>(status ? HttpStatus.OK : HttpStatus.BAD_REQUEST);
    }

    @PostMapping("/isAdmin")
    public ResponseEntity<Boolean> isAdmin(HttpSession session) {
        boolean status = this.adminHandler.isAdmin(session);
        return new ResponseEntity<>(status ? HttpStatus.OK : HttpStatus.UNAUTHORIZED);
    }
}