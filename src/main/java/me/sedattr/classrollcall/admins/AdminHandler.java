package me.sedattr.classrollcall.admins;

import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Service;

@Service
public class AdminHandler {
    private final String USERNAME = "admin_name";
    private final String PASSWORD = "admin_password";

    public boolean isAdmin(HttpSession session) {
        Object logged = session.getAttribute("adminLogged");
        return logged != null;
    }

    public boolean login(HttpSession session, String username, String password) {
        if (isLogged(session))
            return false;

        if (!username.equals(this.USERNAME))
            return false;

        if (!this.PASSWORD.equals(password))
            return false;

        session.setAttribute("adminLogged", username);
        session.setMaxInactiveInterval(30 * 60);
        return true;
    }

    public boolean logout(HttpSession session) {
        if (!isLogged(session))
            return false;

        session.removeAttribute("adminLogged");
        return true;
    }

    public boolean isLogged(HttpSession session) {
        Object attribute = session.getAttribute("adminLogged");
        return attribute != null;
    }
}
