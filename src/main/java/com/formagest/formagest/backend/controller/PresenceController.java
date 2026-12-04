package com.formagest.formagest.backend.controller;

import com.formagest.formagest.backend.service.EvaluationService;
import com.formagest.formagest.backend.service.PresenceService;
import com.formagest.formagest.backend.service.SessionService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

@Controller
@RequestMapping("/presences")
@RequiredArgsConstructor
public class PresenceController {

    private final PresenceService   presenceService;
    private final EvaluationService evaluationService;
    private final SessionService    sessionService;

    @GetMapping
    public String index() {
        return "redirect:/planning/calendar";
    }


    // Affiche la feuille de présence ET les évaluations d'une session
    @GetMapping("/session/{sessionId}")
    public String form(@PathVariable Long sessionId, Model model) {
        model.addAttribute("session",    sessionService.findById(sessionId));
        model.addAttribute("presences",  presenceService.findBySession(sessionId));
        model.addAttribute("evaluations", evaluationService.findBySession(sessionId));
        model.addAttribute("activePage", "presences");
        return "presences/form";
    }
}