package me.sedattr.classrollcall;

import me.sedattr.classrollcall.lessons.LessonHandler;
import me.sedattr.classrollcall.others.MySQLDatabase;
import me.sedattr.classrollcall.sections.SectionHandler;
import me.sedattr.classrollcall.teachers.TeacherHandler;
import me.sedattr.classrollcall.managers.*;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

@SpringBootApplication
public class AttendanceApplication {
	public static Map<String, Section> sections = new HashMap<>();
	public static Map<String, Lesson> lessons = new HashMap<>();

	public static Map<String, Teacher> teachers = new HashMap<>();
	public static Map<String, Student> students = new HashMap<>();
	public static Map<Integer, LessonInfo> lessonInfos = new HashMap<>();
	public static Locale turkish = Locale.of("tr", "TR");

	public static Teacher getTeacher(String teacher) {
		return teachers.get(teacher);
	}

	public static LessonInfo getLessonInfo(int number) {
		return lessonInfos.get(number);
	}

	public static LessonInfo getLessonInfo(String teacher, String section, String lesson) {
		return lessonInfos.values().stream().filter(a -> a.getLesson().equals(lesson) && a.getSection().equals(section) && a.getTeacher().equals(teacher)).findFirst().orElse(null);
	}

	public static Section getSection(String teacher, String section) {
		return sections.get(teacher + "_" + section);
	}

	public static Lesson getLesson(String section, String lesson) {
		return lessons.get(section + "_" + lesson);
	}

	public static void addTeacher(Teacher teacher) {
		teachers.put(teacher.getUsername(), teacher);
	}

	public static void addLessonInfo(LessonInfo lessonInfo) {
		lessonInfos.put(lessonInfo.getNumber(), lessonInfo);
	}

	public static void removeLessonInfo(int number) {
		lessonInfos.remove(number);
	}

	public static void addLesson(String section, Lesson lesson) {
		lessons.put(section + "_" + lesson.getName(), lesson);
	}

	public static void addSection(String teacher, Section section) {
		sections.put(teacher + "_" + section.getName(), section);
	}

	public static void removeLesson(String section, String lesson) {
		lessons.remove(section + "_" + lesson);
	}

	public static void removeSection(String teacher, String section) {
		sections.remove(teacher + "_" + section);
	}

	public static void removeTeacher(String teacher) {
		teachers.remove(teacher);
	}

	public static void main(String[] args) {
		SpringApplication.run(AttendanceApplication.class, args);
	}

	@Bean
	public MySQLDatabase mySQLDatabase() {
		return new MySQLDatabase();
	}

	@Bean
	public LessonHandler lessonHandler(MySQLDatabase database) {
		return new LessonHandler(database);
	}

	@Bean
	public TeacherHandler teacherHandler(MySQLDatabase database) {
		return new TeacherHandler(database);
	}

	@Bean
	public SectionHandler sectionHandler(MySQLDatabase database, LessonHandler lessonHandler) {
		return new SectionHandler(database, lessonHandler);
	}


}