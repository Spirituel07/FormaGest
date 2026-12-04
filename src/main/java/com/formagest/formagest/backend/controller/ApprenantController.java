package com.formagest.formagest.backend.controller;

import com.formagest.formagest.backend.exception.BadRequestException;
import com.formagest.formagest.backend.exception.ConflictException;
import com.formagest.formagest.backend.exception.ResourceNotFoundException;
import com.formagest.formagest.backend.service.ApprenantService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.security.Principal;

/** Espace apprenant : tableau de bord, catalogue des sessions, mes inscriptions. */
@Controller
@RequestMapping("/apprenant")
@RequiredArgsConstructor
@PreAuthorize("hasRole('APPRENANT')")
public class ApprenantController {

    private final ApprenantService apprenantService;

    @GetMapping
    public String accueil(Principal principal, Model model) {
        model.addAttribute("dash", apprenantService.dashboard(principal.getName()));
        model.addAttribute("activePage", "accueil");
        return "apprenant/index";
    }

    @GetMapping("/catalogue")
    public String catalogue(Principal principal, Model model) {
        model.addAttribute("sessions", apprenantService.catalogue(principal.getName()));
        model.addAttribute("activePage", "catalogue");
        return "apprenant/catalogue";
    }

    @GetMapping("/inscriptions")
    public String inscriptions(Principal principal, Model model) {
        model.addAttribute("inscriptions", apprenantService.mesInscriptions(principal.getName()));
        model.addAttribute("activePage", "inscriptions");
        return "apprenant/inscriptions";
    }

    @PostMapping("/sessions/{id}/inscription")
    public String sinscrire(@PathVariable Long id, @RequestParam(required = false) String notes,
                            Principal principal, RedirectAttributes flash) {
        try {
            apprenantService.sinscrire(principal.getName(), id, notes);
            flash.addFlashAttribute("successMessage",
                    "Demande d'inscription envoyée : elle sera validée par l'organisme.");
            return "redirect:/apprenant/inscriptions";
        } catch (ConflictException | BadRequestException | ResourceNotFoundException e) {
            flash.addFlashAttribute("errorMessage", e.getMessage());
            return "redirect:/apprenant/catalogue";
        }
    }

    @PostMapping("/inscriptions/{id}/annuler")
    public String annuler(@PathVariable Long id, @RequestParam(required = false) String motif,
                          Principal principal, RedirectAttributes flash) {
        try {
            apprenantService.annuler(principal.getName(), id, motif);
            flash.addFlashAttribute("successMessage", "Inscription annulée.");
        } catch (ConflictException | BadRequestException | ResourceNotFoundException e) {
            flash.addFlashAttribute("errorMessage", e.getMessage());
        }
        return "redirect:/apprenant/inscriptions";
    }
}
