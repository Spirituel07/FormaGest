package com.formagest.formagest.backend.api;

import com.formagest.formagest.backend.model.enums.ResultatEvaluation;
import com.formagest.formagest.backend.service.EvaluationService;
import com.formagest.formagest.backend.service.PresenceService;
import com.formagest.formagest.backend.service.SessionService;
import com.openhtmltopdf.pdfboxout.PdfRendererBuilder;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.util.HtmlUtils;

import java.io.ByteArrayOutputStream;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/v1/attestations")
@RequiredArgsConstructor
public class AttestationApiController {

    private final SessionService    sessionService;
    private final PresenceService   presenceService;
    private final EvaluationService evaluationService;

    @GetMapping("/session/{sessionId}/generer")
    @PreAuthorize("hasAnyRole('ADMIN','FORMATEUR')")
    public ResponseEntity<byte[]> genererAttestations(@PathVariable Long sessionId) throws Exception {
        var session = sessionService.findById(sessionId);
        var presences = presenceService.findBySession(sessionId);
        Map<Long, com.formagest.formagest.backend.dto.response.EvaluationResponse> evalMap =
                evaluationService.findBySession(sessionId).stream()
                        .collect(Collectors.toMap(
                                com.formagest.formagest.backend.dto.response.EvaluationResponse::inscriptionId,
                                e -> e, (a, b) -> a));

        var presents = presences.stream().filter(p -> p.present()).toList();
        DateTimeFormatter fmt = DateTimeFormatter.ofPattern("dd MMMM yyyy", Locale.FRENCH);
        String titre = esc(session.formation() != null ? session.formation().titre() : session.code());
        String code = esc(session.code());
        String dates = (session.dateDebut() != null ? fmt.format(session.dateDebut()) : "")
                + " - " + (session.dateFin() != null ? fmt.format(session.dateFin()) : "");
        String lieu = esc(session.lieu() != null ? session.lieu() : "Non précisé");
        String formateur = session.formateur() != null ? esc(session.formateur().nomComplet()) : "Non assigné";

        StringBuilder pages = new StringBuilder();
        if (presents.isEmpty()) {
            pages.append("""
                <div class="page">
                  <div class="brand">FormaGest · Académie Forma</div>
                  <h1>Attestations de formation</h1>
                  <p>Aucun participant présent enregistré pour la session %s (%s).</p>
                </div>
                """.formatted(titre, code));
        } else {
            for (int idx = 0; idx < presents.size(); idx++) {
                var p = presents.get(idx);
                var ev = evalMap.get(p.inscriptionId());
                String noteTxt = ev != null && ev.note() != null ? ev.note().toPlainString() + " / 20" : "Non noté";
                String resTxt = ev != null && ev.resultat() == ResultatEvaluation.REUSSITE ? "Réussite"
                        : ev != null && ev.resultat() == ResultatEvaluation.ECHEC ? "Échec" : "Participation validée";
                String pageBreak = idx < presents.size() - 1 ? " style=\"page-break-after: always;\"" : "";
                pages.append("""
                    <div class="page"%s>
                      <div class="header">
                        <div class="brand">Académie Forma · Organisme de formation</div>
                        <div class="badge">ATTESTATION DE FORMATION</div>
                      </div>
                      <h1>Attestation de réalisation</h1>
                      <p class="lead">Nous certifions que :</p>
                      <div class="participant">%s</div>
                      <p class="info">Entreprise : <strong>%s</strong></p>
                      <p class="body">A suivi avec assiduité la formation <strong>%s</strong> (Session %s),
                      organisée du <strong>%s</strong> à <strong>%s</strong>, sous la direction de <strong>%s</strong>.</p>
                      <table class="meta">
                        <tr><th>Statut de présence</th><td>Présent(e)</td></tr>
                        <tr><th>Évaluation des acquis</th><td>%s (%s)</td></tr>
                      </table>
                      <div class="footer">Délivré par FormaGest · Académie Forma</div>
                    </div>
                    """.formatted(
                        pageBreak,
                        esc(p.participantNom()),
                        esc(p.entrepriseNom() != null ? p.entrepriseNom() : "Particulier"),
                        titre, code, esc(dates), lieu, formateur,
                        esc(noteTxt), esc(resTxt)));
            }
        }

        String xhtml = """
            <!DOCTYPE html>
            <html xmlns="http://www.w3.org/1999/xhtml" lang="fr">
            <head>
              <meta charset="UTF-8" />
              <style>
                body { font-family: sans-serif; color: #0f172a; margin: 0; padding: 0; }
                .page { padding: 48px; border: 2px solid #2563eb; margin: 24px; }
                .header { margin-bottom: 32px; }
                .brand { font-size: 13px; color: #475569; font-weight: bold; }
                .badge { display: inline-block; margin-top: 8px; padding: 4px 10px; background: #eff6ff; color: #1d4ed8; font-size: 11px; font-weight: bold; }
                h1 { font-size: 26px; color: #12326b; margin: 0 0 20px 0; }
                .lead { font-size: 14px; color: #475569; margin: 0 0 8px 0; }
                .participant { font-size: 24px; font-weight: bold; color: #0f172a; margin-bottom: 6px; }
                .info { font-size: 13px; color: #475569; margin: 0 0 20px 0; }
                .body { font-size: 14px; line-height: 1.6; margin-bottom: 28px; }
                .meta { width: 100%%; border-collapse: collapse; margin-bottom: 36px; }
                .meta th, .meta td { border: 1px solid #cbd5e1; padding: 10px 12px; text-align: left; font-size: 13px; }
                .meta th { background: #f8fafc; width: 40%%; color: #475569; }
                .footer { font-size: 11px; color: #64748b; border-top: 1px solid #e2e8f0; padding-top: 12px; }
              </style>
            </head>
            <body>%s</body>
            </html>
            """.formatted(pages);

        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        PdfRendererBuilder builder = new PdfRendererBuilder();
        builder.useFastMode();
        builder.withHtmlContent(xhtml, null);
        builder.toStream(baos);
        builder.run();

        String filename = "attestations-" + session.code().replaceAll("[^a-zA-Z0-9_-]", "_") + ".pdf";
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + filename + "\"")
                .contentType(MediaType.APPLICATION_PDF)
                .body(baos.toByteArray());
    }

    private static String esc(String s) {
        return HtmlUtils.htmlEscape(s == null ? "" : s);
    }
}
