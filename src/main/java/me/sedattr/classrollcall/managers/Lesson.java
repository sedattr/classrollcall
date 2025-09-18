package me.sedattr.classrollcall.managers;

import lombok.Getter;
import lombok.Setter;
import me.sedattr.classrollcall.AttendanceApplication;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import java.time.ZonedDateTime;
import java.util.HashMap;
import java.util.Map;

@Getter
@Setter
public class Lesson {
    private String name;

    private String teacher;
    private String section;
    private long create;

    private Map<Long, String> errors = new HashMap<>();
    private Map<String, Student> students = new HashMap<>();
    private boolean ended;

    public Lesson(String name, String teacher, String section) {
        this.name = name;
        this.teacher = teacher;
        this.section = section;
        this.create = ZonedDateTime.now().toEpochSecond();
        this.ended = false;
    }

    public Lesson(String name, String teacher, String section, long create) {
        this.name = name;
        this.teacher = teacher;
        this.section = section;
        this.create = create;
        this.ended = true;
    }

    public void removeStudent(String student) {
        this.students.remove(student.toUpperCase(AttendanceApplication.turkish));
    }

    public void addStudent(Student student) {
        this.students.put(student.getName() + "|" + student.getNumber(), student);
    }

    public void removeError(long number) {
        this.errors.remove(number);
    }

    public void addError(long number, String error) {
        this.errors.merge(number, error, (existingErrors, newError) -> {
            if (existingErrors.contains(newError))
                return existingErrors;

            return existingErrors + " | " + newError;
        });
    }
}