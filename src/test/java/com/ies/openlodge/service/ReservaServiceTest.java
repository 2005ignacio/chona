package com.ies.openlodge.service;

import com.ies.openlodge.dto.ModificarReservaRequest;
import com.ies.openlodge.dto.ReservaRequest;
import com.ies.openlodge.exception.ConflictoException;
import com.ies.openlodge.exception.ReglaNegocioException;
import com.ies.openlodge.model.Alojamiento;
import com.ies.openlodge.model.Reserva;
import com.ies.openlodge.model.Usuario;
import com.ies.openlodge.model.enums.EstadoReserva;
import com.ies.openlodge.model.enums.Rol;
import com.ies.openlodge.repository.ReservaRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ReservaServiceTest {

    @Mock
    private ReservaRepository reservaRepository;

    @Mock
    private AlojamientoService alojamientoService;

    @Mock
    private UsuarioService usuarioService;

    @InjectMocks
    private ReservaService reservaService;

    private Usuario huesped;
    private Alojamiento alojamiento;

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(reservaService, "estadiaMaximaDias", 30);
        ReflectionTestUtils.setField(reservaService, "plazoGestionHoras", 48L);
        ReflectionTestUtils.setField(reservaService, "checkinHora", "14:00");

        huesped = new Usuario();
        huesped.setId(1L);
        huesped.setRol(Rol.HUESPED);

        Usuario anfitrion = new Usuario();
        anfitrion.setId(2L);
        anfitrion.setRol(Rol.ANFITRION);

        alojamiento = new Alojamiento();
        alojamiento.setId(10L);
        alojamiento.setNombre("Cabaña Test");
        alojamiento.setPrecioNoche(new BigDecimal("10000"));
        alojamiento.setCapacidad(4);
        alojamiento.setActivo(true);
        alojamiento.setAnfitrion(anfitrion);
    }

    @Test
    @DisplayName("RN-02: rechaza fecha de ingreso anterior a hoy")
    void rechazaFechaIngresoPasada() {
        when(usuarioService.exigirRol(eq(1L), any(Rol[].class))).thenReturn(huesped);

        ReservaRequest request = new ReservaRequest(10L, LocalDate.now().minusDays(1), LocalDate.now().plusDays(2));

        assertThrows(ReglaNegocioException.class, () -> reservaService.crear(request, 1L));
    }

    @Test
    @DisplayName("RN-02: rechaza fecha de salida anterior o igual al ingreso")
    void rechazaRangoInvalido() {
        when(usuarioService.exigirRol(eq(1L), any(Rol[].class))).thenReturn(huesped);

        ReservaRequest request = new ReservaRequest(10L, LocalDate.now().plusDays(5), LocalDate.now().plusDays(5));

        assertThrows(ReglaNegocioException.class, () -> reservaService.crear(request, 1L));
    }

    @Test
    @DisplayName("RN-02: rechaza estadías mayores al máximo configurado")
    void rechazaEstadiaExcesiva() {
        when(usuarioService.exigirRol(eq(1L), any(Rol[].class))).thenReturn(huesped);

        ReservaRequest request = new ReservaRequest(10L, LocalDate.now(), LocalDate.now().plusDays(31));

        assertThrows(ReglaNegocioException.class, () -> reservaService.crear(request, 1L));
    }

    @Test
    @DisplayName("CU-08: crea la reserva, calcula noches y monto total")
    void creaReservaConMontoCalculado() {
        when(usuarioService.exigirRol(eq(1L), any(Rol[].class))).thenReturn(huesped);
        when(alojamientoService.obtenerParaReserva(10L)).thenReturn(alojamiento);
        when(reservaRepository.contarSolapamientos(eq(10L), any(), any(), anyCollection(), eq(-1L))).thenReturn(0L);
        when(reservaRepository.save(any(Reserva.class))).thenAnswer(inv -> inv.getArgument(0));

        ReservaRequest request = new ReservaRequest(10L, LocalDate.now().plusDays(5), LocalDate.now().plusDays(8));
        Reserva reserva = reservaService.crear(request, 1L);

        assertEquals(3, reserva.getNoches());
        assertEquals(new BigDecimal("30000"), reserva.getMontoTotal());
        assertEquals(EstadoReserva.CONFIRMADA, reserva.getEstado());
        assertEquals(huesped, reserva.getHuesped());
    }

    @Test
    @DisplayName("RN-06: bloquea la reserva cuando existe superposición")
    void bloqueaReservaConSuperposicion() {
        when(usuarioService.exigirRol(eq(1L), any(Rol[].class))).thenReturn(huesped);
        when(alojamientoService.obtenerParaReserva(10L)).thenReturn(alojamiento);
        when(reservaRepository.contarSolapamientos(eq(10L), any(), any(), anyCollection(), eq(-1L))).thenReturn(1L);

        ReservaRequest request = new ReservaRequest(10L, LocalDate.now().plusDays(5), LocalDate.now().plusDays(8));

        assertThrows(ConflictoException.class, () -> reservaService.crear(request, 1L));
    }

    @Test
    @DisplayName("RN-04: permite modificar una reserva fuera de la ventana de 48 horas")
    void modificaReservaFueraDeLaVentana() {
        Reserva reserva = reservaFutura(EstadoReserva.CONFIRMADA, 10);
        when(reservaRepository.findById(99L)).thenReturn(Optional.of(reserva));
        when(usuarioService.obtenerActor(1L)).thenReturn(huesped);
        when(alojamientoService.obtenerParaReserva(10L)).thenReturn(alojamiento);
        when(reservaRepository.contarSolapamientos(eq(10L), any(), any(), anyCollection(), eq(99L))).thenReturn(0L);
        when(reservaRepository.save(any(Reserva.class))).thenAnswer(inv -> inv.getArgument(0));

        ModificarReservaRequest request = new ModificarReservaRequest(
                LocalDate.now().plusDays(20), LocalDate.now().plusDays(23));
        Reserva modificada = reservaService.modificar(99L, request, 1L);

        assertEquals(3, modificada.getNoches());
        assertEquals(new BigDecimal("30000"), modificada.getMontoTotal());
        assertEquals(EstadoReserva.MODIFICADA, modificada.getEstado());
    }

    @Test
    @DisplayName("RN-04: bloquea la modificación dentro de las 48 horas previas al check-in")
    void bloqueaModificacionDentroDeLaVentana() {
        Reserva reserva = reservaFutura(EstadoReserva.CONFIRMADA, 1);
        when(reservaRepository.findById(99L)).thenReturn(Optional.of(reserva));
        when(usuarioService.obtenerActor(1L)).thenReturn(huesped);

        ModificarReservaRequest request = new ModificarReservaRequest(
                LocalDate.now().plusDays(20), LocalDate.now().plusDays(23));

        assertThrows(ConflictoException.class, () -> reservaService.modificar(99L, request, 1L));
    }

    @Test
    @DisplayName("RN-05: cancela la reserva fuera de la ventana de 48 horas")
    void cancelaReservaFueraDeLaVentana() {
        Reserva reserva = reservaFutura(EstadoReserva.CONFIRMADA, 10);
        when(reservaRepository.findById(99L)).thenReturn(Optional.of(reserva));
        when(usuarioService.obtenerActor(1L)).thenReturn(huesped);
        when(reservaRepository.save(any(Reserva.class))).thenAnswer(inv -> inv.getArgument(0));

        Reserva cancelada = reservaService.cancelar(99L, 1L);

        assertEquals(EstadoReserva.CANCELADA, cancelada.getEstado());
    }

    @Test
    @DisplayName("RN-05: bloquea la cancelación dentro de las 48 horas previas al check-in")
    void bloqueaCancelacionDentroDeLaVentana() {
        Reserva reserva = reservaFutura(EstadoReserva.CONFIRMADA, 1);
        when(reservaRepository.findById(99L)).thenReturn(Optional.of(reserva));
        when(usuarioService.obtenerActor(1L)).thenReturn(huesped);

        assertThrows(ConflictoException.class, () -> reservaService.cancelar(99L, 1L));
    }

    @Test
    @DisplayName("RN-04/05: no permite gestionar reservas finalizadas o canceladas")
    void noGestionaReservasNoActivas() {
        Reserva reserva = reservaFutura(EstadoReserva.CANCELADA, 10);
        when(reservaRepository.findById(99L)).thenReturn(Optional.of(reserva));
        when(usuarioService.obtenerActor(1L)).thenReturn(huesped);

        assertThrows(ConflictoException.class, () -> reservaService.cancelar(99L, 1L));
    }

    @Test
    @DisplayName("Consulta de disponibilidad: devuelve true si no hay superposiciones")
    void consultaDisponibilidad() {
        when(alojamientoService.obtener(10L)).thenReturn(alojamiento);
        when(reservaRepository.contarSolapamientos(eq(10L), any(), any(), anyCollection(), eq(-1L))).thenReturn(0L);

        boolean disponible = reservaService.estaDisponible(10L, LocalDate.now().plusDays(5), LocalDate.now().plusDays(8));

        assertEquals(true, disponible);
        assertNotNull(alojamiento);
    }

    private Reserva reservaFutura(EstadoReserva estado, int diasHastaCheckin) {
        Reserva reserva = new Reserva();
        reserva.setId(99L);
        reserva.setHuesped(huesped);
        reserva.setAlojamiento(alojamiento);
        reserva.setFechaDesde(LocalDate.now().plusDays(diasHastaCheckin));
        reserva.setFechaHasta(LocalDate.now().plusDays(diasHastaCheckin + 3));
        reserva.setNoches(3);
        reserva.setMontoTotal(new BigDecimal("30000"));
        reserva.setEstado(estado);
        return reserva;
    }
}
