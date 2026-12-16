package com.example.demo.service;

import com.example.demo.dto.QualificationDocumentUploaded;
import com.example.demo.dto.QualificationResult;
import com.example.demo.entity.Employee;
import com.example.demo.repository.EmployeeRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class QualificationService {

    private final EmployeeRepository employeeRepository;

    @Transactional
    public QualificationResult process(QualificationDocumentUploaded event) {

        var documentId = event.documentId();

        List<Long> ids = event.employees().stream()
                .map(QualificationDocumentUploaded.QualificationRow::id)
                .toList();

        Map<Long, Employee> employees = employeeRepository.findAllById(ids).stream()
                .collect(Collectors.toMap(Employee::getId, Function.identity()));

        for (var row : event.employees()) {

            if (!employees.containsKey(row.id())) {
                String reason = "Сотрудник с идентификатором " + row.id() + " не найден";

                log.warn("Изменение квалификаций отклонено: documentId={}, reason={}", documentId, reason);

                return new QualificationResult(documentId, false, reason);
            }
        }

        for (var row : event.employees()) {
            Employee employee = employees.get(row.id());
            employee.setQualification(row.qualification());
        }

        employeeRepository.saveAll(employees.values());

        log.info("Квалификации изменены: documentId={}, employees={}", documentId, employees.size());

        return new QualificationResult(documentId, true, null);
    }
}