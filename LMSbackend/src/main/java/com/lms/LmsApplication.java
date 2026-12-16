package com.lms;

import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.CrossOrigin;

@SpringBootApplication
@CrossOrigin(origins = "*", allowedHeaders = "*")
public class LmsApplication {

    public static void main(String[] args) {
        SpringApplication.run(LmsApplication.class, args);
    }

    @Bean
    ApplicationRunner relaxLegacySalaryEmployeeColumn(JdbcTemplate jdbcTemplate) {
        return args -> jdbcTemplate.execute(
                "DO $$ BEGIN " +
                "IF EXISTS (SELECT 1 FROM information_schema.columns WHERE table_name = 'employee_salaries' AND column_name = 'employee_id' AND is_nullable = 'NO') THEN " +
                "ALTER TABLE employee_salaries ALTER COLUMN employee_id DROP NOT NULL; " +
                "END IF; " +
                "END $$;"
        );
    }
}

