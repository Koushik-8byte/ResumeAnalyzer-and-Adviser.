package com.resumeanalyzer.controller;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class FrontendController {

    @GetMapping({
            "/",
            "/login",
            "/dashboard",
            "/history",
            "/admin"
    })
    public String forwardToFrontend() {
        return "forward:/index.html";
    }
}
