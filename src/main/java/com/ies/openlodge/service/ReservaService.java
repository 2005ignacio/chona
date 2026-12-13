package com.ies.openlodge.service;

import com.ies.openlodge.dto.ModificarReservaRequest;
import com.ies.openlodge.dto.ReservaRequest;
import com.ies.openlodge.exception.AccesoDenegadoException;
import com.ies.openlodge.exception.ConflictoException;
import com.ies.openlodge.exception.RecursoNoEncontradoException;
import com.ies.openlodge.exception.ReglaNegocioException;
import com.ies.openlodge.model.Alojamiento;
import com.ies.openlodge.model.Reserva;
import com.ies.openlodge.model.Usuario;
import com.ies.openlodge.model.enums.EstadoReserva;
import com.ies.openlodge.model.enums.Rol;
import com.ies.openlodge.repository.ReservaRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.temporal.ChronoUnit;
import java.util.List;

@Service
@RequiredArgsConstructor
public class ReservaService {

    private static final List<EstadoReserva> ESTADOS_ACTIVOS = List.of(
            EstadoReserva.CONFIRMADA,
            EstadoReserva.MODIFICADA
    );

    private final ReservaRepository reservaRepository;
    private final AlojamientoService alojamientoService;
    private final UsuarioService usuarioService;

    @Value("${openlodge.estadia-maxima-dias}")
    private int estadiaMaximaDias;

    @Value("${openlodge.plazo-gestion-horas}")
    private long plazoGestionHoras;

    @Value("${openlodge.checkin-hora}")
    private String checkinHora;

    @Transactional
    public Reserva crear(ReservaRequest request, Long idActor) {
        Usuario huesped = usuarioService.exigirRol(idActor, Rol.HUESPED);
        int noches = validarFechas(request.getFechaDesde(), request.getFechaHasta());
        Alojamiento alojamiento = alojamientoService.obtenerParaReserva(request.getAlojamientoId());

        verificarDisponibilidad(alojamiento.getId(), request.getFechaDesde(), request.getFechaHasta(), null);

        Reserva reserva = new Reserva();
        reserva.setAlojamiento(alojamiento);
        reserva.setHuesped(huesped);
        reserva.setFechaDesde(request.getFechaDesde());
        reserva.setFechaHasta(request.getFechaHasta());
        reserva.setNoches(noches);
        reserva.setMontoTotal(alojamiento.getPrecioNoche().multiply(BigDecimal.valueOf(noches)));
        reserva.setEstado(EstadoReserva.CONFIRMADA);
        reserva.setFechaCreacion(LocalDateTime.now());
        return reservaRepository.save(reserva);
    }

    public Reserva obtener(Long id, Long idActor) {
        actualizarVencidas();
        Reserva reserva = buscar(id);
        Usuario actor = usuarioService.obtenerActor(idActor);
        if (!esHuespedOAnfitrion(reserva, actor)) {
            throw new AccesoDenegadoException("No tiene permiso para ver esta reserva");
        }
        return reserva;
    }

    public List<Reserva> listarTodas(Long idActor) {
        usuarioService.exigirRol(idActor, Rol.ADMIN);
        actualizarVencidas();
        return reservaRepository.findAllByOrderByFechaCreacionDesc();
    }

    public List<Reserva> listarPorHuesped(Long idHuesped, Long idActor) {
        Usuario actor = usuarioService.obtenerActor(idActor);
        if (!actor.getId().equals(idHuesped) && actor.getRol() != Rol.ADMIN) {
            throw new AccesoDenegadoException("No tiene permiso para ver estas reservas");
        }
        actualizarVencidas();
        return reservaRepository.findByHuespedIdOrderByFechaCreacionDesc(idHuesped);
    }

    public List<Reserva> listarPorAnfitrion(Long idAnfitrion, Long idActor) {
        Usuario actor = usuarioService.obtenerActor(idActor);
        if (!actor.getId().equals(idAnfitrion) && actor.getRol() != Rol.ADMIN) {
            throw new AccesoDenegadoException("No tiene permiso para ver estas reservas");
        }
        actualizarVencidas();
        return reservaRepository.findByAlojamientoAnfitrionIdOrderByFechaCreacionDesc(idAnfitrion);
    }

    @Transactional
    public Reserva modificar(Long id, ModificarReservaRequest request, Long idActor) {
        Reserva reserva = buscar(id);
        Usuario actor = usuarioService.obtenerActor(idActor);
        if (!reserva.getHuesped().getId().equals(actor.getId())) {
            throw new AccesoDenegadoException("No tiene permiso para modificar esta reserva");
        }
        if (!ESTADOS_ACTIVOS.contains(reserva.getEstado())) {
            throw new ConflictoException("Solo se pueden modificar reservas CONFIRMADAS o MODIFICADAS");
        }
        verificarPlazoGestion(reserva);

        int noches = validarFechas(request.getFechaDesde(), request.getFechaHasta());
        Alojamiento alojamiento = alojamientoService.obtenerParaReserva(reserva.getAlojamiento().getId());
        verificarDisponibilidad(alojamiento.getId(), request.getFechaDesde(), request.getFechaHasta(), reserva.getId());

        reserva.setFechaDesde(request.getFechaDesde());
        reserva.setFechaHasta(request.getFechaHasta());
        reserva.setNoches(noches);
        reserva.setMontoTotal(alojamiento.getPrecioNoche().multiply(BigDecimal.valueOf(noches)));
        reserva.setEstado(EstadoReserva.MODIFICADA);
        return reservaRepository.save(reserva);
    }

    @Transactional
    public Reserva cancelar(Long id, Long idActor) {
        Reserva reserva = buscar(id);
        Usuario actor = usuarioService.obtenerActor(idActor);
        if (!reserva.getHuesped().getId().equals(actor.getId())) {
            throw new AccesoDenegadoException("No tiene permiso para cancelar esta reserva");
        }
        if (!ESTADOS_ACTIVOS.contains(reserva.getEstado())) {
            throw new ConflictoException("Solo se pueden cancelar reservas CONFIRMADAS o MODIFICADAS");
        }
        verificarPlazoGestion(reserva);

        reserva.setEstado(EstadoReserva.CANCELADA);
        return reservaRepository.save(reserva);
    }

    public boolean estaDisponible(Long alojamientoId, LocalDate desde, LocalDate hasta) {
        alojamientoService.obtener(alojamientoId);
        validarFechas(desde, hasta);
        return reservaRepository.contarSolapamientos(alojamientoId, desde, hasta, ESTADOS_ACTIVOS, -1L) == 0;
    }

    public List<Reserva> ocupadas(Long alojamientoId) {
        alojamientoService.obtener(alojamientoId);
        return reservaRepository.findByAlojamientoIdAndEstadoInOrderByFechaDesdeAsc(alojamientoId, ESTADOS_ACTIVOS);
    }

    public List<Alojamiento> alojamientosDisponibles(LocalDate desde, LocalDate hasta) {
        validarFechas(desde, hasta);
        return alojamientoService.listar(null, null, null, null).stream()
                .filter(a -> reservaRepository.contarSolapamientos(a.getId(), desde, hasta, ESTADOS_ACTIVOS, -1L) == 0)
                .toList();
    }

    private Reserva buscar(Long id) {
        return reservaRepository.findById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("Reserva no encontrada"));
    }

    private int validarFechas(LocalDate desde, LocalDate hasta) {
        if (desde == null || hasta == null) {
            throw new ReglaNegocioException("Debe seleccionar la fecha de ingreso y la fecha de salida");
        }
        if (desde.isBefore(LocalDate.now())) {
            throw new ReglaNegocioException("La fecha de ingreso no puede ser anterior al día de hoy");
        }
        if (!hasta.isAfter(desde)) {
            throw new ReglaNegocioException("La fecha de salida debe ser posterior a la fecha de ingreso");
        }

        long noches = ChronoUnit.DAYS.between(desde, hasta);
        if (noches > estadiaMaximaDias) {
            throw new ReglaNegocioException("La estadía no puede superar el máximo de " + estadiaMaximaDias + " días");
        }
        return (int) noches;
    }

    private void verificarDisponibilidad(Long alojamientoId, LocalDate desde, LocalDate hasta, Long ignorarReservaId) {
        long idIgnorar = ignorarReservaId == null ? -1L : ignorarReservaId;
        if (reservaRepository.contarSolapamientos(alojamientoId, desde, hasta, ESTADOS_ACTIVOS, idIgnorar) > 0) {
            throw new ConflictoException("Las fechas seleccionadas ya no están disponibles");
        }
    }

    private void verificarPlazoGestion(Reserva reserva) {
        LocalDateTime checkin = reserva.getFechaDesde().atTime(LocalTime.parse(checkinHora));
        if (LocalDateTime.now().plusHours(plazoGestionHoras).isAfter(checkin)) {
            throw new ConflictoException("Solo se puede modificar o cancelar hasta " + plazoGestionHoras
                    + " horas antes del check-in");
        }
    }

    private boolean esHuespedOAnfitrion(Reserva reserva, Usuario actor) {
        return actor.getId().equals(reserva.getHuesped().getId())
                || actor.getId().equals(reserva.getAlojamiento().getAnfitrion().getId());
    }

    private void actualizarVencidas() {
        List<Reserva> vencidas = reservaRepository.findByEstadoInAndFechaHastaBefore(ESTADOS_ACTIVOS, LocalDate.now());
        if (vencidas.isEmpty()) {
            return;
        }
        for (Reserva reserva : vencidas) {
            reserva.setEstado(EstadoReserva.FINALIZADA);
        }
        reservaRepository.saveAll(vencidas);
    }
}
