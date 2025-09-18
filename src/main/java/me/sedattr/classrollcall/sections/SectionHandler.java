package me.sedattr.classrollcall.sections;

import me.sedattr.classrollcall.AttendanceApplication;
import me.sedattr.classrollcall.lessons.LessonHandler;
import me.sedattr.classrollcall.managers.Student;
import me.sedattr.classrollcall.others.MySQLDatabase;
import me.sedattr.classrollcall.managers.Lesson;
import me.sedattr.classrollcall.managers.Section;
import me.sedattr.classrollcall.managers.Teacher;
import org.json.JSONArray;
import org.springframework.stereotype.Service;

import java.util.*;

@Service
public class SectionHandler {
    private final MySQLDatabase mySQLDatabase;
    private final LessonHandler lessonHandler;

    public SectionHandler(MySQLDatabase mySQLDatabase, LessonHandler lessonHandler) {
        this.mySQLDatabase = mySQLDatabase;
        this.lessonHandler = lessonHandler;
    }

    public Map<String, Lesson> getLessons(String sectionName, String teacherName) {
        Section section = AttendanceApplication.getSection(teacherName, sectionName);
        if (section == null)
            return new HashMap<>();

        return section.getLessons();
    }

    public Set<String> getStudents(String sectionName, String teacherName) {
        Section section = AttendanceApplication.getSection(teacherName, sectionName);
        if (section == null)
            return new HashSet<>();

        Set<String> newStudents = new HashSet<>();
        for (String student : section.getStudents())
            newStudents.add(student.replace("|", " - "));

        return newStudents;
    }

    public boolean addStudent(JSONArray students, String sectionName, String teacherName) {
        if (students == null || students.isEmpty())
            return false;
        Section section = AttendanceApplication.getSection(teacherName, sectionName);
        if (section == null)
            return false;

        Set<String> studentList = section.getStudents();
        for (int i = 0; i < students.length(); i++) {
            String student = students.getString(i).toUpperCase(AttendanceApplication.turkish);
            String cleanedName = student.trim().replaceAll("\\s+", " ");
            if (studentList.contains(cleanedName))
                continue;

            String name = this.lessonHandler.getStudentName(cleanedName, true);
            long number = this.lessonHandler.getStudentNumber(cleanedName, true);

            if (name.isEmpty() || number <= 0)
                continue;

            studentList.add(name + "|" + number);
        }

        section.setStudents(studentList);
        this.mySQLDatabase.updateSection(section);

        return true;
    }

    public boolean removeStudent(String studentName, String sectionName, String teacherName) {
        Section section = AttendanceApplication.getSection(teacherName, sectionName);
        if (section == null)
            return false;

        Set<String> students = section.getStudents();
        if (!students.contains(studentName))
            return false;

        section.removeStudent(studentName);
        this.mySQLDatabase.updateSection(section);

        return true;
    }

    public boolean addSection(String sectionName, String teacherName) {
        Teacher teacher = AttendanceApplication.getTeacher(teacherName);
        if (teacher == null)
            return false;
        if (AttendanceApplication.getSection(teacherName, sectionName) != null)
            return false;

        Section section = new Section(sectionName, teacherName);

        teacher.addSection(section);
        AttendanceApplication.addSection(teacherName, section);
        this.mySQLDatabase.addSection(section);

        return true;
    }

    public boolean removeSection(String sectionName, String teacherName) {
        Teacher teacher = AttendanceApplication.getTeacher(teacherName);
        if (teacher == null)
            return false;

        Section section = AttendanceApplication.getSection(teacherName, sectionName);
        if (section == null)
            return false;

        for (Lesson lesson : section.getLessons().values()) {
            AttendanceApplication.removeLesson(sectionName, lesson.getName());
            this.mySQLDatabase.deleteLesson(lesson.getName());

            for (Student student : lesson.getStudents().values())
                this.mySQLDatabase.removeStudent(student.getNumber(), lesson.getName(), sectionName);
        }

        teacher.removeSection(sectionName);

        AttendanceApplication.removeSection(teacherName, sectionName);
        this.mySQLDatabase.removeSection(sectionName);

        return true;
    }
}
