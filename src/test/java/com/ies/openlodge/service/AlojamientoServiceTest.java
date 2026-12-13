package com.ies.openlodge.service;

import com.ies.openlodge.dto.AlojamientoRequest;
import com.ies.openlodge.exception.AccesoDenegadoException;
import com.ies.openlodge.exception.ReglaNegocioException;
import com.ies.openlodge.model.Alojamiento;
import com.ies.openlodge.model.Servicio;
import com.ies.openlodge.model.Usuario;
import com.ies.openlodge.model.enums.Rol;
import com.ies.openlodge.repository.AlojamientoRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AlojamientoServiceTest {

    @Mock
    private AlojamientoRepository alojamientoRepository;

    @Mock
    private ServicioService servicioService;

    @Mock
    private UsuarioService usuarioService;

    @InjectMocks
    private AlojamientoService alojamientoService;

    private Usuario anfitrion;

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(alojamientoService, "precioMinimo", new BigDecimal("5000"));
        ReflectionTestUtils.setField(alojamientoService, "capacidadMinima", 1);

        anfitrion = new Usuario();
        anfitrion.setId(2L);
        anfitrion.setRol(Rol.ANFITRION);
    }

    @Test
    @DisplayName("RN-03: rechaza precios por noche menores al mínimo configurado")
    void rechazaPrecioMenorAlMinimo() {
        when(usuarioService.exigirRol(eq(2L), any(Rol[].class))).thenReturn(anfitrion);

        AlojamientoRequest request = request(new BigDecimal("1000"), 2);

        assertThrows(ReglaNegocioException.class, () -> alojamientoService.crear(request, 2L));
    }

    @Test
    @DisplayName("RN-03: rechaza capacidades menores a la mínima configurada")
    void rechazaCapacidadInvalida() {
        when(usuarioService.exigirRol(eq(2L), any(Rol[].class))).thenReturn(anfitrion);

        AlojamientoRequest request = request(new BigDecimal("5000"), 0);

        assertThrows(ReglaNegocioException.class, () -> alojamientoService.crear(request, 2L));
    }

    @Test
    @DisplayName("CU-04: crea el alojamiento activo y asociado al anfitrión")
    void creaAlojamiento() {
        when(usuarioService.exigirRol(eq(2L), any(Rol[].class))).thenReturn(anfitrion);
        Servicio wifi = new Servicio();
        wifi.setId(1L);
        wifi.setNombre("WiFi");
        when(servicioService.resolverServicios(List.of(1L))).thenReturn(Set.of(wifi));
        when(alojamientoRepository.save(any(Alojamiento.class))).thenAnswer(inv -> inv.getArgument(0));

        AlojamientoRequest request = request(new BigDecimal("9000"), 4);
        request.setServicioIds(List.of(1L));

        Alojamiento creado = alojamientoService.crear(request, 2L);

        assertEquals("Cabaña Test", creado.getNombre());
        assertEquals(anfitrion, creado.getAnfitrion());
        assertTrue(creado.getActivo());
        assertEquals(Set.of(wifi), creado.getServicios());
    }

    @Test
    @DisplayName("CU-05: solo el dueño puede modificar la propiedad")
    void bloqueaModificacionDeOtroAnfitrion() {
        Alojamiento existente = alojamientoDe(2L);
        Usuario otro = new Usuario();
        otro.setId(9L);
        otro.setRol(Rol.ANFITRION);

        when(alojamientoRepository.findById(5L)).thenReturn(Optional.of(existente));
        when(usuarioService.obtenerActor(9L)).thenReturn(otro);

        AlojamientoRequest request = request(new BigDecimal("9000"), 4);

        assertThrows(AccesoDenegadoException.class, () -> alojamientoService.actualizar(5L, request, 9L));
    }

    @Test
    @DisplayName("CU-05: aplica baja lógica sin eliminar el registro")
    void aplicaBajaLogica() {
        Alojamiento existente = alojamientoDe(2L);
        when(alojamientoRepository.findById(5L)).thenReturn(Optional.of(existente));
        when(usuarioService.obtenerActor(2L)).thenReturn(anfitrion);
        when(alojamientoRepository.save(any(Alojamiento.class))).thenAnswer(inv -> inv.getArgument(0));

        Alojamiento dadoDeBaja = alojamientoService.darDeBaja(5L, 2L);

        assertFalse(dadoDeBaja.getActivo());
    }

    @Test
    @DisplayName("CU-05: reactiva una propiedad dada de baja")
    void reactivaPropiedad() {
        Alojamiento existente = alojamientoDe(2L);
        existente.setActivo(false);
        when(alojamientoRepository.findById(5L)).thenReturn(Optional.of(existente));
        when(usuarioService.obtenerActor(2L)).thenReturn(anfitrion);
        when(alojamientoRepository.save(any(Alojamiento.class))).thenAnswer(inv -> inv.getArgument(0));

        Alojamiento reactivado = alojamientoService.reactivar(5L, 2L);

        assertTrue(reactivado.getActivo());
    }

    private AlojamientoRequest request(BigDecimal precio, int capacidad) {
        AlojamientoRequest request = new AlojamientoRequest();
        request.setNombre("Cabaña Test");
        request.setCiudad("Santa Fe");
        request.setDireccion("Costanera 100");
        request.setDescripcion("Descripción de prueba");
        request.setPrecioNoche(precio);
        request.setCapacidad(capacidad);
        return request;
    }

    private Alojamiento alojamientoDe(Long idAnfitrion) {
        Usuario dueño = new Usuario();
        dueño.setId(idAnfitrion);
        dueño.setRol(Rol.ANFITRION);

        Alojamiento alojamiento = new Alojamiento();
        alojamiento.setId(5L);
        alojamiento.setNombre("Cabaña Test");
        alojamiento.setCiudad("Santa Fe");
        alojamiento.setDireccion("Costanera 100");
        alojamiento.setDescripcion("Descripción");
        alojamiento.setPrecioNoche(new BigDecimal("9000"));
        alojamiento.setCapacidad(4);
        alojamiento.setActivo(true);
        alojamiento.setAnfitrion(dueño);
        return alojamiento;
    }
}
