package com.example.storage.service;

import com.example.storage.dto.QualificationRow;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import java.io.BufferedReader;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Service
public class QualificationCsvService {

    public List<QualificationRow> parse(byte[] content) throws IOException {

        List<QualificationRow> employees = new ArrayList<>();
        Set<Long> employeeIds = new HashSet<>();

        var decoder = StandardCharsets.UTF_8.newDecoder();

        try (BufferedReader reader = new BufferedReader(new InputStreamReader(new ByteArrayInputStream(content), decoder))) {
            String header = reader.readLine();

            if (header == null || !header.replaceFirst("^\uFEFF", "").strip().equals("id,qualification")) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Неверный заголовок CSV");
            }

            String line;
            int lineNumber = 1;

            while ((line = reader.readLine()) != null) {
                lineNumber++;
                if (line.isBlank()) {
                    continue;
                }
                String[] columns = line.split(",", -1);
                if (columns.length != 2 || line.contains("\"")) {
                    throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Неверный формат строки " + lineNumber);
                }
                long id;
                try {
                    id = Long.parseLong(columns[0].strip());
                } catch (NumberFormatException exception) {
                    throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Некорректный ID в строке " + lineNumber);
                }
                String qualification = columns[1].strip();
                if (id <= 0) {
                    throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "ID должен быть положительным");
                }
                if (!employeeIds.add(id)) {
                    throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Повторяющийся ID сотрудника: " + id);
                }
                if (qualification.isBlank() || qualification.length() > 255 || qualification.indexOf('\0') >= 0) {
                    throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Некорректная квалификация в строке " + lineNumber);
                }
                employees.add(new QualificationRow(id, qualification));
            }

        } catch (CharacterCodingException exception) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Файл должен иметь кодировку UTF-8");
        }

        if (employees.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Документ не содержит сотрудников");
        }

        return employees;
    }
}