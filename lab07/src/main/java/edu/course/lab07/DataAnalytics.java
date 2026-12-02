package edu.course.lab07;

import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;


public class DataAnalytics {

    private static final Function<Task, String> NORMALIZED_CATEGORY =
            t -> t.category().trim().toLowerCase(Locale.ROOT);

    /** 1. Фильтр по статусу. */
    public List<Task> filterByStatus(List<Task> tasks, TaskStatus status) {
        return tasks.stream()
                .filter(t -> t.status() == status)
                .toList();
    }

    /** 2. Отсортированный список нормализованных категорий (trim + lowercase, без дублей). */
    public List<String> sortedNormalizedCategories(List<Task> tasks) {
        return tasks.stream()
                .map(NORMALIZED_CATEGORY)
                .distinct()
                .sorted()
                .toList();
    }

    /** 3. Количество задач по категории через groupingBy + counting. */
    public Map<String, Long> countByCategory(List<Task> tasks) {
        return tasks.stream()
                .collect(Collectors.groupingBy(
                        NORMALIZED_CATEGORY,
                        Collectors.counting()));
    }

    /** 4. Задача с максимальной трудоёмкостью (Optional.empty() для пустого списка). */
    public Optional<Task> maxEffortTask(List<Task> tasks) {
        return tasks.stream()
                .max(Comparator.comparingDouble(Task::effort));
    }

    /**
     * 5. Новый список, отсортированный по двум ключам:
     *    сначала категория (нормализованная, по возрастанию),
     *    затем трудоёмкость (по убыванию).
     *    Третичный ключ — title, чтобы результат был детерминирован при полном равенстве.
     */
    public List<Task> sortedByTwoKeys(List<Task> tasks) {
        Comparator<Task> byCategory = Comparator.comparing(NORMALIZED_CATEGORY);
        Comparator<Task> byEffortDesc = Comparator.comparingDouble(Task::effort).reversed();
        Comparator<Task> byTitle = Comparator.comparing(Task::title);

        return tasks.stream()
                .sorted(byCategory.thenComparing(byEffortDesc).thenComparing(byTitle))
                .toList();
    }
}