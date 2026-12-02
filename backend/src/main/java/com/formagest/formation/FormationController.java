package com.formagest.formation;

import com.formagest.formation.FormationDtos.Formation;
import com.formagest.formation.FormationDtos.FormationPage;
import com.formagest.formation.FormationDtos.Request;
import com.formagest.formation.FormationDtos.StatutRequest;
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

@RestController
@RequestMapping("/api/formations")
public class FormationController {

    private final FormationService service;

    public FormationController(FormationService service) {
        this.service = service;
    }

    @GetMapping
    public FormationPage list(@RequestParam(required = false) String search,
                              @RequestParam(required = false) Long categorieId,
                              @RequestParam(required = false) Long formateurId,
                              @RequestParam(required = false) String statut,
                              @RequestParam(defaultValue = "0") int page,
                              @RequestParam(defaultValue = "8") int size) {
        return service.search(search, categorieId, formateurId, statut, page, size);
    }

    @GetMapping("/{id}")
    public Formation get(@PathVariable long id) {
        return service.get(id);
    }

    @PostMapping
    public ResponseEntity<Formation> create(@Valid @RequestBody Request request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.create(request));
    }

    @PutMapping("/{id}")
    public Formation update(@PathVariable long id, @Valid @RequestBody Request request) {
        return service.update(id, request);
    }

    @PatchMapping("/{id}/statut")
    public Formation updateStatut(@PathVariable long id, @Valid @RequestBody StatutRequest request) {
        return service.updateStatut(id, request.statut());
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable long id) {
        service.delete(id);
        return ResponseEntity.noContent().build();
    }
}
