package com.ies.openlodge.service;

import com.ies.openlodge.dto.ServicioRequest;
import com.ies.openlodge.exception.AccesoDenegadoException;
import com.ies.openlodge.exception.ConflictoException;
import com.ies.openlodge.model.Servicio;
import com.ies.openlodge.model.Usuario;
import com.ies.openlodge.model.enums.Rol;
import com.ies.openlodge.repository.AlojamientoRepository;
import com.ies.openlodge.repository.ServicioRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ServicioServiceTest {

    @Mock
    private ServicioRepository servicioRepository;

    @Mock
    private AlojamientoRepository alojamientoRepository;

    @Mock
    private UsuarioService usuarioService;

    @InjectMocks
    private ServicioService servicioService;

    private Usuario admin;

    @BeforeEach
    void setUp() {
        admin = new Usuario();
        admin.setId(3L);
        admin.setRol(Rol.ADMIN);
    }

    @Test
    @DisplayName("CU-12: solo un administrador puede crear servicios")
    void soloAdminCreaServicios() {
        when(usuarioService.exigirRol(eq(1L), any(Rol[].class))).thenThrow(new AccesoDenegadoException("Sin permisos"));

        assertThrows(AccesoDenegadoException.class,
                () -> servicioService.crear(new ServicioRequest("Gimnasio"), 1L));
    }

    @Test
    @DisplayName("CU-12: rechaza nombres de servicio duplicados")
    void rechazaServicioDuplicado() {
        when(usuarioService.exigirRol(eq(3L), any(Rol[].class))).thenReturn(admin);
        when(servicioRepository.existsByNombreIgnoreCase("WiFi")).thenReturn(true);

        assertThrows(ConflictoException.class,
                () -> servicioService.crear(new ServicioRequest("WiFi"), 3L));
    }

    @Test
    @DisplayName("CU-13: no permite dar de baja un servicio asociado a alojamientos activos")
    void bloqueaBajaDeServicioEnUso() {
        Servicio wifi = servicio(1L, "WiFi");
        when(usuarioService.exigirRol(eq(3L), any(Rol[].class))).thenReturn(admin);
        when(servicioRepository.findById(1L)).thenReturn(Optional.of(wifi));
        when(alojamientoRepository.contarActivosConServicio(1L)).thenReturn(2L);

        assertThrows(ConflictoException.class, () -> servicioService.eliminar(1L, 3L));
    }

    @Test
    @DisplayName("CU-13: aplica baja lógica cuando el servicio no está en uso")
    void aplicaBajaLogicaDeServicioLibre() {
        Servicio gimnasio = servicio(7L, "Gimnasio");
        when(usuarioService.exigirRol(eq(3L), any(Rol[].class))).thenReturn(admin);
        when(servicioRepository.findById(7L)).thenReturn(Optional.of(gimnasio));
        when(alojamientoRepository.contarActivosConServicio(7L)).thenReturn(0L);
        when(servicioRepository.save(any(Servicio.class))).thenAnswer(inv -> inv.getArgument(0));

        servicioService.eliminar(7L, 3L);

        assertFalse(gimnasio.getActivo());
    }

    private Servicio servicio(Long id, String nombre) {
        Servicio servicio = new Servicio();
        servicio.setId(id);
        servicio.setNombre(nombre);
        servicio.setActivo(true);
        return servicio;
    }
}
