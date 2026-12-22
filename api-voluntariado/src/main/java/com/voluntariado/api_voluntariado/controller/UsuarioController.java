package com.voluntariado.api_voluntariado.controller;

import com.voluntariado.api_voluntariado.model.Rol;
import com.voluntariado.api_voluntariado.model.Usuario;
import com.voluntariado.api_voluntariado.repository.UsuarioRepository;
import com.voluntariado.api_voluntariado.security.JwtService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/usuarios")
public class UsuarioController {

    private final UsuarioRepository repository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    public UsuarioController(UsuarioRepository repository,
                             PasswordEncoder passwordEncoder,
                             JwtService jwtService) {
        this.repository = repository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
    }

    public record RegistroRequest(
            @NotBlank(message = "El nombre es obligatorio") String nombre,
            @Email(message = "Formato de correo inválido") @NotBlank(message = "El correo es obligatorio") String correo,
            @NotBlank(message = "La contraseña es obligatoria")
            @Size(min = 6, message = "La contraseña debe tener al menos 6 caracteres") String password
    ) {}

    public record LoginRequest(
            @Email(message = "Correo inválido") @NotBlank String correo,
            @NotBlank String password
    ) {}

    public record AuthResponse(String token, Usuario usuario) {}

    @PostMapping("/registro")
    public ResponseEntity<AuthResponse> registrar(@Valid @RequestBody RegistroRequest datos) {
        String correoNormalizado = datos.correo().trim().toLowerCase();
        if (repository.existsByCorreoIgnoreCase(correoNormalizado)) {
            throw new IllegalStateException("El correo ya se encuentra registrado");
        }

        Usuario nuevo = new Usuario();
        nuevo.setNombre(datos.nombre().trim());
        nuevo.setCorreo(correoNormalizado);
        nuevo.setPassword(passwordEncoder.encode(datos.password()));
        nuevo.setRol(Rol.VOLUNTARIO);

        Usuario guardado = repository.save(nuevo);
        String token = jwtService.generarToken(guardado);
        return ResponseEntity.status(HttpStatus.CREATED).body(new AuthResponse(token, guardado));
    }

    @PostMapping("/login")
    public ResponseEntity<?> login(@Valid @RequestBody LoginRequest credenciales) {
        return repository.findByCorreoIgnoreCase(credenciales.correo().trim())
                .filter(u -> passwordEncoder.matches(credenciales.password(), u.getPassword()))
                .<ResponseEntity<?>>map(u -> ResponseEntity.ok(new AuthResponse(jwtService.generarToken(u), u)))
                .orElse(ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                        .body(Map.of("error", "Credenciales inválidas")));
    }
}