package com.trackademic.app.data;

import com.trackademic.app.model.Course;
import com.trackademic.app.model.CourseStatus;
import com.trackademic.app.model.Term;
import com.trackademic.app.model.User;

/** Creates a demo student with sample courses the first time the app runs. */
public final class DemoSeeder {
    public static final String EMAIL = "demo@trackademic.ph";
    public static final String PASSWORD = "demo1234";

    private DemoSeeder() { }

    public static void seedIfNeeded(UserRepository users, CourseRepository courses) {
        if (users.emailTaken(EMAIL)) return;
        try {
            User u = users.register("Demo Student", EMAIL, PASSWORD, PASSWORD);
            users.updateAvatar(u.getId(), "kitty");
            // 1st Year, 1st Sem
            add(courses, u, "MATH 101 CALCULUS 1", 1.75, Term.code(1, 1));
            add(courses, u, "CS 111 INTRO TO PROGRAMMING", 1.50, Term.code(1, 1));
            add(courses, u, "ENG 102 PURPOSIVE COMMUNICATION", 2.00, Term.code(1, 1));
            // 1st Year, 2nd Sem
            add(courses, u, "MATH 102 CALCULUS 2", 1.50, Term.code(1, 2));
            add(courses, u, "PSYC 101 UNDERSTANDING THE SELF", 1.75, Term.code(1, 2));
            add(courses, u, "HIST 101 PHILIPPINE HISTORY", 1.25, Term.code(1, 2));
            // 2nd Year, 1st Sem
            add(courses, u, "CS 211 DATA STRUCTURES", 1.25, Term.code(2, 1));
            add(courses, u, "CS 212 DISCRETE MATH", 1.25, Term.code(2, 1));
            add(courses, u, "STAT 201 PROBABILITY", 1.50, Term.code(2, 1));
            long day = 24L * 60 * 60 * 1000, now = System.currentTimeMillis();
            long a = courses.add(new Course(0, u.getId(), "SOC SCI 101 SOCIETY AND CULTURE", 3, 2.0, CourseStatus.GRADED, 0));
            long b = courses.add(new Course(0, u.getId(), "BIO 101 GENERAL BIOLOGY", 3, 1.5, CourseStatus.GRADED, 0));
            courses.softDelete(a, now - 12 * day);
            courses.softDelete(b, now - 29 * day);
        } catch (AuthException ignored) {
            // The demo account is optional.
        }
    }

    private static void add(CourseRepository repo, User u, String name, double grade, int term) {
        repo.add(new Course(0, u.getId(), name, 3, grade, CourseStatus.GRADED, 0, term));
    }
}