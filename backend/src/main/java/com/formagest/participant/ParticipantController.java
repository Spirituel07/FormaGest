package com.formagest.participant;

import com.formagest.participant.ParticipantDtos.Dossier;
import com.formagest.participant.ParticipantDtos.Participant;
import com.formagest.participant.ParticipantDtos.ParticipantPage;
import com.formagest.participant.ParticipantDtos.Request;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/participants")
public class ParticipantController {

    private final ParticipantService service;

    public ParticipantController(ParticipantService service) {
        this.service = service;
    }

    @GetMapping
    public ParticipantPage list(@RequestParam(required = false) String search,
                                @RequestParam(required = false) Long entrepriseId,
                                @RequestParam(required = false) String statut,
                                @RequestParam(defaultValue = "0") int page,
                                @RequestParam(defaultValue = "8") int size) {
        return service.search(search, entrepriseId, statut, page, size);
    }

    @GetMapping("/{id}")
    public Dossier dossier(@PathVariable long id) {
        return service.dossier(id);
    }

    @PostMapping
    public ResponseEntity<Participant> create(@Valid @RequestBody Request request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.create(request));
    }

    @PutMapping("/{id}")
    public Participant update(@PathVariable long id, @Valid @RequestBody Request request) {
        return service.update(id, request);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable long id) {
        service.delete(id);
        return ResponseEntity.noContent().build();
    }
}
