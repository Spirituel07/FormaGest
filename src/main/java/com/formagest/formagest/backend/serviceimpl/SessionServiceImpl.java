package com.formagest.formagest.backend.serviceimpl;

import com.formagest.formagest.backend.common.CodeGenerator;
import com.formagest.formagest.backend.common.GestionUtils;
import com.formagest.formagest.backend.common.PageResponse;
import com.formagest.formagest.backend.dto.request.CreateSessionRequest;
import com.formagest.formagest.backend.dto.request.UpdateSessionRequest;
import com.formagest.formagest.backend.dto.response.SessionListResponse;
import com.formagest.formagest.backend.dto.response.SessionResponse;
import com.formagest.formagest.backend.exception.BadRequestException;
import com.formagest.formagest.backend.exception.ConflictException;
import com.formagest.formagest.backend.exception.ResourceNotFoundException;
import com.formagest.formagest.backend.mapper.SessionMapper;
import com.formagest.formagest.backend.model.Formateur;
import com.formagest.formagest.backend.model.Formation;
import com.formagest.formagest.backend.model.Session;
import com.formagest.formagest.backend.model.enums.FormatFormation;
import com.formagest.formagest.backend.model.enums.StatutInscription;
import com.formagest.formagest.backend.model.enums.StatutSession;
import com.formagest.formagest.backend.repository.FormateurRepository;
import com.formagest.formagest.backend.repository.FormationRepository;
import com.formagest.formagest.backend.repository.GestionQueryRepository;
import com.formagest.formagest.backend.repository.InscriptionRepository;
import com.formagest.formagest.backend.repository.SessionRepository;
import com.formagest.formagest.backend.service.SessionService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.YearMonth;
import java.time.format.DateTimeParseException;
import java.util.*;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class SessionServiceImpl implements SessionService {

    private static final List<StatutSession> EN_COURS  = List.of(StatutSession.EN_COURS);
    private static final List<StatutSession> A_VENIR   = List.of(StatutSession.A_VENIR, StatutSession.CONFIRMEE);
    private static final List<StatutSession> TERMINEES = List.of(StatutSession.TERMINEE);
    private static final List<StatutSession> INACTIVES = List.of(StatutSession.ANNULEE, StatutSession.TERMINEE);
    private static final List<StatutSession> A_SUIVRE  =
            List.of(StatutSession.A_VENIR, StatutSession.EN_COURS, StatutSession.CONFIRMEE);

    private final SessionRepository      sessionRepository;
    private final InscriptionRepository  inscriptionRepository;
    private final FormationRepository    formationRepository;
    private final FormateurRepository    formateurRepository;
    private final GestionQueryRepository queries;
    private final SessionMapper          mapper;

    // ══════════════ Planning (existant, inchangé) ══════════════

    @Override
    public PageResponse<SessionResponse> findAll(Pageable pageable) {
        return PageResponse.from(sessionRepository.findAll(pageable).map(mapper::toResponse));
    }

    @Override
    public SessionResponse findById(Long id) {
        return sessionRepository.findById(id)
            .map(mapper::toResponse)
            .orElseThrow(() -> new ResourceNotFoundException("Session", id));
    }

    @Override
    public List<Map<String, Object>> getCalendarEvents(Integer mois, Integer annee) {
        int year  = annee != null ? annee  : LocalDate.now().getYear();
        int month = mois  != null ? mois   : LocalDate.now().getMonthValue();
        LocalDate debut = LocalDate.of(year, month, 1);
        LocalDate fin   = debut.withDayOfMonth(debut.lengthOfMonth());

        return sessionRepository
            .findByDateDebutBetweenOrderByDateDebut(debut, fin)
            .stream()
            .map(this::toCalendarEvent)
            .toList();
    }

    private Map<String, Object> toCalendarEvent(Session s) {
        // Couleur : bleu = présentiel, vert = à distance
        boolean presentiel = s.getFormation() != null &&
            s.getFormation().getFormat() == FormatFormation.PRESENTIEL;
        String color = presentiel ? "#2563eb" : "#059669";

        String titreFormation = s.getFormation() != null ? s.getFormation().getTitre() : s.getCode();
        String title = titreFormation + (s.getLieu() != null ? " · " + s.getLieu() : "");
        long inscritsValides = inscriptionRepository.countBySessionIdAndStatut(s.getId(), StatutInscription.VALIDEE);

        Map<String, Object> props = new LinkedHashMap<>();
        props.put("sessionId",      s.getId());
        props.put("code",           s.getCode());
        props.put("formationTitre", titreFormation);
        props.put("lieu",           s.getLieu() != null ? s.getLieu() + (s.getSalle() != null ? ", " + s.getSalle() : "") : "—");
        props.put("lieuNom",        s.getLieu() != null ? s.getLieu() : "");
        props.put("capacite",       s.getCapaciteMax());
        props.put("inscrits",       inscritsValides);
        props.put("statut",         s.getStatut().name());
        props.put("presentiel",     presentiel);
        props.put("dateDebut",      s.getDateDebut().toString());
        props.put("dateFin",        s.getDateFin().toString());
        props.put("heureDebut",     s.getHeureDebut() != null ? s.getHeureDebut().toString() : "09:00");
        props.put("heureFin",       s.getHeureFin() != null ? s.getHeureFin().toString() : "17:00");
        props.put("formateurId",    s.getFormateur() != null ? s.getFormateur().getId() : null);
        props.put("formateur",      s.getFormateur() != null ?
            s.getFormateur().getUser().getFirstName() + " " + s.getFormateur().getUser().getLastName() : "—");

        Map<String, Object> event = new LinkedHashMap<>();
        event.put("id",            s.getId().toString());
        event.put("title",         title);
        event.put("start",         s.getDateDebut().toString());
        // FullCalendar : end est exclusif, donc on ajoute 1 jour
        event.put("end",           s.getDateFin().plusDays(1).toString());
        event.put("color",         color);
        event.put("extendedProps", props);
        return event;
    }

    // ══════════════ Gestion des sessions (nouveau) ══════════════

    @Override
    public SessionListResponse search(String search, String mois, String lieu, StatutSession statut,
                                      String onglet, Pageable pageable) {
        YearMonth ym   = parseMonth(mois);
        LocalDate debut = ym != null ? ym.atDay(1)        : LocalDate.of(1900, 1, 1);
        LocalDate fin   = ym != null ? ym.atEndOfMonth()  : LocalDate.of(2999, 12, 31);

        // Statuts retenus = onglet ∩ filtre de statut
        List<StatutSession> base = switch (onglet == null ? "" : onglet) {
            case "en-cours"  -> EN_COURS;
            case "a-venir"   -> A_VENIR;
            case "terminees" -> TERMINEES;
            default          -> Arrays.asList(StatutSession.values());
        };
        List<StatutSession> statuts = statut == null ? base : (base.contains(statut) ? List.of(statut) : List.of());

        PageResponse<SessionResponse> page;
        if (statuts.isEmpty()) {
            page = PageResponse.from(new PageImpl<SessionResponse>(List.of(), pageable, 0));
        } else {
            page = PageResponse.from(
                    queries.searchSessions(GestionUtils.likePattern(search), debut, fin,
                                    GestionUtils.nullToEmpty(lieu), statuts, pageable)
                            .map(mapper::toResponse));
        }

        // Indicateurs : dépendent du mois seul (pas des autres filtres)
        List<Session> inPeriod = queries.findSessionsInPeriod(debut, fin);
        Map<Long, Long> validated = new HashMap<>();
        for (Object[] row : queries.countValidatedBySessionInPeriod(debut, fin, StatutInscription.VALIDEE)) {
            validated.put(((Number) row[0]).longValue(), ((Number) row[1]).longValue());
        }
        long inscrits = validated.values().stream().mapToLong(Long::longValue).sum();
        long places = inPeriod.stream()
                .filter(s -> !INACTIVES.contains(s.getStatut()))
                .mapToLong(s -> Math.max(s.getCapaciteMax() - validated.getOrDefault(s.getId(), 0L), 0L))
                .sum();

        var stats = new SessionListResponse.Stats(inPeriod.size(), inscrits, places);
        var tabs  = new SessionListResponse.Tabs(
                inPeriod.size(),
                queries.countSessionsInPeriod(debut, fin, EN_COURS),
                queries.countSessionsInPeriod(debut, fin, A_VENIR),
                queries.countSessionsInPeriod(debut, fin, TERMINEES));
        return new SessionListResponse(page, stats, tabs);
    }

    @Override
    public List<String> lieux() {
        return queries.findLieux();
    }

    @Override
    public List<SessionResponse> upcoming(int limit) {
        return queries.findUpcomingSessions(LocalDate.now(), A_SUIVRE, PageRequest.of(0, limit))
                .stream().map(mapper::toResponse).toList();
    }

    @Override
    @Transactional
    public SessionResponse create(CreateSessionRequest r) {
        Validated v = validate(r, null);
        String code = CodeGenerator.sessionCode(v.formation().getCode(), r.getDateDebut(),
                sessionRepository::existsByCode);

        Session session = Session.builder()
                .code(code)
                .formation(v.formation())
                .formateur(v.formateur())
                .dateDebut(r.getDateDebut())
                .dateFin(r.getDateFin())
                .heureDebut(v.heureDebut())
                .heureFin(v.heureFin())
                .lieu(GestionUtils.blankToNull(r.getLieu()))
                .salle(GestionUtils.blankToNull(r.getSalle()))
                .capaciteMax(r.getCapaciteMax())
                .statut(v.statut())
                .seuilReussite(v.seuil())
                .build();
        return mapper.toResponse(sessionRepository.save(session));
    }

    @Override
    @Transactional
    public SessionResponse update(Long id, UpdateSessionRequest r) {
        Session session = getOrThrow(id);
        Validated v = validate(r, id);

        long inscrits = inscriptionRepository.countBySessionIdAndStatut(id, StatutInscription.VALIDEE);
        if (r.getCapaciteMax() < inscrits) {
            throw new BadRequestException(
                    "La capacité ne peut pas être inférieure au nombre d'inscrits (" + inscrits + ")");
        }

        session.setFormation(v.formation());
        session.setFormateur(v.formateur());
        session.setDateDebut(r.getDateDebut());
        session.setDateFin(r.getDateFin());
        session.setHeureDebut(v.heureDebut());
        session.setHeureFin(v.heureFin());
        session.setLieu(GestionUtils.blankToNull(r.getLieu()));
        session.setSalle(GestionUtils.blankToNull(r.getSalle()));
        session.setCapaciteMax(r.getCapaciteMax());
        session.setStatut(v.statut());
        session.setSeuilReussite(v.seuil());
        return mapper.toResponse(sessionRepository.save(session));
    }

    @Override
    @Transactional
    public SessionResponse updateStatut(Long id, StatutSession statut) {
        Session session = getOrThrow(id);
        session.setStatut(statut);
        return mapper.toResponse(sessionRepository.save(session));
    }

    @Override
    @Transactional
    public void delete(Long id) {
        Session session = getOrThrow(id);
        if (queries.countInscriptionsBySession(id) > 0) {
            throw new ConflictException(
                    "Cette session a des inscriptions : annulez-la plutôt que de la supprimer.");
        }
        sessionRepository.delete(session);
    }

    // ══════════════ internes ══════════════

    private record Validated(Formation formation, Formateur formateur,
                             LocalTime heureDebut, LocalTime heureFin, StatutSession statut, int seuil) {}

    private Validated validate(CreateSessionRequest r, Long sessionId) {
        if (r.getDateFin().isBefore(r.getDateDebut())) {
            throw new BadRequestException("La date de fin doit être postérieure ou égale à la date de début");
        }
        LocalTime start = r.getHeureDebut() == null ? LocalTime.of(9, 0)  : r.getHeureDebut();
        LocalTime end   = r.getHeureFin()   == null ? LocalTime.of(17, 0) : r.getHeureFin();
        if (!end.isAfter(start)) {
            throw new BadRequestException("L'heure de fin doit être postérieure à l'heure de début");
        }
        Formation formation = formationRepository.findById(r.getFormationId())
                .orElseThrow(() -> new BadRequestException("Formation introuvable"));
        StatutSession statut = r.getStatut() == null ? StatutSession.A_VENIR : r.getStatut();

        Formateur formateur = null;
        if (r.getFormateurId() != null) {
            formateur = formateurRepository.findById(r.getFormateurId())
                    .orElseThrow(() -> new BadRequestException("Formateur introuvable"));
            if (!INACTIVES.contains(statut)) {
                long overlaps = queries.countOverlaps(formateur.getId(), r.getDateDebut(), r.getDateFin(),
                        INACTIVES, sessionId == null ? -1L : sessionId);
                if (overlaps > 0) {
                    throw new ConflictException("Ce formateur anime déjà une session sur cette période");
                }
            }
        }
        return new Validated(formation, formateur, start, end, statut,
                r.getSeuilReussite() == null ? 10 : r.getSeuilReussite());
    }

    private Session getOrThrow(Long id) {
        return sessionRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Session", id));
    }

    private static YearMonth parseMonth(String mois) {
        if (mois == null || mois.isBlank()) {
            return null;
        }
        try {
            return YearMonth.parse(mois.trim());
        } catch (DateTimeParseException ex) {
            throw new BadRequestException("Mois invalide (format attendu : AAAA-MM)");
        }
    }
}
