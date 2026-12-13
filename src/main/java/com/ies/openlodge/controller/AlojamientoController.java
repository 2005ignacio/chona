package com.ies.openlodge.controller;

import com.ies.openlodge.dto.AlojamientoRequest;
import com.ies.openlodge.dto.ServiciosAlojamientoRequest;
import com.ies.openlodge.model.Alojamiento;
import com.ies.openlodge.service.AlojamientoService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.util.List;

@RestController
@RequestMapping("/api/alojamientos")
@RequiredArgsConstructor
public class AlojamientoController {

    private final AlojamientoService alojamientoService;

    @GetMapping
    public ResponseEntity<List<Alojamiento>> listar(
            @RequestParam(required = false) String ciudad,
            @RequestParam(required = false) Integer capacidad,
            @RequestParam(required = false) BigDecimal precioMax,
            @RequestParam(required = false) String servicio) {
        return ResponseEntity.ok(alojamientoService.listar(ciudad, capacidad, precioMax, servicio));
    }

    @GetMapping("/{id}")
    public ResponseEntity<Alojamiento> obtener(@PathVariable Long id) {
        return ResponseEntity.ok(alojamientoService.obtener(id));
    }

    @GetMapping("/anfitrion/{idAnfitrion}")
    public ResponseEntity<List<Alojamiento>> listarPorAnfitrion(
            @PathVariable Long idAnfitrion,
            @RequestHeader(value = "X-Usuario-Id", required = false) Long idActor) {
        return ResponseEntity.ok(alojamientoService.listarPorAnfitrion(idAnfitrion, idActor));
    }

    @PostMapping
    public ResponseEntity<Alojamiento> crear(
            @RequestHeader(value = "X-Usuario-Id", required = false) Long idActor,
            @Valid @RequestBody AlojamientoRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(alojamientoService.crear(request, idActor));
    }

    @PutMapping("/{id}")
    public ResponseEntity<Alojamiento> actualizar(
            @PathVariable Long id,
            @RequestHeader(value = "X-Usuario-Id", required = false) Long idActor,
            @Valid @RequestBody AlojamientoRequest request) {
        return ResponseEntity.ok(alojamientoService.actualizar(id, request, idActor));
    }

    @PutMapping("/{id}/servicios")
    public ResponseEntity<Alojamiento> actualizarServicios(
            @PathVariable Long id,
            @RequestHeader(value = "X-Usuario-Id", required = false) Long idActor,
            @RequestBody ServiciosAlojamientoRequest request) {
        return ResponseEntity.ok(alojamientoService.actualizarServicios(id, request, idActor));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Alojamiento> darDeBaja(
            @PathVariable Long id,
            @RequestHeader(value = "X-Usuario-Id", required = false) Long idActor) {
        return ResponseEntity.ok(alojamientoService.darDeBaja(id, idActor));
    }

    @PutMapping("/{id}/reactivar")
    public ResponseEntity<Alojamiento> reactivar(
            @PathVariable Long id,
            @RequestHeader(value = "X-Usuario-Id", required = false) Long idActor) {
        return ResponseEntity.ok(alojamientoService.reactivar(id, idActor));
    }
}
