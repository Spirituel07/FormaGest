package com.formagest.formagest.backend.serviceimpl;

import com.formagest.formagest.backend.common.PageResponse;
import com.formagest.formagest.backend.dto.response.SessionResponse;
import com.formagest.formagest.backend.exception.ResourceNotFoundException;
import com.formagest.formagest.backend.model.Session;
import com.formagest.formagest.backend.model.enums.FormatFormation;
import com.formagest.formagest.backend.repository.SessionRepository;
import com.formagest.formagest.backend.service.SessionService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.*;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class SessionServiceImpl implements SessionService {

    private final SessionRepository sessionRepository;

    @Override
    public PageResponse<SessionResponse> findAll(Pageable pageable) {
        return PageResponse.from(sessionRepository.findAll(pageable).map(this::toResponse));
    }

    @Override
    public SessionResponse findById(Long id) {
        return sessionRepository.findById(id)
            .map(this::toResponse)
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

    // ── Helpers ──────────────────────────────────────────────────

    private Map<String, Object> toCalendarEvent(Session s) {
        // Couleur : bleu = présentiel, vert = à distance
        boolean presentiel = s.getFormation() != null &&
            s.getFormation().getFormat() == FormatFormation.PRESENTIEL;
        String color = presentiel ? "#3b82f6" : "#22c55e";

        String title = (s.getFormation() != null ? s.getFormation().getTitre() : s.getCode())
            + (s.getLieu() != null ? " · " + s.getLieu() : "");

        Map<String, Object> props = new LinkedHashMap<>();
        props.put("sessionId",  s.getId());
        props.put("code",       s.getCode());
        props.put("lieu",       s.getLieu() != null ? s.getLieu() + (s.getSalle() != null ? ", " + s.getSalle() : "") : "—");
        props.put("capacite",   s.getCapaciteMax());
        props.put("statut",     s.getStatut().name());
        props.put("formateur",  s.getFormateur() != null ?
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

    private SessionResponse toResponse(Session s) {
        // Mapper manuel simple (le binôme pourra utiliser MapStruct si il préfère)
        return new SessionResponse(
            s.getId(), s.getCode(),
            null, // formation — binôme complétera avec FormationMapper
            null, // formateur — binôme complétera avec FormateurMapper
            s.getDateDebut(), s.getDateFin(),
            s.getHeureDebut(), s.getHeureFin(),
            s.getLieu(), s.getSalle(),
            s.getCapaciteMax(), 0,
            s.getStatut(), s.getSeuilReussite(),
            s.getCreatedAt()
        );
    }
}
