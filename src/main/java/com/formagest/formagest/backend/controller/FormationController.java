package com.formagest.formagest.backend.controller;

import com.formagest.formagest.backend.dto.request.CreateFormationRequest;
import com.formagest.formagest.backend.dto.request.UpdateFormationRequest;
import com.formagest.formagest.backend.dto.response.FormationResponse;
import com.formagest.formagest.backend.exception.BadRequestException;
import com.formagest.formagest.backend.exception.ConflictException;
import com.formagest.formagest.backend.exception.ResourceNotFoundException;
import com.formagest.formagest.backend.model.enums.FormatFormation;
import com.formagest.formagest.backend.model.enums.NiveauFormation;
import com.formagest.formagest.backend.model.enums.StatutFormation;
import com.formagest.formagest.backend.service.CategorieService;
import com.formagest.formagest.backend.service.FormateurService;
import com.formagest.formagest.backend.service.FormationService;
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

@Controller
@RequestMapping("/formations")
@RequiredArgsConstructor
@PreAuthorize("hasAnyRole('ADMIN','FORMATEUR')")
public class FormationController extends BaseMvcController {

    private final FormationService formationService;
    private final CategorieService categorieService;
    private final FormateurService formateurService;

    // ── Liste ────────────────────────────────────────────────
    @GetMapping
    public String list(@RequestParam(required = false) String search,
                       @RequestParam(required = false) Long categorieId,
                       @RequestParam(required = false) Long formateurId,
                       @RequestParam(required = false) StatutFormation statut,
                       @RequestParam(defaultValue = "0") int page,
                       @RequestParam(defaultValue = "8") int size,
                       Model model) {
        var pageable = PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), 100),
                Sort.by(Sort.Direction.DESC, "createdAt").and(Sort.by(Sort.Direction.DESC, "id")));

        model.addAttribute("formations", formationService.search(search, categorieId, formateurId, statut, pageable));
        model.addAttribute("categories", categorieService.findAll());
        model.addAttribute("formateurs", formateurService.search(null, null, null));
        model.addAttribute("search", search);
        model.addAttribute("categorieId", categorieId);
        model.addAttribute("formateurId", formateurId);
        model.addAttribute("currentStatut", statut);
        model.addAttribute("countToutes", formationService.countAll());
        model.addAttribute("countPubliees", formationService.countByStatut(StatutFormation.PUBLIEE));
        model.addAttribute("countBrouillons", formationService.countByStatut(StatutFormation.BROUILLON));
        model.addAttribute("activePage", "formations");
        return "formations/list";
    }

    // ── Export CSV ───────────────────────────────────────────
    @GetMapping("/export")
    public org.springframework.http.ResponseEntity<byte[]> export(
            @RequestParam(required = false) String search,
            @RequestParam(required = false) Long categorieId,
            @RequestParam(required = false) Long formateurId,
            @RequestParam(required = false) StatutFormation statut) {
        var rows = formationService.search(search, categorieId, formateurId, statut,
                PageRequest.of(0, 10000, Sort.by("titre"))).content();
        StringBuilder sb = new StringBuilder("\uFEFF");
        sb.append("Code;Titre;Catégorie;Durée (h);Prix HT (€);Formateur;Format;Statut\r\n");
        for (var f : rows) {
            sb.append(csv(f.code())).append(';')
              .append(csv(f.titre())).append(';')
              .append(csv(f.categorieNom())).append(';')
              .append(csv(f.dureeHeures())).append(';')
              .append(csv(f.prixHt())).append(';')
              .append(csv(f.formateurNom())).append(';')
              .append(csv(f.format())).append(';')
              .append(csv(f.statut())).append("\r\n");
        }
        return org.springframework.http.ResponseEntity.ok()
                .header(org.springframework.http.HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"formations.csv\"")
                .contentType(new org.springframework.http.MediaType("text", "csv", java.nio.charset.StandardCharsets.UTF_8))
                .body(sb.toString().getBytes(java.nio.charset.StandardCharsets.UTF_8));
    }

    private static String csv(Object v) {
        if (v == null) return "";
        String s = v.toString().replace("\r", " ").replace("\n", " ");
        if (!s.isEmpty() && "=+-@".indexOf(s.charAt(0)) >= 0) s = "'" + s;
        return "\"" + s.replace("\"", "\"\"") + "\"";
    }

    // ── Détail ───────────────────────────────────────────────
    @GetMapping("/{id}")
    public String detail(@PathVariable Long id, Model model, RedirectAttributes flash) {
        try {
            model.addAttribute("formation", formationService.findById(id));
        } catch (ResourceNotFoundException e) {
            flash.addFlashAttribute("errorMessage", e.getMessage());
            return "redirect:/formations";
        }
        model.addAttribute("activePage", "formations");
        return "formations/detail";
    }

    // ── Création ─────────────────────────────────────────────
    @GetMapping("/new")
    @PreAuthorize("hasRole('ADMIN')")
    public String newForm(Model model) {
        model.addAttribute("form", new CreateFormationRequest());
        return formView(model, false, null);
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    public String create(@Valid @ModelAttribute("form") CreateFormationRequest form,
                         BindingResult result, Model model, RedirectAttributes flash) {
        if (result.hasErrors()) {
            return formView(model, false, null);
        }
        try {
            FormationResponse created = formationService.create(form);
            flash.addFlashAttribute("successMessage", "Formation « " + created.titre() + " » créée (" + created.code() + ").");
            return "redirect:/formations/" + created.id();
        } catch (BadRequestException | ConflictException e) {
            model.addAttribute("errorMessage", e.getMessage());
            return formView(model, false, null);
        }
    }

    // ── Modification ─────────────────────────────────────────
    @GetMapping("/{id}/edit")
    @PreAuthorize("hasRole('ADMIN')")
    public String editForm(@PathVariable Long id, Model model, RedirectAttributes flash) {
        FormationResponse f;
        try {
            f = formationService.findById(id);
        } catch (ResourceNotFoundException e) {
            flash.addFlashAttribute("errorMessage", e.getMessage());
            return "redirect:/formations";
        }
        UpdateFormationRequest form = new UpdateFormationRequest();
        form.setTitre(f.titre());
        form.setDescription(f.description());
        form.setCategorieId(f.categorieId());
        form.setNiveau(f.niveau());
        form.setDureeHeures(f.dureeHeures());
        form.setPrixHt(f.prixHt());
        form.setFormat(f.format());
        form.setFormateurId(f.formateurId());
        form.setStatut(f.statut());
        model.addAttribute("form", form);
        return formView(model, true, f);
    }

    @PostMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public String update(@PathVariable Long id,
                         @Valid @ModelAttribute("form") UpdateFormationRequest form,
                         BindingResult result, Model model, RedirectAttributes flash) {
        if (result.hasErrors()) {
            return formView(model, true, safeFind(id));
        }
        try {
            FormationResponse updated = formationService.update(id, form);
            flash.addFlashAttribute("successMessage", "Formation « " + updated.titre() + " » mise à jour.");
            return "redirect:/formations/" + id;
        } catch (ResourceNotFoundException e) {
            flash.addFlashAttribute("errorMessage", e.getMessage());
            return "redirect:/formations";
        } catch (BadRequestException | ConflictException e) {
            model.addAttribute("errorMessage", e.getMessage());
            return formView(model, true, safeFind(id));
        }
    }

    // ── Publication / suppression ────────────────────────────
    @PostMapping("/{id}/statut")
    @PreAuthorize("hasRole('ADMIN')")
    public String changeStatut(@PathVariable Long id, @RequestParam StatutFormation statut,
                               @RequestParam(defaultValue = "/formations") String retour,
                               RedirectAttributes flash) {
        try {
            formationService.updateStatut(id, statut);
            flash.addFlashAttribute("successMessage",
                    statut == StatutFormation.PUBLIEE ? "Formation publiée." : "Formation repassée en brouillon.");
        } catch (ResourceNotFoundException e) {
            flash.addFlashAttribute("errorMessage", e.getMessage());
        }
        return "redirect:" + safeReturn(retour, id);
    }

    @PostMapping("/{id}/delete")
    @PreAuthorize("hasRole('ADMIN')")
    public String delete(@PathVariable Long id, RedirectAttributes flash) {
        try {
            formationService.delete(id);
            flash.addFlashAttribute("successMessage", "Formation supprimée.");
        } catch (ConflictException | ResourceNotFoundException e) {
            flash.addFlashAttribute("errorMessage", e.getMessage());
            return "redirect:/formations/" + id;
        }
        return "redirect:/formations";
    }

    // ── internes ─────────────────────────────────────────────
    private String formView(Model model, boolean edit, FormationResponse formation) {
        model.addAttribute("isEdit", edit);
        model.addAttribute("formation", formation);
        model.addAttribute("categories", categorieService.findAll());
        model.addAttribute("formateurs", formateurService.search(null, null, null));
        model.addAttribute("niveaux", NiveauFormation.values());
        model.addAttribute("formats", FormatFormation.values());
        model.addAttribute("activePage", "formations");
        return "formations/form";
    }

    private FormationResponse safeFind(Long id) {
        try {
            return formationService.findById(id);
        } catch (ResourceNotFoundException e) {
            return null;
        }
    }

    /** N'autorise que des retours internes connus (évite toute redirection ouverte). */
    private static String safeReturn(String retour, Long id) {
        return ("/formations/" + id).equals(retour) ? retour : "/formations";
    }
}
