package com.ryan.personal_website_backend.course.internal;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.sql.Timestamp;
import java.time.DayOfWeek;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.temporal.TemporalAdjusters;
import java.util.List;
import java.util.UUID;

/** {@code videos} and {@code answers} of this week; {@code total} is everything ever done, which never goes back to zero. */
record WeekView(int goal, int videos, int answers, int total) {
}

record WeeklyGoalRequest(@NotNull @Min(1) @Max(50) Integer goal) {
}

/** What a student did this week, for the campfire. A week starts on Saturday, Cairo time, and a missed day costs nothing. */
@Service
@RequiredArgsConstructor
class LearningWeek {

    private static final ZoneId CAIRO = ZoneId.of("Africa/Cairo");
    private static final int USUAL_GOAL = 5;

    private final JdbcTemplate jdbc;

    WeekView of(UUID studentId) {
        Timestamp start = Timestamp.from(startOfWeek(Instant.now()));
        List<Integer> goal = jdbc.queryForList("SELECT per_week FROM learning_goals WHERE student_id = ?", Integer.class, studentId);
        return new WeekView(goal.isEmpty() ? USUAL_GOAL : goal.getFirst(),
                count("SELECT count(*) FROM progress WHERE student_id = ? AND is_complete AND completed_at >= ?", studentId, start),
                count("SELECT count(DISTINCT assignment_id) FROM assignment_submissions WHERE student_id = ? AND submitted_at >= ?", studentId, start),
                count("SELECT (SELECT count(*) FROM progress WHERE student_id = ? AND is_complete) + (SELECT count(DISTINCT assignment_id) FROM assignment_submissions WHERE student_id = ?)", studentId, studentId));
    }

    WeekView setGoal(UUID studentId, int goal) {
        jdbc.update("INSERT INTO learning_goals (student_id, per_week) VALUES (?, ?) ON CONFLICT (student_id) DO UPDATE SET per_week = excluded.per_week", studentId, goal);
        return of(studentId);
    }

    static Instant startOfWeek(Instant now) {
        LocalDate today = LocalDate.ofInstant(now, CAIRO);
        return today.with(TemporalAdjusters.previousOrSame(DayOfWeek.SATURDAY)).atStartOfDay(CAIRO).toInstant();
    }

    private int count(String sql, Object... values) {
        Integer found = jdbc.queryForObject(sql, Integer.class, values);
        return found == null ? 0 : found;
    }
}
