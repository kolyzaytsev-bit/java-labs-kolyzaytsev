package edu.course.lab08;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

public class FileRecordProcessor implements TaskFunction<Path, Integer> {

    @Override
    public Integer apply(Path file) throws Exception {
        List<String> lines = Files.readAllLines(file);
        int validCount = 0;
        for (int i = 0; i < lines.size(); i++) {
            String line = lines.get(i).trim();
            if (line.isEmpty()) {
                continue; // пустые строки пропускаем
            }
            String[] parts = line.split(",");
            if (parts.length != 2) {
                throw new IllegalArgumentException("Invalid record at line " + (i + 1) + ": " + line);
            }
            String name = parts[0].trim();
            String ageStr = parts[1].trim();
            if (name.isEmpty()) {
                throw new IllegalArgumentException("Empty name at line " + (i + 1));
            }
            try {
                int age = Integer.parseInt(ageStr);
                if (age <= 0) {
                    throw new IllegalArgumentException("Age must be positive at line " + (i + 1));
                }
            } catch (NumberFormatException e) {
                throw new IllegalArgumentException("Invalid age at line " + (i + 1) + ": " + ageStr, e);
            }
            validCount++;
        }
        return validCount;
    }
}