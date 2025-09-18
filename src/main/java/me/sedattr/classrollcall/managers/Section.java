package me.sedattr.classrollcall.managers;

import lombok.Getter;
import lombok.Setter;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

@Getter
@Setter
public class Section {
    private final String name;
    private final String teacher; // SHA 256

    private Map<String, Lesson> lessons = new HashMap<>();
    private Set<String> students = new HashSet<>();

    public Section(String name, String teacher) {
        this.name = name;
        this.teacher = teacher;
    }

    public Section(String name, String teacher, Set<String> students) {
        this.name = name;
        this.teacher = teacher;
        this.students = students;
    }

    public void removeStudent(String student) {
        this.students.remove(student);
    }

    public void addLesson(Lesson lesson) {
        this.lessons.put(lesson.getName(), lesson);
    }

    public void removeLesson(String name) {
        this.lessons.remove(name);
    }
}