package com.weather.manor.web;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class SpaController {
    @GetMapping({"/profile", "/settings", "/login"})
    public String frontendRoutes() {
        return "forward:/index.html";
    }
}
