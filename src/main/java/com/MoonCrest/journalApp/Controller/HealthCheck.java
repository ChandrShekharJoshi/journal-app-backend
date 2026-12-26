package com.MoonCrest.journalApp.Controller;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class HealthCheck {

    @GetMapping({"/healthcheck", "/api/v1/health"})
    public String healthcheck(){
        return "ok";
    }

}
