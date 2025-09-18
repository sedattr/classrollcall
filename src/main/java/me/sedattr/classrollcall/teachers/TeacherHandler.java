package me.sedattr.classrollcall.teachers;

import jakarta.servlet.http.HttpSession;
import me.sedattr.classrollcall.AttendanceApplication;
import me.sedattr.classrollcall.others.MySQLDatabase;
import me.sedattr.classrollcall.managers.Section;
import me.sedattr.classrollcall.managers.Teacher;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Base64;
import java.util.HashMap;
import java.util.Map;

@Service
public class TeacherHandler {

    private final MySQLDatabase mySQLDatabase;

    public TeacherHandler(MySQLDatabase mySQLDatabase) {
        this.mySQLDatabase = mySQLDatabase;
    }

    public boolean changePassword(HttpSession session, String username, String oldPassword, String newPassword) {
        if (!isLogged(session))
            return false;

        Teacher teacher = AttendanceApplication.getTeacher(username);
        if (teacher == null)
            return false;

        String hashedOldPassword = hashWith256(oldPassword);
        if (hashedOldPassword == null || hashedOldPassword.isEmpty())
            return false;

        if (!teacher.getPassword().equals(hashedOldPassword))
            return false;

        String hashedNewPassword = hashWith256(newPassword);
        if (hashedNewPassword == null || hashedNewPassword.isEmpty())
            return false;

        teacher.setPassword(hashedNewPassword);
        this.mySQLDatabase.changePassword(username, hashedNewPassword);

        return true;
    }

    public boolean login(HttpSession session, String username, String password) {
        if (isLogged(session))
            return false;

        Teacher teacher = AttendanceApplication.getTeacher(username);
        if (teacher == null)
            return false;

        String hashed = hashWith256(password);
        if (hashed == null || hashed.isEmpty())
            return false;

        if (!teacher.getPassword().equals(hashed))
            return false;

        session.setAttribute("logged", username);
        session.setMaxInactiveInterval(30 * 60);
        return true;
    }

    public String hashWith256(String textToHash) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] byteOfTextToHash = textToHash.getBytes(StandardCharsets.UTF_8);
            byte[] hashedByteArray = digest.digest(byteOfTextToHash);

            return Base64.getEncoder().encodeToString(hashedByteArray);
        } catch (NoSuchAlgorithmException e) {
            return textToHash;
        }
    }

    public Map<String, Section> getSections(String teacherName) {
        Teacher teacher = AttendanceApplication.getTeacher(teacherName);
        if (teacher == null)
            return new HashMap<>();

        return teacher.getSections();
    }

    public boolean addTeacher(String teacherName, String password) {
        if (AttendanceApplication.getTeacher(teacherName) != null)
            return false;

        String hashed = hashWith256(password);

        Teacher teacher = new Teacher(teacherName, hashed);
        AttendanceApplication.addTeacher(teacher);
        this.mySQLDatabase.addTeacher(teacher);

        return true;
    }

    public boolean removeTeacher(String teacherName) {
        if (AttendanceApplication.getTeacher(teacherName) == null)
            return false;

        AttendanceApplication.removeTeacher(teacherName);
        this.mySQLDatabase.removeTeacher(teacherName);

        return true;
    }

    public boolean logout(HttpSession session) {
        if (!isLogged(session))
            return false;

        session.removeAttribute("logged");
        return true;
    }

    public boolean isLogged(HttpSession session) {
        String username = getLoggedUsername(session);
        return username != null && !username.isEmpty() && AttendanceApplication.getTeacher(username) != null;
    }

    public String getLoggedUsername(HttpSession session) {
        if (session == null)
            return null;

        Object logged = session.getAttribute("logged");
        return (logged != null) ? logged.toString() : null;
    }
}
