package com.yoki.marsrobot.web;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Web entry point: serves the interactive UI and the step-by-step JSON API.
 * The CLI ({@code com.yoki.marsrobot.cli.Main}) does not depend on this.
 */
@SpringBootApplication
public class MarsRobotWebApplication {

    public static void main(String[] args) {
        SpringApplication.run(MarsRobotWebApplication.class, args);
    }
}
