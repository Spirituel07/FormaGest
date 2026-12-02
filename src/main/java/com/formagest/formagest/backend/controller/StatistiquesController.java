package com.formagest.formagest.backend.controller;

import com.formagest.formagest.backend.service.StatistiquesService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;

@Controller
@RequestMapping("/statistiques")
@RequiredArgsConstructor
public class StatistiquesController {

    private final StatistiquesService statistiquesService;

    @GetMapping
    public String index(
            @RequestParam(required = false) Integer annee,
            Model model) {
        int year = annee != null ? annee : LocalDate.now().getYear();
        model.addAttribute("stats",      statistiquesService.getStatistiques(year));
        model.addAttribute("annee",      year);
        model.addAttribute("anneePrec",  year - 1);
        model.addAttribute("anneeSuiv",  year + 1);
        model.addAttribute("activePage", "statistiques");
        return "statistiques/index";
    }
}