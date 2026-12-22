package com.voluntariado.api_voluntariado.model;

import jakarta.validation.constraints.NotBlank;

public class Ubicacion {

    @NotBlank(message = "La ciudad es obligatoria")
    private String ciudad;

    @NotBlank(message = "El estado es obligatorio")
    private String estado;

    public Ubicacion() {}

    public Ubicacion(String ciudad, String estado) {
        this.ciudad = ciudad;
        this.estado = estado;
    }

    public String getCiudad() { return ciudad; }
    public void setCiudad(String ciudad) { this.ciudad = ciudad; }
    public String getEstado() { return estado; }
    public void setEstado(String estado) { this.estado = estado; }
}