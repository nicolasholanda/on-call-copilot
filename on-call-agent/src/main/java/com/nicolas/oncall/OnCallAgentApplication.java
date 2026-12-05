package com.nicolas.oncall;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableAsync;

@SpringBootApplication
@EnableAsync
public class OnCallAgentApplication {

    public static void main(String[] args) {
        SpringApplication.run(OnCallAgentApplication.class, args);
    }
}
