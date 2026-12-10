package com.hackerrank.corebanking.controller;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
public class HomeController {
    @GetMapping("/")
    @ResponseStatus(HttpStatus.OK)
    public Map<String, String> getHome() {
        return Map.of("application", "corebanking", "message", "Core banking service is running.");
    }
}
