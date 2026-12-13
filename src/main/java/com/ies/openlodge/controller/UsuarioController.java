package com.ies.openlodge.controller;

import com.ies.openlodge.dto.ActualizarPerfilRequest;
import com.ies.openlodge.model.Usuario;
import com.ies.openlodge.service.UsuarioService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api/usuarios")
@RequiredArgsConstructor
public class UsuarioController {

    private final UsuarioService usuarioService;

    @GetMapping("/{id}")
    public ResponseEntity<Usuario> obtener(@PathVariable Long id) {
        return ResponseEntity.ok(usuarioService.obtenerPorId(id));
    }

    @PutMapping("/{id}")
    public ResponseEntity<Usuario> actualizar(
            @PathVariable Long id,
            @RequestHeader(value = "X-Usuario-Id", required = false) Long idActor,
            @Valid @RequestBody ActualizarPerfilRequest request) {
        return ResponseEntity.ok(usuarioService.actualizarPerfil(id, idActor, request));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Map<String, String>> darDeBaja(
            @PathVariable Long id,
            @RequestHeader(value = "X-Usuario-Id", required = false) Long idActor) {
        usuarioService.darDeBaja(id, idActor);
        return ResponseEntity.ok(Map.of("mensaje", "Cuenta dada de baja correctamente"));
    }
}
