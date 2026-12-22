package com.voluntariado.api_voluntariado.security;

import com.voluntariado.api_voluntariado.model.Rol;

public record AuthenticatedUser(String id, String correo, Rol rol) {}