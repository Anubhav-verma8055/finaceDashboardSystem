package com.example.financedashboard;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableAsync;

@SpringBootApplication
@EnableAsync
public class FinanceDashboardApplication {

    private static final Logger log = LoggerFactory.getLogger(FinanceDashboardApplication.class);

    public static void main(String[] args) {
        log.info("Starting Finance Dashboard Backend application");
        SpringApplication.run(FinanceDashboardApplication.class, args);
    }
}
