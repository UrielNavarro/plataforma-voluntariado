package com.voluntariado.api_voluntariado.repository;

import com.voluntariado.api_voluntariado.model.Inscripcion;
import org.springframework.data.mongodb.repository.MongoRepository;

public interface InscripcionRepository extends MongoRepository<Inscripcion, String> {
    boolean existsByConvocatoriaIdAndUsuarioId(String convocatoriaId, String usuarioId);
    long deleteByConvocatoriaIdAndUsuarioId(String convocatoriaId, String usuarioId);
    void deleteByConvocatoriaId(String convocatoriaId);
}