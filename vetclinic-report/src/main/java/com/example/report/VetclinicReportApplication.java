package com.example.report;

import org.springframework.boot.SpringApplication;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@EnableScheduling
@SpringBootApplication
public class VetclinicReportApplication {
    public static void main(String[] args) {
        SpringApplication.run(VetclinicReportApplication.class, args);
    }
}
