package com.voluntariado.api_voluntariado.repository;

import com.voluntariado.api_voluntariado.model.Convocatoria;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;

public interface ConvocatoriaRepository extends MongoRepository<Convocatoria, String> {
    List<Convocatoria> findByCategoriaIgnoreCase(String categoria);
}