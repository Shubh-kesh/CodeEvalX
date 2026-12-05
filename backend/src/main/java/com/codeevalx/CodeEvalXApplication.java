package com.codeevalx;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Entry point. `SpringApplication.run` starts an embedded web server, scans this package
 * (and everything below it) for beans, and wires them together.
 */
@SpringBootApplication
public class CodeEvalXApplication {

    public static void main(String[] args) {
        SpringApplication.run(CodeEvalXApplication.class, args);
    }
}
