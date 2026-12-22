package com.voluntariado.api_voluntariado.model;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.mapping.Field;

@Document(collection = "convocatorias")
public class Convocatoria {

    @Id
    private String id;

    @NotBlank(message = "El título es obligatorio")
    private String titulo;

    @NotBlank(message = "La descripción es obligatoria")
    private String descripcion;

    @NotBlank(message = "La organización es obligatoria")
    private String organizacion;

    @Indexed
    @NotBlank(message = "La categoría es obligatoria")
    private String categoria;

    @Valid
    @NotNull(message = "La ubicación es obligatoria")
    private Ubicacion ubicacion;

    @NotBlank(message = "La fecha es obligatoria")
    private String fecha;

    @Field("duracion_horas")
    @JsonProperty("duracion_horas")
    @Positive(message = "La duración debe ser mayor a 0 horas")
    private int duracionHoras;

    @Field("voluntarios_requeridos")
    @JsonProperty("voluntarios_requeridos")
    @Positive(message = "Debe requerir al menos 1 voluntario")
    private int voluntariosRequeridos;

    @Field("voluntarios_registrados")
    @JsonProperty("voluntarios_registrados")
    @Min(value = 0, message = "Los voluntarios registrados no pueden ser negativos")
    private int voluntariosRegistrados;

    @Indexed
    @NotBlank(message = "El estado es obligatorio")
    private String estado;

    public Convocatoria() {}

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getTitulo() { return titulo; }
    public void setTitulo(String titulo) { this.titulo = titulo; }
    public String getDescripcion() { return descripcion; }
    public void setDescripcion(String descripcion) { this.descripcion = descripcion; }
    public String getOrganizacion() { return organizacion; }
    public void setOrganizacion(String organizacion) { this.organizacion = organizacion; }
    public String getCategoria() { return categoria; }
    public void setCategoria(String categoria) { this.categoria = categoria; }
    public Ubicacion getUbicacion() { return ubicacion; }
    public void setUbicacion(Ubicacion ubicacion) { this.ubicacion = ubicacion; }
    public String getFecha() { return fecha; }
    public void setFecha(String fecha) { this.fecha = fecha; }
    public int getDuracionHoras() { return duracionHoras; }
    public void setDuracionHoras(int duracionHoras) { this.duracionHoras = duracionHoras; }
    public int getVoluntariosRequeridos() { return voluntariosRequeridos; }
    public void setVoluntariosRequeridos(int voluntariosRequeridos) { this.voluntariosRequeridos = voluntariosRequeridos; }
    public int getVoluntariosRegistrados() { return voluntariosRegistrados; }
    public void setVoluntariosRegistrados(int voluntariosRegistrados) { this.voluntariosRegistrados = voluntariosRegistrados; }
    public String getEstado() { return estado; }
    public void setEstado(String estado) { this.estado = estado; }
}