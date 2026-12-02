package com.formagest.formagest.backend.controller;

import com.formagest.formagest.backend.model.enums.StatutInscription;
import com.formagest.formagest.backend.service.InscriptionService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

@Controller
@RequestMapping("/inscriptions")
@RequiredArgsConstructor
public class InscriptionController {

    private final InscriptionService inscriptionService;

    @GetMapping
    public String list(
            @RequestParam(defaultValue = "0")  int page,
            @RequestParam(required = false)    StatutInscription statut,
            @RequestParam(required = false)    Long sessionId,
            @RequestParam(defaultValue = "10") int size,
            Model model) {

        var pageable = PageRequest.of(page, size, Sort.by("dateInscription").descending());
        model.addAttribute("inscriptions",
            inscriptionService.filter(statut, sessionId, null, pageable));
        model.addAttribute("currentStatut", statut);
        model.addAttribute("statuts",       StatutInscription.values());
        model.addAttribute("activePage",    "inscriptions");
        return "inscriptions/list";
    }
}
