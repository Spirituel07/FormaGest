package com.formagest.formagest.backend.serviceimpl;

import com.formagest.formagest.backend.common.GestionUtils;
import com.formagest.formagest.backend.dto.request.CreateFormateurRequest;
import com.formagest.formagest.backend.dto.request.UpdateFormateurRequest;
import com.formagest.formagest.backend.dto.response.FormateurDetailResponse;
import com.formagest.formagest.backend.dto.response.FormateurResponse;
import com.formagest.formagest.backend.exception.BadRequestException;
import com.formagest.formagest.backend.exception.ConflictException;
import com.formagest.formagest.backend.exception.ResourceNotFoundException;
import com.formagest.formagest.backend.mapper.FormateurMapper;
import com.formagest.formagest.backend.model.Formateur;
import com.formagest.formagest.backend.model.Session;
import com.formagest.formagest.backend.model.User;
import com.formagest.formagest.backend.model.enums.Disponibilite;
import com.formagest.formagest.backend.model.enums.Role;
import com.formagest.formagest.backend.model.enums.StatutSession;
import com.formagest.formagest.backend.repository.FormateurRepository;
import com.formagest.formagest.backend.repository.GestionQueryRepository;
import com.formagest.formagest.backend.repository.UserRepository;
import com.formagest.formagest.backend.service.FormateurService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.Arrays;
import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class FormateurServiceImpl implements FormateurService {

    private static final List<StatutSession> A_SUIVRE =
            List.of(StatutSession.A_VENIR, StatutSession.EN_COURS, StatutSession.CONFIRMEE);

    private final FormateurRepository    formateurRepository;
    private final UserRepository         userRepository;
    private final GestionQueryRepository queries;
    private final FormateurMapper        mapper;
    private final PasswordEncoder        passwordEncoder;

    @Override
    public List<FormateurResponse> search(String search, String specialite, Disponibilite disponibilite) {
        var dispos = disponibilite == null ? Arrays.asList(Disponibilite.values()) : List.of(disponibilite);
        return queries.searchFormateurs(GestionUtils.likePattern(search),
                        GestionUtils.nullToEmpty(specialite), dispos)
                .stream().map(this::enrich).toList();
    }

    @Override
    public List<String> specialites() {
        return queries.findSpecialites();
    }

    @Override
    public FormateurResponse findById(Long id) {
        return enrich(getOrThrow(id));
    }

    @Override
    public FormateurDetailResponse detail(Long id) {
        Formateur formateur = getOrThrow(id);
        List<FormateurDetailResponse.SessionLigne> sessions = queries
                .findSessionsOfFormateur(id, PageRequest.of(0, 20)).stream()
                .map(s -> new FormateurDetailResponse.SessionLigne(
                        s.getId(), s.getCode(), s.getFormation().getTitre(),
                        s.getDateDebut(), s.getDateFin(), s.getLieu(), s.getStatut()))
                .toList();
        return new FormateurDetailResponse(enrich(formateur), sessions);
    }

    @Override
    @Transactional
    public FormateurResponse create(CreateFormateurRequest r) {
        if (r.getPassword() == null || r.getPassword().isBlank()) {
            throw new BadRequestException("Le mot de passe provisoire est obligatoire");
        }
        String email = r.getEmail().trim().toLowerCase();
        if (userRepository.existsByEmail(email)) {
            throw new ConflictException("Cet e-mail est déjà utilisé");
        }
        User user = userRepository.save(User.builder()
                .firstName(r.getFirstName().trim())
                .lastName(r.getLastName().trim())
                .email(email)
                .password(passwordEncoder.encode(r.getPassword()))
                .role(Role.FORMATEUR)
                .enabled(true)
                .build());

        Formateur formateur = formateurRepository.save(Formateur.builder()
                .user(user)
                .specialite(GestionUtils.blankToNull(r.getSpecialite()))
                .telephone(GestionUtils.blankToNull(r.getTelephone()))
                .disponibilite(r.getDisponibilite() == null ? Disponibilite.DISPONIBLE : r.getDisponibilite())
                .build());
        return enrich(formateur);
    }

    @Override
    @Transactional
    public FormateurResponse update(Long id, UpdateFormateurRequest r) {
        Formateur formateur = getOrThrow(id);
        User user = formateur.getUser();

        String email = r.getEmail().trim().toLowerCase();
        userRepository.findByEmail(email).ifPresent(other -> {
            if (!other.getId().equals(user.getId())) {
                throw new ConflictException("Cet e-mail est déjà utilisé");
            }
        });

        user.setFirstName(r.getFirstName().trim());
        user.setLastName(r.getLastName().trim());
        user.setEmail(email);
        if (r.getPassword() != null && !r.getPassword().isBlank()) {
            user.setPassword(passwordEncoder.encode(r.getPassword()));
        }
        userRepository.save(user);

        formateur.setSpecialite(GestionUtils.blankToNull(r.getSpecialite()));
        formateur.setTelephone(GestionUtils.blankToNull(r.getTelephone()));
        if (r.getDisponibilite() != null) {
            formateur.setDisponibilite(r.getDisponibilite());
        }
        return enrich(formateurRepository.save(formateur));
    }

    @Override
    @Transactional
    public void delete(Long id) {
        Formateur formateur = getOrThrow(id);
        User user = formateur.getUser();
        // Les formations et sessions sont conservées, sans formateur.
        queries.detachFormateurFromFormations(id);
        queries.detachFormateurFromSessions(id);
        formateurRepository.delete(formateur);
        formateurRepository.flush();
        userRepository.delete(user);
    }

    // ── internes ─────────────────────────────────────────────
    private Formateur getOrThrow(Long id) {
        return formateurRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Formateur", id));
    }

    private FormateurResponse enrich(Formateur f) {
        List<Session> next = queries.findNextSessionsOfFormateur(
                f.getId(), LocalDate.now(), A_SUIVRE, PageRequest.of(0, 1));
        FormateurResponse.ProchaineSession prochaine = next.isEmpty() ? null
                : new FormateurResponse.ProchaineSession(
                        next.get(0).getId(), next.get(0).getFormation().getTitre(),
                        next.get(0).getDateDebut(), next.get(0).getDateFin(), next.get(0).getLieu());
        return mapper.toResponse(f).withStats(queries.countFormationsByFormateur(f.getId()), prochaine);
    }
}
