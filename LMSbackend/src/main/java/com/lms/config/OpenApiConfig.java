package com.lms.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI customOpenAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("LMS Payroll Management System API")
                        .version("1.0.0")
                        .description("Modular Monolithic Backend REST APIs for Employee, Salary, Leave, Payroll, and Payslip Management")
                        .contact(new Contact()
                                .name("LMS Engineering Team")));
    }
}

