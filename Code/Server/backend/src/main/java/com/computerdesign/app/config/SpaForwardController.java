package com.computerdesign.app.config;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class SpaForwardController {

    @GetMapping({"/", "/login", "/dashboard"})
    public String forwardSpa() {
        return "forward:/index.html";
    }
}
