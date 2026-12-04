package com.formagest.formagest.backend.controller;

import com.formagest.formagest.backend.dto.response.InscriptionResponse;
import com.formagest.formagest.backend.model.enums.StatutInscription;
import com.formagest.formagest.backend.service.InscriptionService;
import com.formagest.formagest.backend.service.ParticipantService;
import com.formagest.formagest.backend.service.SessionService;
import lombok.RequiredArgsConstructor;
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
import java.time.format.DateTimeFormatter;

@Controller
@RequestMapping("/inscriptions")
@RequiredArgsConstructor
public class InscriptionController {

    private final InscriptionService inscriptionService;
    private final ParticipantService participantService;
    private final SessionService     sessionService;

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
        // Listes du formulaire « Nouvelle inscription »
        model.addAttribute("participantsList", participantService.findAll());
        model.addAttribute("sessionsList",     sessionService.upcoming(100));
        model.addAttribute("activePage",    "inscriptions");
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

        StringBuilder sb = new StringBuilder("\uFEFF");   // BOM : Excel lit correctement les accents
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
