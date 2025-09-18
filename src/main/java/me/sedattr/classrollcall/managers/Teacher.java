package me.sedattr.classrollcall.managers;

import lombok.Getter;
import lombok.Setter;

import java.util.HashMap;
import java.util.Map;

@Getter
@Setter
public class Teacher {
    private final String username;
    private String password; // SHA 256

    private Map<String, Section> sections = new HashMap<>();

    public Teacher(String username, String password) {
        this.username = username;
        this.password = password;
    }

    public void addSection(Section section) {
        this.sections.put(section.getName(), section);
    }

    public void removeSection(String name) {
        this.sections.remove(name);
    }
}