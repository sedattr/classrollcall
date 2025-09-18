package me.sedattr.classrollcall.managers;

import lombok.Getter;

@Getter
public class Student {
    private final String name;
    private final long number;
    private final String section;
    private final String lesson;
    private final boolean manual;
    private final long attend;

    public Student(String name, long number, boolean manual, String section, String lesson, long attend) {
        this.name = name;
        this.number = number;
        this.manual = manual;
        this.section = section;
        this.lesson = lesson;
        this.attend = attend;
    }
}