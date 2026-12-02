package com.formagest.session;

import com.formagest.session.SessionDtos.Request;
import com.formagest.session.SessionDtos.Session;
import com.formagest.session.SessionDtos.SessionPage;
import com.formagest.session.SessionDtos.StatutRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/sessions")
public class SessionController {

    private final SessionService service;

    public SessionController(SessionService service) {
        this.service = service;
    }

    @GetMapping
    public SessionPage list(@RequestParam(required = false) String search,
                            @RequestParam(required = false) String mois,
                            @RequestParam(required = false) String lieu,
                            @RequestParam(required = false) String statut,
                            @RequestParam(required = false) String onglet,
                            @RequestParam(defaultValue = "0") int page,
                            @RequestParam(defaultValue = "10") int size) {
        return service.search(search, mois, lieu, statut, onglet, page, size);
    }

    @GetMapping("/lieux")
    public List<String> lieux() {
        return service.lieux();
    }

    @GetMapping("/{id}")
    public Session get(@PathVariable long id) {
        return service.get(id);
    }

    @PostMapping
    public ResponseEntity<Session> create(@Valid @RequestBody Request request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.create(request));
    }

    @PutMapping("/{id}")
    public Session update(@PathVariable long id, @Valid @RequestBody Request request) {
        return service.update(id, request);
    }

    @PatchMapping("/{id}/statut")
    public Session updateStatut(@PathVariable long id, @Valid @RequestBody StatutRequest request) {
        return service.updateStatut(id, request.statut());
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable long id) {
        service.delete(id);
        return ResponseEntity.noContent().build();
    }
}
