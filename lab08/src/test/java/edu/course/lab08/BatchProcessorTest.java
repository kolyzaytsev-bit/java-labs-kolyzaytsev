package edu.course.lab08;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import static org.junit.jupiter.api.Assertions.*;

class BatchProcessorTest {

    @Test
    void processSequentially_emptyInput_returnsEmptyList() {
        BatchProcessor<String, Integer> processor = new BatchProcessor<>();
        List<TaskResult<Integer>> results = processor.processSequentially(List.of(), String::length);
        assertTrue(results.isEmpty());
    }

    @Test
    void processSequentially_allSuccess_returnsResultsInOrder() {
        BatchProcessor<String, Integer> processor = new BatchProcessor<>();
        List<String> inputs = List.of("a", "bb", "ccc");
        List<TaskResult<Integer>> results = processor.processSequentially(inputs, String::length);
        assertEquals(3, results.size());
        for (int i = 0; i < results.size(); i++) {
            TaskResult<Integer> r = results.get(i);
            assertTrue(r.isSuccess());
            assertEquals(i, r.index());
            assertEquals(inputs.get(i).length(), r.value());
        }
    }

    @Test
    void processSequentially_oneFailure_othersSucceed() {
        BatchProcessor<String, Integer> processor = new BatchProcessor<>();
        List<String> inputs = List.of("a", "fail", "ccc");
        List<TaskResult<Integer>> results = processor.processSequentially(inputs, s -> {
            if (s.equals("fail")) throw new RuntimeException("boom");
            return s.length();
        });
        assertEquals(3, results.size());
        assertTrue(results.get(0).isSuccess());
        assertFalse(results.get(1).isSuccess());
        assertTrue(results.get(2).isSuccess());
        assertEquals("boom", results.get(1).error().getMessage());
    }

    @Test
    void processConcurrently_emptyInput_returnsEmptyList() throws InterruptedException {
        BatchProcessor<String, Integer> processor = new BatchProcessor<>();
        ExecutorService executor = Executors.newFixedThreadPool(2);
        try {
            List<TaskResult<Integer>> results = processor.processConcurrently(List.of(), String::length, executor);
            assertTrue(results.isEmpty());
            assertFalse(executor.isShutdown());
        } finally {
            executor.shutdownNow();
        }
    }

    @Test
    void processConcurrently_allSuccess_preservesOrderDespiteCompletionTime() throws InterruptedException {
        BatchProcessor<String, Integer> processor = new BatchProcessor<>();
        ExecutorService executor = Executors.newFixedThreadPool(3);
        try {
            List<String> inputs = List.of("slow", "medium", "fast");
            CountDownLatch latch = new CountDownLatch(1);
            List<TaskResult<Integer>> results = processor.processConcurrently(inputs, s -> {
                if (s.equals("slow")) {
                    latch.await();          // slow ждёт, пока fast не завершится
                } else if (s.equals("fast")) {
                    latch.countDown();      // fast завершается первым
                }
                return s.length();
            }, executor);
            assertEquals(3, results.size());
            for (int i = 0; i < results.size(); i++) {
                TaskResult<Integer> r = results.get(i);
                assertTrue(r.isSuccess());
                assertEquals(i, r.index());
                assertEquals(inputs.get(i).length(), r.value());
            }
            assertFalse(executor.isShutdown());
        } finally {
            executor.shutdownNow();
        }
    }

    @Test
    void processConcurrently_oneFailure_othersSucceed() throws InterruptedException {
        BatchProcessor<String, Integer> processor = new BatchProcessor<>();
        ExecutorService executor = Executors.newFixedThreadPool(2);
        try {
            List<String> inputs = List.of("a", "fail", "ccc");
            List<TaskResult<Integer>> results = processor.processConcurrently(inputs, s -> {
                if (s.equals("fail")) throw new RuntimeException("boom");
                return s.length();
            }, executor);
            assertEquals(3, results.size());
            assertTrue(results.get(0).isSuccess());
            assertFalse(results.get(1).isSuccess());
            assertTrue(results.get(2).isSuccess());
            assertEquals("boom", results.get(1).error().getMessage());
        } finally {
            executor.shutdownNow();
        }
    }

    @Test
    void processConcurrently_inputNotModified() throws InterruptedException {
        BatchProcessor<String, Integer> processor = new BatchProcessor<>();
        List<String> original = List.of("a", "b", "c");
        List<String> inputs = List.copyOf(original);
        ExecutorService executor = Executors.newFixedThreadPool(2);
        try {
            processor.processConcurrently(inputs, String::length, executor);
            assertEquals(original, inputs);
        } finally {
            executor.shutdownNow();
        }
    }

    @Test
    void processConcurrently_executorNotShutdownByProcessor() throws InterruptedException {
        BatchProcessor<String, Integer> processor = new BatchProcessor<>();
        ExecutorService executor = Executors.newFixedThreadPool(1);
        try {
            processor.processConcurrently(List.of("a"), String::length, executor);
            assertFalse(executor.isShutdown());
        } finally {
            executor.shutdownNow();
        }
    }

    @Test
    void fileRecordProcessor_validFile_returnsCount(@TempDir Path tempDir) throws Exception {
        Path file = tempDir.resolve("valid.txt");
        Files.writeString(file, "Alice,25\nBob,30\nCharlie,40\n");
        FileRecordProcessor fileProcessor = new FileRecordProcessor();
        int count = fileProcessor.apply(file);
        assertEquals(3, count);
    }

    @Test
    void fileRecordProcessor_invalidFile_throwsException(@TempDir Path tempDir) throws Exception {
        Path file = tempDir.resolve("invalid.txt");
        Files.writeString(file, "Alice,25\nInvalidLine\nBob,30\n");
        FileRecordProcessor fileProcessor = new FileRecordProcessor();
        assertThrows(IllegalArgumentException.class, () -> fileProcessor.apply(file));
    }

    @Test
    void processConcurrently_fileProcessing_mixedResults(@TempDir Path tempDir) throws Exception {
        // Создаём процессор с типами Path, Integer для работы с файлами
        BatchProcessor<Path, Integer> processor = new BatchProcessor<>();

        Path valid1 = tempDir.resolve("valid1.txt");
        Files.writeString(valid1, "A,1\nB,2\n");
        Path valid2 = tempDir.resolve("valid2.txt");
        Files.writeString(valid2, "C,3\nD,4\nE,5\n");
        Path invalid = tempDir.resolve("invalid.txt");
        Files.writeString(invalid, "X,10\nBadLine\n");

        List<Path> files = List.of(valid1, invalid, valid2);
        ExecutorService executor = Executors.newFixedThreadPool(3);
        try {
            FileRecordProcessor fileProcessor = new FileRecordProcessor();
            List<TaskResult<Integer>> results = processor.processConcurrently(files, fileProcessor, executor);
            assertEquals(3, results.size());
            assertTrue(results.get(0).isSuccess());
            assertEquals(2, results.get(0).value());
            assertFalse(results.get(1).isSuccess());
            assertInstanceOf(IllegalArgumentException.class, results.get(1).error());
            assertTrue(results.get(2).isSuccess());
            assertEquals(3, results.get(2).value());
        } finally {
            executor.shutdownNow();
        }
    }
}