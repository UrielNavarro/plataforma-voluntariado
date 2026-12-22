package com.voluntariado.api_voluntariado.model;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.mapping.Field;

import java.time.Instant;

@Document(collection = "inscripciones")
@CompoundIndex(
        name = "uk_convocatoria_usuario",
        def = "{'convocatoria_id': 1, 'usuario_id': 1}",
        unique = true
)
public class Inscripcion {

    @Id
    private String id;

    @Field("convocatoria_id")
    private String convocatoriaId;

    @Field("usuario_id")
    private String usuarioId;

    @Field("fecha_inscripcion")
    private Instant fechaInscripcion;

    public Inscripcion() {}

    public Inscripcion(String convocatoriaId, String usuarioId, Instant fechaInscripcion) {
        this.convocatoriaId = convocatoriaId;
        this.usuarioId = usuarioId;
        this.fechaInscripcion = fechaInscripcion;
    }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getConvocatoriaId() { return convocatoriaId; }
    public void setConvocatoriaId(String convocatoriaId) { this.convocatoriaId = convocatoriaId; }
    public String getUsuarioId() { return usuarioId; }
    public void setUsuarioId(String usuarioId) { this.usuarioId = usuarioId; }
    public Instant getFechaInscripcion() { return fechaInscripcion; }
    public void setFechaInscripcion(Instant fechaInscripcion) { this.fechaInscripcion = fechaInscripcion; }
}