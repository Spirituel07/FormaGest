package com.formagest.formagest.backend.controller;

import com.formagest.formagest.backend.dto.request.CreateFormateurRequest;
import com.formagest.formagest.backend.dto.request.UpdateFormateurRequest;
import com.formagest.formagest.backend.exception.BadRequestException;
import com.formagest.formagest.backend.exception.ConflictException;
import com.formagest.formagest.backend.exception.ResourceNotFoundException;
import com.formagest.formagest.backend.model.enums.Disponibilite;
import com.formagest.formagest.backend.service.FormateurService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/formateurs")
@RequiredArgsConstructor
@PreAuthorize("hasAnyRole('ADMIN','FORMATEUR')")
public class FormateurController extends BaseMvcController {

    private final FormateurService formateurService;

    @GetMapping
    public String list(@RequestParam(required = false) String search,
                       @RequestParam(required = false) String specialite,
                       @RequestParam(required = false) Disponibilite disponibilite,
                       Model model) {
        var items = formateurService.search(search, specialite, disponibilite);
        model.addAttribute("formateurs", items);
        model.addAttribute("specialites", formateurService.specialites());
        model.addAttribute("disponibilites", Disponibilite.values());
        model.addAttribute("search", search);
        model.addAttribute("specialite", specialite);
        model.addAttribute("currentDispo", disponibilite);
        model.addAttribute("activePage", "formateurs");
        return "formateurs/list";
    }

    @GetMapping("/{id}")
    public String detail(@PathVariable Long id, Model model, RedirectAttributes flash) {
        try {
            model.addAttribute("detail", formateurService.detail(id));
            model.addAttribute("disponibilites", Disponibilite.values());
        } catch (ResourceNotFoundException e) {
            flash.addFlashAttribute("errorMessage", e.getMessage());
            return "redirect:/formateurs";
        }
        model.addAttribute("activePage", "formateurs");
        return "formateurs/detail";
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    public String create(@Valid @ModelAttribute("form") CreateFormateurRequest form,
                         BindingResult result, RedirectAttributes flash) {
        if (result.hasErrors()) {
            flash.addFlashAttribute("errorMessage", result.getFieldErrors().get(0).getDefaultMessage());
            return "redirect:/formateurs";
        }
        try {
            var f = formateurService.create(form);
            flash.addFlashAttribute("successMessage", "Formateur " + f.nomComplet() + " ajouté.");
        } catch (BadRequestException | ConflictException e) {
            flash.addFlashAttribute("errorMessage", e.getMessage());
        }
        return "redirect:/formateurs";
    }

    @PostMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public String update(@PathVariable Long id,
                         @Valid @ModelAttribute("form") UpdateFormateurRequest form,
                         BindingResult result, RedirectAttributes flash) {
        if (result.hasErrors()) {
            flash.addFlashAttribute("errorMessage", result.getFieldErrors().get(0).getDefaultMessage());
            return "redirect:/formateurs/" + id;
        }
        try {
            formateurService.update(id, form);
            flash.addFlashAttribute("successMessage", "Formateur mis à jour.");
        } catch (ResourceNotFoundException | BadRequestException | ConflictException e) {
            flash.addFlashAttribute("errorMessage", e.getMessage());
        }
        return "redirect:/formateurs/" + id;
    }

    @PostMapping("/{id}/delete")
    @PreAuthorize("hasRole('ADMIN')")
    public String delete(@PathVariable Long id, RedirectAttributes flash) {
        try {
            formateurService.delete(id);
            flash.addFlashAttribute("successMessage", "Formateur supprimé (ses formations et sessions sont conservées).");
        } catch (ResourceNotFoundException e) {
            flash.addFlashAttribute("errorMessage", e.getMessage());
        }
        return "redirect:/formateurs";
    }
}
