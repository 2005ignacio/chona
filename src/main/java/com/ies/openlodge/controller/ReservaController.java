package com.ies.openlodge.controller;

import com.ies.openlodge.dto.ModificarReservaRequest;
import com.ies.openlodge.dto.ReservaRequest;
import com.ies.openlodge.model.Alojamiento;
import com.ies.openlodge.model.Reserva;
import com.ies.openlodge.service.ReservaService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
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

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/reservas")
@RequiredArgsConstructor
public class ReservaController {

    private final ReservaService reservaService;

    @PostMapping
    public ResponseEntity<Reserva> crear(
            @RequestHeader(value = "X-Usuario-Id", required = false) Long idActor,
            @Valid @RequestBody ReservaRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(reservaService.crear(request, idActor));
    }

    @GetMapping("/{id}")
    public ResponseEntity<Reserva> obtener(
            @PathVariable Long id,
            @RequestHeader(value = "X-Usuario-Id", required = false) Long idActor) {
        return ResponseEntity.ok(reservaService.obtener(id, idActor));
    }

    @GetMapping
    public ResponseEntity<List<Reserva>> listarTodas(
            @RequestHeader(value = "X-Usuario-Id", required = false) Long idActor) {
        return ResponseEntity.ok(reservaService.listarTodas(idActor));
    }

    @GetMapping("/huesped/{idHuesped}")
    public ResponseEntity<List<Reserva>> listarPorHuesped(
            @PathVariable Long idHuesped,
            @RequestHeader(value = "X-Usuario-Id", required = false) Long idActor) {
        return ResponseEntity.ok(reservaService.listarPorHuesped(idHuesped, idActor));
    }

    @GetMapping("/anfitrion/{idAnfitrion}")
    public ResponseEntity<List<Reserva>> listarPorAnfitrion(
            @PathVariable Long idAnfitrion,
            @RequestHeader(value = "X-Usuario-Id", required = false) Long idActor) {
        return ResponseEntity.ok(reservaService.listarPorAnfitrion(idAnfitrion, idActor));
    }

    @PutMapping("/{id}")
    public ResponseEntity<Reserva> modificar(
            @PathVariable Long id,
            @RequestHeader(value = "X-Usuario-Id", required = false) Long idActor,
            @Valid @RequestBody ModificarReservaRequest request) {
        return ResponseEntity.ok(reservaService.modificar(id, request, idActor));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Reserva> cancelar(
            @PathVariable Long id,
            @RequestHeader(value = "X-Usuario-Id", required = false) Long idActor) {
        return ResponseEntity.ok(reservaService.cancelar(id, idActor));
    }

    @GetMapping("/disponibilidad")
    public ResponseEntity<Map<String, Object>> disponibilidad(
            @RequestParam Long alojamientoId,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate desde,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hasta) {
        return ResponseEntity.ok(Map.of("disponible", reservaService.estaDisponible(alojamientoId, desde, hasta)));
    }

    @GetMapping("/ocupadas/{idAlojamiento}")
    public ResponseEntity<List<Reserva>> ocupadas(@PathVariable Long idAlojamiento) {
        return ResponseEntity.ok(reservaService.ocupadas(idAlojamiento));
    }

    @GetMapping("/alojamientos-disponibles")
    public ResponseEntity<List<Alojamiento>> alojamientosDisponibles(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate desde,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hasta) {
        return ResponseEntity.ok(reservaService.alojamientosDisponibles(desde, hasta));
    }
}
