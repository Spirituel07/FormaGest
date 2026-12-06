package com.formagest.formagest.backend.controller;

import com.formagest.formagest.backend.common.PageResponse;
import com.formagest.formagest.backend.dto.response.InscriptionResponse;
import com.formagest.formagest.backend.model.enums.StatutInscription;
import com.formagest.formagest.backend.repository.InscriptionRepository;
import com.formagest.formagest.backend.service.FormationService;
import com.formagest.formagest.backend.service.InscriptionService;
import com.formagest.formagest.backend.service.ParticipantService;
import com.formagest.formagest.backend.service.SessionService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import java.nio.charset.StandardCharsets;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;

@Controller
@RequestMapping("/inscriptions")
@RequiredArgsConstructor
public class InscriptionController {

    private final InscriptionService    inscriptionService;
    private final InscriptionRepository inscriptionRepository;
    private final ParticipantService    participantService;
    private final SessionService        sessionService;
    private final FormationService      formationService;

    @GetMapping
    public String list(
            @RequestParam(defaultValue = "0")  int page,
            @RequestParam(required = false)    StatutInscription statut,
            @RequestParam(required = false)    Long sessionId,
            @RequestParam(required = false)    String search,
            @RequestParam(required = false)    Long formationId,
            @RequestParam(required = false)    String mois,
            @RequestParam(defaultValue = "8")  int size,
            Model model) {

        boolean hasExtraFilters = (search != null && !search.isBlank())
                || formationId != null
                || (mois != null && !mois.isBlank());

        PageResponse<InscriptionResponse> inscriptionsPage;
        if (!hasExtraFilters) {
            var pageable = PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), 100),
                    Sort.by("dateInscription").descending());
            inscriptionsPage = inscriptionService.filter(statut, sessionId, null, pageable);
        } else {
            var all = inscriptionService.filter(statut, sessionId, null,
                    PageRequest.of(0, 10000, Sort.by("dateInscription").descending())).content();
            String q = search == null ? "" : search.trim().toLowerCase(Locale.ROOT);
            String formationTitre = formationId == null ? null : formationService.findById(formationId).titre();
            YearMonth ym = null;
            if (mois != null && !mois.isBlank()) {
                try { ym = YearMonth.parse(mois.trim()); } catch (Exception ignored) {}
            }
            final YearMonth targetMonth = ym;
            List<InscriptionResponse> filtered = all.stream()
                    .filter(i -> q.isEmpty()
                            || (i.participantNom() != null && i.participantNom().toLowerCase(Locale.ROOT).contains(q))
                            || (i.participantEmail() != null && i.participantEmail().toLowerCase(Locale.ROOT).contains(q))
                            || (i.entrepriseNom() != null && i.entrepriseNom().toLowerCase(Locale.ROOT).contains(q)))
                    .filter(i -> formationTitre == null || formationTitre.equals(i.formationTitre()))
                    .filter(i -> targetMonth == null || (i.sessionDateDebut() != null
                            && YearMonth.from(i.sessionDateDebut()).equals(targetMonth)))
                    .toList();
            int safePage = Math.max(page, 0);
            int safeSize = Math.min(Math.max(size, 1), 100);
            int from = Math.min(safePage * safeSize, filtered.size());
            int to = Math.min(from + safeSize, filtered.size());
            inscriptionsPage = PageResponse.from(
                    new PageImpl<>(filtered.subList(from, to), PageRequest.of(safePage, safeSize), filtered.size()));
        }

        model.addAttribute("inscriptions", inscriptionsPage);
        model.addAttribute("currentStatut", statut);
        model.addAttribute("statuts", StatutInscription.values());
        model.addAttribute("search", search);
        model.addAttribute("formationId", formationId);
        model.addAttribute("mois", mois);
        model.addAttribute("formationsList", formationService.findAll());
        model.addAttribute("countToutes", inscriptionRepository.count());
        model.addAttribute("countValidees", inscriptionRepository.countByStatut(StatutInscription.VALIDEE));
        model.addAttribute("countEnAttente", inscriptionRepository.countByStatut(StatutInscription.EN_ATTENTE));
        model.addAttribute("countAnnulees", inscriptionRepository.countByStatut(StatutInscription.ANNULEE));
        // Listes du formulaire « Nouvelle inscription »
        model.addAttribute("participantsList", participantService.findAll());
        model.addAttribute("sessionsList", sessionService.upcoming(100));
        model.addAttribute("activePage", "inscriptions");
        return "inscriptions/list";
    }

    /** Export CSV (ouvrable dans Excel) des inscriptions, avec le filtre de statut courant. */
    @GetMapping("/export")
    @PreAuthorize("hasAnyRole('ADMIN','FORMATEUR')")
    public ResponseEntity<byte[]> export(@RequestParam(required = false) StatutInscription statut,
                                         @RequestParam(required = false) Long sessionId) {
        var pageable = PageRequest.of(0, 10000, Sort.by("dateInscription").descending());
        var rows = inscriptionService.filter(statut, sessionId, null, pageable).content();

        DateTimeFormatter day  = DateTimeFormatter.ofPattern("dd/MM/yyyy");
        DateTimeFormatter time = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

        StringBuilder sb = new StringBuilder("\uFEFF");
        sb.append("Participant;E-mail;Entreprise;Formation;Session;Début;Fin;Lieu;Statut;")
          .append("Date d'inscription;Date de validation\r\n");
        for (InscriptionResponse i : rows) {
            sb.append(csv(i.participantNom())).append(';')
              .append(csv(i.participantEmail())).append(';')
              .append(csv(i.entrepriseNom())).append(';')
              .append(csv(i.formationTitre())).append(';')
              .append(csv(i.sessionCode())).append(';')
              .append(csv(i.sessionDateDebut() == null ? null : day.format(i.sessionDateDebut()))).append(';')
              .append(csv(i.sessionDateFin() == null ? null : day.format(i.sessionDateFin()))).append(';')
              .append(csv(i.sessionLieu())).append(';')
              .append(csv(i.statut())).append(';')
              .append(csv(i.dateInscription() == null ? null : time.format(i.dateInscription()))).append(';')
              .append(csv(i.dateValidation() == null ? null : time.format(i.dateValidation())))
              .append("\r\n");
        }
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"inscriptions.csv\"")
                .contentType(new MediaType("text", "csv", StandardCharsets.UTF_8))
                .body(sb.toString().getBytes(StandardCharsets.UTF_8));
    }

    /** Protège aussi contre l'injection de formules Excel (cellule commençant par = + - @). */
    private static String csv(Object value) {
        if (value == null) {
            return "";
        }
        String s = value.toString().replace("\r", " ").replace("\n", " ");
        if (!s.isEmpty() && "=+-@".indexOf(s.charAt(0)) >= 0) {
            s = "'" + s;
        }
        return "\"" + s.replace("\"", "\"\"") + "\"";
    }
}
