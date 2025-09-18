package me.sedattr.classrollcall.others;

import org.springframework.boot.web.servlet.error.ErrorController;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.RequestMapping;

@Controller
@CrossOrigin(origins = {"https://aguattendance.com", "https://www.aguattendance.com"}, allowCredentials = "true")
public class ErrorHandler implements ErrorController {
    private static final String ERROR_PATH = "/error";

    @RequestMapping(ERROR_PATH)
    public String handleError() {
        return "forward:/html/index.html";
    }
}