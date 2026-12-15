package com.errorbook;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class ErrorbookApplication {

    public static void main(String[] args) {
        SpringApplication.run(ErrorbookApplication.class, args);
    }
}
