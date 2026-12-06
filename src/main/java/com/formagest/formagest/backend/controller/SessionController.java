package com.formagest.formagest.backend.controller;

import com.formagest.formagest.backend.service.FormateurService;
import com.formagest.formagest.backend.service.SessionService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;

@Controller
@RequestMapping("/planning")
@RequiredArgsConstructor
@PreAuthorize("hasAnyRole('ADMIN','FORMATEUR')")
public class SessionController {

    private final FormateurService formateurService;
    private final SessionService   sessionService;

    @GetMapping("/calendar")
    public String calendar(Model model) {
        model.addAttribute("formateurs", formateurService.search(null, null, null));
        model.addAttribute("lieux", sessionService.lieux());
        model.addAttribute("upcomingSessions", sessionService.upcoming(5));
        model.addAttribute("activePage", "planning");
        return "planning/calendar";
    }
}
