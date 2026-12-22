package com.voluntariado.api_voluntariado.controller;

import com.voluntariado.api_voluntariado.model.Convocatoria;
import com.voluntariado.api_voluntariado.model.Inscripcion;
import com.voluntariado.api_voluntariado.repository.ConvocatoriaRepository;
import com.voluntariado.api_voluntariado.repository.InscripcionRepository;
import com.voluntariado.api_voluntariado.security.AuthenticatedUser;
import jakarta.validation.Valid;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.data.mongodb.core.FindAndModifyOptions;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/convocatorias")
public class ConvocatoriaController {

    private final ConvocatoriaRepository repository;
    private final InscripcionRepository inscripcionRepository;
    private final MongoTemplate mongoTemplate;

    public ConvocatoriaController(ConvocatoriaRepository repository,
                                  InscripcionRepository inscripcionRepository,
                                  MongoTemplate mongoTemplate) {
        this.repository = repository;
        this.inscripcionRepository = inscripcionRepository;
        this.mongoTemplate = mongoTemplate;
    }

    @GetMapping
    public List<Convocatoria> listarTodas() {
        return repository.findAll();
    }

    @GetMapping("/{id}")
    public ResponseEntity<Convocatoria> obtenerPorId(@PathVariable String id) {
        return repository.findById(id)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @GetMapping("/categoria/{categoria}")
    public List<Convocatoria> listarPorCategoria(@PathVariable String categoria) {
        return repository.findByCategoriaIgnoreCase(categoria);
    }

    @PostMapping
    public ResponseEntity<Convocatoria> crear(@Valid @RequestBody Convocatoria convocatoria) {
        convocatoria.setId(null);
        convocatoria.setVoluntariosRegistrados(0);
        return ResponseEntity.status(HttpStatus.CREATED).body(repository.save(convocatoria));
    }

    @PutMapping("/{id}")
    public ResponseEntity<Convocatoria> actualizar(@PathVariable String id,
                                                   @Valid @RequestBody Convocatoria datos) {
        return repository.findById(id)
                .map(existente -> {
                    if (datos.getVoluntariosRequeridos() < existente.getVoluntariosRegistrados()) {
                        throw new IllegalStateException("El cupo requerido no puede ser menor a los voluntarios ya inscritos");
                    }
                    datos.setId(existente.getId());
                    datos.setVoluntariosRegistrados(existente.getVoluntariosRegistrados());
                    return ResponseEntity.ok(repository.save(datos));
                })
                .orElse(ResponseEntity.notFound().build());
    }

    @GetMapping("/{id}/inscripcion")
    public ResponseEntity<Map<String, Boolean>> estadoInscripcion(
            @PathVariable String id,
            @AuthenticationPrincipal AuthenticatedUser authUser) {

        if (!repository.existsById(id)) {
            return ResponseEntity.notFound().build();
        }

        boolean inscrito = inscripcionRepository
                .existsByConvocatoriaIdAndUsuarioId(id, authUser.id());

        return ResponseEntity.ok(Map.of("inscrito", inscrito));
    }

    /**
     * Inserta primero en la colección con índice único compuesto y luego incrementa el cupo
     * de forma atómica para evitar sobreinscripción o duplicados ante concurrencia.
     */
    @PostMapping("/{id}/inscripcion")
    public ResponseEntity<Convocatoria> inscribir(
            @PathVariable String id,
            @AuthenticationPrincipal AuthenticatedUser authUser) {
        Convocatoria convocatoria = repository.findById(id).orElse(null);
        if (convocatoria == null) {
            return ResponseEntity.notFound().build();
        }
        if (!"abierta".equalsIgnoreCase(convocatoria.getEstado())) {
            throw new IllegalStateException("La convocatoria se encuentra cerrada");
        }
        if (convocatoria.getVoluntariosRegistrados() >= convocatoria.getVoluntariosRequeridos()) {
            throw new IllegalStateException("El cupo de voluntarios está lleno");
        }

        try {
            inscripcionRepository.save(new Inscripcion(id, authUser.id(), Instant.now()));
        } catch (DuplicateKeyException ex) {
            throw new IllegalStateException("Ya estás inscrito en esta convocatoria");
        }

        Query queryCupo = Query.query(Criteria.where("_id").is(id)
                .and("estado").is("abierta")
                .and("voluntarios_registrados").lt(convocatoria.getVoluntariosRequeridos()));
        Convocatoria actualizada = mongoTemplate.findAndModify(
                queryCupo,
                new Update().inc("voluntarios_registrados", 1),
                FindAndModifyOptions.options().returnNew(true),
                Convocatoria.class
        );

        if (actualizada == null) {
            inscripcionRepository.deleteByConvocatoriaIdAndUsuarioId(id, authUser.id());
            throw new IllegalStateException("El cupo se agotó o la convocatoria fue cerrada");
        }

        if (actualizada.getVoluntariosRegistrados() >= actualizada.getVoluntariosRequeridos()) {
            mongoTemplate.updateFirst(
                    Query.query(Criteria.where("_id").is(id)),
                    Update.update("estado", "cerrada"),
                    Convocatoria.class
            );
            actualizada.setEstado("cerrada");
        }

        return ResponseEntity.status(HttpStatus.CREATED).body(actualizada);
    }

    /**
     * Cancela la inscripción del usuario autenticado, descuenta el cupo y reabre la convocatoria
     * si estaba cerrada por haber alcanzado el límite.
     */
    @DeleteMapping("/{id}/inscripcion")
    public ResponseEntity<Convocatoria> cancelarInscripcion(
            @PathVariable String id,
            @AuthenticationPrincipal AuthenticatedUser authUser) {
        if (!repository.existsById(id)) {
            return ResponseEntity.notFound().build();
        }

        long eliminadas = inscripcionRepository.deleteByConvocatoriaIdAndUsuarioId(id, authUser.id());
        if (eliminadas == 0) {
            throw new IllegalStateException("No cuentas con una inscripción activa en esta convocatoria");
        }

        Query query = Query.query(Criteria.where("_id").is(id).and("voluntarios_registrados").gt(0));
        Convocatoria actualizada = mongoTemplate.findAndModify(
                query,
                new Update().inc("voluntarios_registrados", -1),
                FindAndModifyOptions.options().returnNew(true),
                Convocatoria.class
        );

        if (actualizada == null) {
            actualizada = repository.findById(id).orElseThrow();
        } else if ("cerrada".equalsIgnoreCase(actualizada.getEstado())
                && actualizada.getVoluntariosRegistrados() < actualizada.getVoluntariosRequeridos()) {
            mongoTemplate.updateFirst(
                    Query.query(Criteria.where("_id").is(id)),
                    Update.update("estado", "abierta"),
                    Convocatoria.class
            );
            actualizada.setEstado("abierta");
        }

        return ResponseEntity.ok(actualizada);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> eliminar(@PathVariable String id) {
        if (!repository.existsById(id)) {
            return ResponseEntity.notFound().build();
        }
        inscripcionRepository.deleteByConvocatoriaId(id);
        repository.deleteById(id);
        return ResponseEntity.noContent().build();
    }
}