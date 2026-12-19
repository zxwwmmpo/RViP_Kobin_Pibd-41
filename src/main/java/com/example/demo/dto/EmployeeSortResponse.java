package com.example.demo.dto;

import java.util.List;

public record EmployeeSortResponse(
        int totalElements,
        int threads,
        String sortBy,
        String direction,
        double sortingTimeMs,
        List<EmployeeResponse> employees
) {
}