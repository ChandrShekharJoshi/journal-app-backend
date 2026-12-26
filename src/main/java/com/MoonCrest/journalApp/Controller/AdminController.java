package com.MoonCrest.journalApp.Controller;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import io.swagger.v3.oas.annotations.tags.Tag;

@RestController
@RequestMapping({"/admin", "/api/v1/admin"})
@Tag(name = "Administration", description = "Administrative operations")
public class AdminController {

    @GetMapping("/test")
    public String adminTest() {
        return "Admin access successful";
    }
}