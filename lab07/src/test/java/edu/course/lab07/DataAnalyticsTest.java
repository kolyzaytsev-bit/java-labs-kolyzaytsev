package edu.course.lab07;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DataAnalyticsTest {

    private final DataAnalytics analytics = new DataAnalytics();

    private static List<Task> sample() {
        return List.of(
                new Task("Auth API",   "Backend",  TaskStatus.DONE,        8.0),
                new Task("Login UI",   "Frontend", TaskStatus.DONE,        5.0),
                new Task("CI pipeline","DevOps",   TaskStatus.IN_PROGRESS, 12.0),
                new Task("DB schema",  "Backend",  TaskStatus.NEW,         6.0),
                new Task("Style guide","Frontend", TaskStatus.NEW,         3.0),
                new Task("Monitoring", "DevOps",   TaskStatus.DONE,        4.0)
        );
    }

    // ---------- 1. filter ----------

    @Test
    void filterEmptyListReturnsEmpty() {
        assertTrue(analytics.filterByStatus(List.of(), TaskStatus.DONE).isEmpty());
    }

    @Test
    void filterSingleElement() {
        List<Task> one = List.of(new Task("X", "Backend", TaskStatus.DONE, 1.0));
        assertEquals(one, analytics.filterByStatus(one, TaskStatus.DONE));
    }

    @Test
    void filterByStatusAcrossMultipleStatuses() {
        List<String> titles = analytics.filterByStatus(sample(), TaskStatus.DONE).stream()
                .map(Task::title)
                .toList();
        assertEquals(List.of("Auth API", "Login UI", "Monitoring"), titles);

        List<String> newOnes = analytics.filterByStatus(sample(), TaskStatus.NEW).stream()
                .map(Task::title)
                .toList();
        assertEquals(List.of("DB schema", "Style guide"), newOnes);
    }

    @Test
    void filterNoMatchReturnsEmpty() {
        List<Task> tasks = List.of(new Task("X", "Backend", TaskStatus.NEW, 1.0));
        assertTrue(analytics.filterByStatus(tasks, TaskStatus.DONE).isEmpty());
    }

    // ---------- 2. sortedNormalizedCategories ----------

    @Test
    void categoriesEmpty() {
        assertTrue(analytics.sortedNormalizedCategories(List.of()).isEmpty());
    }

    @Test
    void categoriesSingleNormalized() {
        List<Task> one = List.of(new Task("X", "  Backend  ", TaskStatus.NEW, 1.0));
        assertEquals(List.of("backend"), analytics.sortedNormalizedCategories(one));
    }

    @Test
    void categoriesDistinctAndSorted() {
        assertEquals(
                List.of("backend", "devops", "frontend"),
                analytics.sortedNormalizedCategories(sample()));
    }

    // ---------- 3. countByCategory ----------

    @Test
    void countEmpty() {
        assertTrue(analytics.countByCategory(List.of()).isEmpty());
    }

    @Test
    void countSeveralGroups() {
        Map<String, Long> counts = analytics.countByCategory(sample());
        assertEquals(3, counts.size());
        assertEquals(2L, counts.get("backend"));
        assertEquals(2L, counts.get("frontend"));
        assertEquals(2L, counts.get("devops"));
    }

    // ---------- 4. maxEffortTask ----------

    @Test
    void maxEffortEmptyOptional() {
        assertTrue(analytics.maxEffortTask(List.of()).isEmpty());
    }

    @Test
    void maxEffortSingle() {
        Task only = new Task("Solo", "Backend", TaskStatus.NEW, 5.0);
        assertEquals(only, analytics.maxEffortTask(List.of(only)).orElseThrow());
    }

    @Test
    void maxEffortMultiple() {
        Task top = analytics.maxEffortTask(sample()).orElseThrow();
        assertEquals("CI pipeline", top.title());
        assertEquals(12.0, top.effort());
    }

    // ---------- 5. sortedByTwoKeys ----------

    @Test
    void sortEmpty() {
        assertTrue(analytics.sortedByTwoKeys(List.of()).isEmpty());
    }

    @Test
    void sortByCategoryThenEffortDesc() {
        List<String> titles = analytics.sortedByTwoKeys(sample()).stream()
                .map(Task::title)
                .toList();
        assertEquals(
                List.of("Auth API", "DB schema", "CI pipeline", "Monitoring", "Login UI", "Style guide"),
                titles);
    }

    @Test
    void sortEqualPrimaryKeyDifferentSecondary() {
        List<Task> tasks = List.of(
                new Task("Low",  "Backend", TaskStatus.NEW, 1.0),
                new Task("High", "Backend", TaskStatus.NEW, 10.0)
        );
        List<String> titles = analytics.sortedByTwoKeys(tasks).stream()
                .map(Task::title)
                .toList();
        assertEquals(List.of("High", "Low"), titles);
    }

    @Test
    void sortEqualBothKeysFallsBackToTitle() {
        List<Task> tasks = List.of(
                new Task("B", "Backend", TaskStatus.NEW, 5.0),
                new Task("A", "Backend", TaskStatus.NEW, 5.0)
        );
        List<String> titles = analytics.sortedByTwoKeys(tasks).stream()
                .map(Task::title)
                .toList();
        assertEquals(List.of("A", "B"), titles);
    }

    // ---------- 6. входной список не изменяется ----------

    @Test
    void inputListNotModified() {
        List<Task> input = new ArrayList<>(sample());
        List<Task> copy = new ArrayList<>(input);

        analytics.filterByStatus(input, TaskStatus.DONE);
        analytics.sortedNormalizedCategories(input);
        analytics.countByCategory(input);
        analytics.maxEffortTask(input);
        analytics.sortedByTwoKeys(input);

        assertEquals(copy, input);
        assertEquals(sample(), input);
        assertFalse(input.isEmpty());
    }

    // ---------- 7. проверка CANCELLED ----------

    @Test
    void filterCancelledTasks() {
        List<Task> tasks = List.of(
                new Task("Old feature", "Backend",  TaskStatus.CANCELLED, 9.0),
                new Task("Auth API",    "Backend",  TaskStatus.DONE,      8.0),
                new Task("Pilot",       "Research", TaskStatus.CANCELLED, 2.0),
                new Task("Spike",       "Research", TaskStatus.CANCELLED, 1.0),
                new Task("Login UI",    "Frontend", TaskStatus.DONE,      5.0)
        );

        List<String> cancelled = analytics.filterByStatus(tasks, TaskStatus.CANCELLED).stream()
                .map(Task::title)
                .toList();

        assertEquals(List.of("Old feature", "Pilot", "Spike"), cancelled);
        assertEquals(5, tasks.size());
    }
}