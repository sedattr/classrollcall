package me.sedattr.classrollcall.others;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
@CrossOrigin(origins = {"https://aguattendance.com", "https://www.aguattendance.com"}, allowCredentials = "true")
public class IndexHandler {
    @GetMapping("/student**")
    public String student() {
        return "forward:/html/student.html";
    }

    @GetMapping("/password**")
    public String password() {
        return "forward:/html/password.html";
    }

    @GetMapping("/login**")
    public String login() {
        return "forward:/html/login.html";
    }

    @GetMapping("/help**")
    public String help() {
        return "forward:/html/help.html";
    }

    @GetMapping("/admin**")
    public String admin() {
        return "forward:/html/admin.html";
    }

    @GetMapping("/teachers**")
    public String teachers() {
        return "forward:/html/teachers.html";
    }

    @GetMapping("/classes**")
    public String classes() {
        return "forward:/html/classes.html";
    }

    @GetMapping("/lessons**")
    public String lessons() {
        return "forward:/html/lessons.html";
    }

    @GetMapping("/dashboard**")
    public String dashboard() {
        return "forward:/html/dashboard.html";
    }

    @GetMapping("/lesson**")
    public String lesson() {
        return "forward:/html/lesson.html";
    }

    @GetMapping("/index**")
    public String index() {
        return "forward:/html/index.html";
    }

    @GetMapping("/")
    public String callback() {
        return "forward:/html/index.html";
    }
}