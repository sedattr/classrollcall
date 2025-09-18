package me.sedattr.classrollcall.managers;

import lombok.Getter;
import lombok.Setter;

@Getter
public class LessonInfo {
    @Setter private int number;
    private final String teacher;
    private final String section;
    private final String lesson;

    public LessonInfo(int number, String teacher, String section, String lesson) {
        this.number = number;
        this.teacher = teacher;
        this.section = section;
        this.lesson = lesson;
    }
}