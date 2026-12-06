package com.formagest.formagest.backend.controller;

import com.formagest.formagest.backend.dto.request.CreateSessionRequest;
import com.formagest.formagest.backend.dto.request.UpdateSessionRequest;
import com.formagest.formagest.backend.dto.response.SessionListResponse;
import com.formagest.formagest.backend.dto.response.SessionResponse;
import com.formagest.formagest.backend.exception.BadRequestException;
import com.formagest.formagest.backend.exception.ConflictException;
import com.formagest.formagest.backend.exception.ResourceNotFoundException;
import com.formagest.formagest.backend.model.enums.StatutSession;
import com.formagest.formagest.backend.service.FormateurService;
import com.formagest.formagest.backend.service.FormationService;
import com.formagest.formagest.backend.service.SessionService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/**
 * Gestion des sessions (liste, création, modification, statut, suppression) sous /sessions.
 * Le contrôleur « SessionController » existant reste dédié à la vue calendrier (/planning/calendar).
 */
@Controller
@RequestMapping("/sessions")
@RequiredArgsConstructor
@PreAuthorize("hasAnyRole('ADMIN','FORMATEUR')")
public class SessionGestionController extends BaseMvcController {

    private final SessionService   sessionService;
    private final FormationService formationService;
    private final FormateurService formateurService;

    // ── Liste ────────────────────────────────────────────────
    @GetMapping
    public String list(@RequestParam(required = false) String search,
                       @RequestParam(required = false) String mois,
                       @RequestParam(required = false) String lieu,
                       @RequestParam(required = false) StatutSession statut,
                       @RequestParam(required = false) String onglet,
                       @RequestParam(defaultValue = "0") int page,
                       @RequestParam(defaultValue = "8") int size,
                       Model model, RedirectAttributes flash) {
        var pageable = PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), 100),
                Sort.by("dateDebut").and(Sort.by("id")));
        SessionListResponse result;
        try {
            result = sessionService.search(search, mois, lieu, statut, onglet, pageable);
        } catch (BadRequestException e) {
            flash.addFlashAttribute("errorMessage", e.getMessage());
            return "redirect:/sessions";
        }
        model.addAttribute("sessions", result.page());
        model.addAttribute("stats", result.stats());
        model.addAttribute("tabs", result.tabs());
        model.addAttribute("lieux", sessionService.lieux());
        model.addAttribute("statuts", StatutSession.values());
        model.addAttribute("search", search);
        model.addAttribute("mois", mois);
        model.addAttribute("lieu", lieu);
        model.addAttribute("currentStatut", statut);
        model.addAttribute("onglet", onglet);
        model.addAttribute("activePage", "sessions");
        return "sessions/list";
    }

    // ── Création ─────────────────────────────────────────────
    @GetMapping("/new")
    @PreAuthorize("hasRole('ADMIN')")
    public String newForm(@RequestParam(required = false) Long formationId, Model model) {
        CreateSessionRequest form = new CreateSessionRequest();
        form.setFormationId(formationId);
        model.addAttribute("form", form);
        return formView(model, false, null);
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    public String create(@Valid @ModelAttribute("form") CreateSessionRequest form,
                         BindingResult result, Model model, RedirectAttributes flash) {
        if (result.hasErrors()) {
            return formView(model, false, null);
        }
        try {
            SessionResponse created = sessionService.create(form);
            flash.addFlashAttribute("successMessage", "Session " + created.code() + " créée.");
            return "redirect:/sessions";
        } catch (BadRequestException | ConflictException e) {
            model.addAttribute("errorMessage", e.getMessage());
            return formView(model, false, null);
        }
    }

    // ── Ouverture d'une session (feuille de présence & évaluations) ──
    @GetMapping("/{id}")
    public String detail(@PathVariable Long id) {
        return "redirect:/presences/session/" + id;
    }

    // ── Modification ─────────────────────────────────────────
    @GetMapping("/{id}/edit")
    @PreAuthorize("hasRole('ADMIN')")
    public String editForm(@PathVariable Long id, Model model, RedirectAttributes flash) {
        SessionResponse s;
        try {
            s = sessionService.findById(id);
        } catch (ResourceNotFoundException e) {
            flash.addFlashAttribute("errorMessage", e.getMessage());
            return "redirect:/sessions";
        }
        UpdateSessionRequest form = new UpdateSessionRequest();
        form.setFormationId(s.formation() == null ? null : s.formation().id());
        form.setFormateurId(s.formateur() == null ? null : s.formateur().id());
        form.setDateDebut(s.dateDebut());
        form.setDateFin(s.dateFin());
        form.setHeureDebut(s.heureDebut());
        form.setHeureFin(s.heureFin());
        form.setLieu(s.lieu());
        form.setSalle(s.salle());
        form.setCapaciteMax(s.capaciteMax());
        form.setStatut(s.statut());
        form.setSeuilReussite(s.seuilReussite());
        model.addAttribute("form", form);
        return formView(model, true, s);
    }

    @PostMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public String update(@PathVariable Long id,
                         @Valid @ModelAttribute("form") UpdateSessionRequest form,
                         BindingResult result, Model model, RedirectAttributes flash) {
        if (result.hasErrors()) {
            return formView(model, true, safeFind(id));
        }
        try {
            SessionResponse updated = sessionService.update(id, form);
            flash.addFlashAttribute("successMessage", "Session " + updated.code() + " mise à jour.");
            return "redirect:/sessions";
        } catch (ResourceNotFoundException e) {
            flash.addFlashAttribute("errorMessage", e.getMessage());
            return "redirect:/sessions";
        } catch (BadRequestException | ConflictException e) {
            model.addAttribute("errorMessage", e.getMessage());
            return formView(model, true, safeFind(id));
        }
    }

    // ── Statut / suppression ─────────────────────────────────
    @PostMapping("/{id}/statut")
    @PreAuthorize("hasRole('ADMIN')")
    public String changeStatut(@PathVariable Long id, @RequestParam StatutSession statut,
                               RedirectAttributes flash) {
        try {
            SessionResponse s = sessionService.updateStatut(id, statut);
            flash.addFlashAttribute("successMessage", "Session " + s.code() + " : statut mis à jour.");
        } catch (ResourceNotFoundException e) {
            flash.addFlashAttribute("errorMessage", e.getMessage());
        }
        return "redirect:/sessions";
    }

    @PostMapping("/{id}/delete")
    @PreAuthorize("hasRole('ADMIN')")
    public String delete(@PathVariable Long id, RedirectAttributes flash) {
        try {
            sessionService.delete(id);
            flash.addFlashAttribute("successMessage", "Session supprimée.");
        } catch (ConflictException | ResourceNotFoundException e) {
            flash.addFlashAttribute("errorMessage", e.getMessage());
        }
        return "redirect:/sessions";
    }

    // ── internes ─────────────────────────────────────────────
    private String formView(Model model, boolean edit, SessionResponse session) {
        model.addAttribute("isEdit", edit);
        model.addAttribute("sessionView", session);
        model.addAttribute("formations", formationService.findAll());
        model.addAttribute("formateurs", formateurService.search(null, null, null));
        model.addAttribute("statuts", StatutSession.values());
        model.addAttribute("activePage", "sessions");
        return "sessions/form";
    }

    private SessionResponse safeFind(Long id) {
        try {
            return sessionService.findById(id);
        } catch (ResourceNotFoundException e) {
            return null;
        }
    }
}
