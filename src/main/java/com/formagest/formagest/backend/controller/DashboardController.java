package com.formagest.formagest.backend.controller;

import com.formagest.formagest.backend.service.DashboardService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.nio.charset.StandardCharsets;

@Controller
@RequiredArgsConstructor
@PreAuthorize("hasAnyRole('ADMIN','FORMATEUR')")
public class DashboardController {

    private final DashboardService dashboardService;

    @GetMapping("/")
    @PreAuthorize("isAuthenticated()")
    public String root(org.springframework.security.core.Authentication authentication) {
        boolean apprenant = authentication.getAuthorities().stream()
                .anyMatch(a -> "ROLE_APPRENANT".equals(a.getAuthority()));
        return apprenant ? "redirect:/apprenant" : "redirect:/dashboard";
    }

    @GetMapping("/dashboard")
    public String index(@RequestParam(required = false) Integer year, Model model) {
        model.addAttribute("dash", dashboardService.build(year));
        model.addAttribute("activePage", "dashboard");
        return "dashboard/index";
    }

    @GetMapping("/dashboard/export")
    public ResponseEntity<byte[]> export(@RequestParam(required = false) Integer year) {
        var d = dashboardService.build(year);
        StringBuilder sb = new StringBuilder("\uFEFF");
        sb.append("Indicateur;Valeur\r\n");
        sb.append("Année;").append(d.year()).append("\r\n");
        sb.append("Formations en cours;").append(d.kpis().formationsEnCours().value()).append("\r\n");
        sb.append("Participants inscrits;").append(d.kpis().inscrits()).append("\r\n");
        sb.append("Taux de remplissage (%);").append(d.kpis().tauxRemplissage().value() != null ? d.kpis().tauxRemplissage().value() : "").append("\r\n");
        sb.append("Taux de réussite (%);").append(d.kpis().tauxReussite().value() != null ? d.kpis().tauxReussite().value() : "").append("\r\n");
        sb.append("Inscriptions à valider;").append(d.todo().inscriptionsAValider()).append("\r\n");
        sb.append("Sessions à préparer (14 j);").append(d.todo().sessionsAPreparer()).append("\r\n");
        sb.append("Attestations à envoyer;").append(d.todo().attestationsAEnvoyer()).append("\r\n");
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"bilan-" + d.year() + ".csv\"")
                .contentType(new MediaType("text", "csv", StandardCharsets.UTF_8))
                .body(sb.toString().getBytes(StandardCharsets.UTF_8));
    }
}
