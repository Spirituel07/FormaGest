package com.formagest.formagest.backend.controller;

import com.formagest.formagest.backend.dto.response.EvaluationResponse;
import com.formagest.formagest.backend.dto.response.PresenceResponse;
import com.formagest.formagest.backend.dto.response.SessionResponse;
import com.formagest.formagest.backend.model.enums.ResultatEvaluation;
import com.formagest.formagest.backend.model.enums.StatutSession;
import com.formagest.formagest.backend.service.EvaluationService;
import com.formagest.formagest.backend.service.PresenceService;
import com.formagest.formagest.backend.service.SessionService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;

import java.time.temporal.ChronoUnit;
import java.util.List;

@Controller
@RequiredArgsConstructor
@PreAuthorize("hasAnyRole('ADMIN','FORMATEUR')")
public class PresenceController {

    private final PresenceService   presenceService;
    private final EvaluationService evaluationService;
    private final SessionService    sessionService;

    @GetMapping("/presences")
    public String index(@RequestParam(required = false) Long sessionId, Model model) {
        return renderForSession(sessionId, "presences", model);
    }

    @GetMapping("/evaluations")
    public String evaluations(@RequestParam(required = false) Long sessionId, Model model) {
        return renderForSession(sessionId, "evaluations", model);
    }

    // Affiche la feuille de présence ET les évaluations d'une session
    @GetMapping("/presences/session/{sessionId}")
    public String form(@PathVariable Long sessionId, Model model) {
        return renderForSession(sessionId, "presences", model);
    }

    private String renderForSession(Long requestedSessionId, String activePage, Model model) {
        List<SessionResponse> sessionsList = sessionService.findAll(
                PageRequest.of(0, 100, Sort.by(Sort.Direction.DESC, "dateDebut").and(Sort.by(Sort.Direction.DESC, "id")))
        ).content();

        SessionResponse selected = null;
        if (requestedSessionId != null) {
            selected = sessionService.findById(requestedSessionId);
        } else if (!sessionsList.isEmpty()) {
            selected = sessionsList.stream()
                    .filter(s -> s.statut() == StatutSession.EN_COURS)
                    .findFirst()
                    .or(() -> sessionsList.stream().filter(s -> s.statut() == StatutSession.TERMINEE).findFirst())
                    .orElse(sessionsList.get(0));
        }

        model.addAttribute("sessionsList", sessionsList);
        model.addAttribute("selectedSession", selected);
        model.addAttribute("activePage", activePage);

        if (selected != null) {
            var presences = presenceService.findBySession(selected.id());
            var evaluations = evaluationService.findBySession(selected.id());
            long nbPresents = presences.stream().filter(PresenceResponse::present).count();
            long nbAbsents = presences.size() - nbPresents;
            long nbEvalRenseignees = evaluations.stream()
                    .filter(e -> e.resultat() != ResultatEvaluation.NON_EVALUE)
                    .count();
            long nbEvalReussites = evaluations.stream()
                    .filter(e -> e.resultat() == ResultatEvaluation.REUSSITE)
                    .count();
            Long tauxReussite = nbEvalRenseignees > 0
                    ? Math.round(nbEvalReussites * 100.0 / nbEvalRenseignees)
                    : null;

            double moyenne = evaluations.stream()
                    .filter(e -> e.note() != null)
                    .mapToDouble(e -> e.note().doubleValue())
                    .average()
                    .orElse(-1.0);
            long jours = selected.dateDebut() != null && selected.dateFin() != null
                    ? ChronoUnit.DAYS.between(selected.dateDebut(), selected.dateFin()) + 1
                    : 1;
            int duree = selected.formation() != null && selected.formation().dureeHeures() != null
                    ? selected.formation().dureeHeures()
                    : (int) (jours * 7);

            model.addAttribute("presences", presences);
            model.addAttribute("evaluations", evaluations);
            model.addAttribute("nbPresents", nbPresents);
            model.addAttribute("nbAbsents", nbAbsents);
            model.addAttribute("nbEvalRenseignees", nbEvalRenseignees);
            model.addAttribute("tauxReussite", tauxReussite);
            model.addAttribute("moyenneNote", moyenne >= 0 ? moyenne : null);
            model.addAttribute("dureeHeures", duree);
        } else {
            model.addAttribute("presences", List.of());
            model.addAttribute("evaluations", List.<EvaluationResponse>of());
            model.addAttribute("nbPresents", 0L);
            model.addAttribute("nbAbsents", 0L);
            model.addAttribute("nbEvalRenseignees", 0L);
            model.addAttribute("tauxReussite", null);
            model.addAttribute("moyenneNote", null);
            model.addAttribute("dureeHeures", 0);
        }
        return "presences/form";
    }
}
