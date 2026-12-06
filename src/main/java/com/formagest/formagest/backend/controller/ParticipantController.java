package com.formagest.formagest.backend.controller;

import com.formagest.formagest.backend.dto.request.CreateEntrepriseRequest;
import com.formagest.formagest.backend.dto.request.CreateParticipantRequest;
import com.formagest.formagest.backend.dto.request.UpdateParticipantRequest;
import com.formagest.formagest.backend.exception.BadRequestException;
import com.formagest.formagest.backend.exception.ConflictException;
import com.formagest.formagest.backend.exception.ResourceNotFoundException;
import com.formagest.formagest.backend.model.enums.StatutParticipant;
import com.formagest.formagest.backend.service.EntrepriseService;
import com.formagest.formagest.backend.service.ParticipantService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/participants")
@RequiredArgsConstructor
@PreAuthorize("hasAnyRole('ADMIN','FORMATEUR')")
public class ParticipantController extends BaseMvcController {

    private final ParticipantService participantService;
    private final EntrepriseService  entrepriseService;

    @GetMapping
    public String list(@RequestParam(required = false) String search,
                       @RequestParam(required = false) Long entrepriseId,
                       @RequestParam(required = false) StatutParticipant statut,
                       @RequestParam(required = false) Long selectedId,
                       @RequestParam(defaultValue = "0") int page,
                       @RequestParam(defaultValue = "8") int size,
                       Model model) {
        var pageable = PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), 100));
        var participantsPage = participantService.search(search, entrepriseId, statut, pageable);
        Long activeSelectedId = selectedId;
        if (activeSelectedId == null && !participantsPage.content().isEmpty()) {
            activeSelectedId = participantsPage.content().get(0).id();
        }
        Object selectedDossier = null;
        if (activeSelectedId != null) {
            try {
                selectedDossier = participantService.dossier(activeSelectedId);
            } catch (ResourceNotFoundException ignored) {
                activeSelectedId = null;
            }
        }
        model.addAttribute("participants", participantsPage);
        model.addAttribute("entreprises", entrepriseService.findAll());
        model.addAttribute("search", search);
        model.addAttribute("entrepriseId", entrepriseId);
        model.addAttribute("currentStatut", statut);
        model.addAttribute("selectedId", activeSelectedId);
        model.addAttribute("selectedDossier", selectedDossier);
        model.addAttribute("activePage", "participants");
        return "participants/list";
    }

    @GetMapping("/{id}")
    public String dossier(@PathVariable Long id, Model model, RedirectAttributes flash) {
        try {
            model.addAttribute("dossier", participantService.dossier(id));
        } catch (ResourceNotFoundException e) {
            flash.addFlashAttribute("errorMessage", e.getMessage());
            return "redirect:/participants";
        }
        model.addAttribute("entreprises", entrepriseService.findAll());
        model.addAttribute("activePage", "participants");
        return "participants/detail";
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    public String create(@Valid @ModelAttribute("form") CreateParticipantRequest form,
                         BindingResult result, RedirectAttributes flash) {
        if (result.hasErrors()) {
            flash.addFlashAttribute("errorMessage", result.getFieldErrors().get(0).getDefaultMessage());
            return "redirect:/participants";
        }
        try {
            var p = participantService.create(form);
            flash.addFlashAttribute("successMessage", "Participant " + p.nomComplet() + " ajouté.");
        } catch (BadRequestException | ConflictException e) {
            flash.addFlashAttribute("errorMessage", e.getMessage());
        }
        return "redirect:/participants";
    }

    @PostMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public String update(@PathVariable Long id,
                         @Valid @ModelAttribute("form") UpdateParticipantRequest form,
                         BindingResult result, RedirectAttributes flash) {
        if (result.hasErrors()) {
            flash.addFlashAttribute("errorMessage", result.getFieldErrors().get(0).getDefaultMessage());
            return "redirect:/participants/" + id;
        }
        try {
            participantService.update(id, form);
            flash.addFlashAttribute("successMessage", "Participant mis à jour.");
        } catch (ResourceNotFoundException | BadRequestException | ConflictException e) {
            flash.addFlashAttribute("errorMessage", e.getMessage());
        }
        return "redirect:/participants/" + id;
    }

    @PostMapping("/{id}/delete")
    @PreAuthorize("hasRole('ADMIN')")
    public String delete(@PathVariable Long id, RedirectAttributes flash) {
        try {
            participantService.delete(id);
            flash.addFlashAttribute("successMessage", "Participant supprimé.");
        } catch (ConflictException | ResourceNotFoundException e) {
            flash.addFlashAttribute("errorMessage", e.getMessage());
            return "redirect:/participants/" + id;
        }
        return "redirect:/participants";
    }

    @PostMapping("/entreprises")
    @PreAuthorize("hasRole('ADMIN')")
    public String createEntreprise(@Valid @ModelAttribute CreateEntrepriseRequest entreprise,
                                   BindingResult result, RedirectAttributes flash) {
        if (result.hasErrors()) {
            flash.addFlashAttribute("errorMessage", result.getFieldErrors().get(0).getDefaultMessage());
        } else {
            try {
                var e = entrepriseService.create(entreprise);
                flash.addFlashAttribute("successMessage", "Entreprise « " + e.nom() + " » ajoutée.");
            } catch (ConflictException e) {
                flash.addFlashAttribute("errorMessage", e.getMessage());
            }
        }
        return "redirect:/participants";
    }
}
