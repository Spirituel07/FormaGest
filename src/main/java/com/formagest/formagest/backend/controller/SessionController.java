package com.formagest.formagest.backend.controller;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;

@Controller
@RequestMapping("/planning")
public class SessionController {

    @GetMapping("/calendar")
    public String calendar(Model model) {
        model.addAttribute("activePage", "planning");
        return "planning/calendar";
    }
}