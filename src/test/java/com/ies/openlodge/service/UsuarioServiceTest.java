package com.ies.openlodge.service;

import com.ies.openlodge.dto.LoginRequest;
import com.ies.openlodge.dto.RegistroRequest;
import com.ies.openlodge.exception.ConflictoException;
import com.ies.openlodge.exception.CredencialesInvalidasException;
import com.ies.openlodge.exception.CuentaBloqueadaException;
import com.ies.openlodge.exception.ReglaNegocioException;
import com.ies.openlodge.model.Usuario;
import com.ies.openlodge.model.enums.Rol;
import com.ies.openlodge.repository.UsuarioRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.LocalDateTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UsuarioServiceTest {

    @Mock
    private UsuarioRepository usuarioRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @InjectMocks
    private UsuarioService usuarioService;

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(usuarioService, "maxIntentosFallidos", 3);
        ReflectionTestUtils.setField(usuarioService, "bloqueoMinutos", 15L);
    }

    @Test
    @DisplayName("CU-01: no permite registrarse con rol ADMIN")
    void rechazaRegistroAdmin() {
        RegistroRequest request = registro(Rol.ADMIN);

        assertThrows(ReglaNegocioException.class, () -> usuarioService.registrar(request));
    }

    @Test
    @DisplayName("CU-01: rechaza emails ya registrados")
    void rechazaEmailDuplicado() {
        when(usuarioRepository.existsByEmailIgnoreCase("huesped@openlodge.com")).thenReturn(true);

        assertThrows(ConflictoException.class, () -> usuarioService.registrar(registro(Rol.HUESPED)));
    }

    @Test
    @DisplayName("CU-01: registra con contraseña hasheada y email normalizado")
    void registraUsuario() {
        when(usuarioRepository.existsByEmailIgnoreCase(anyString())).thenReturn(false);
        when(passwordEncoder.encode("secreto123")).thenReturn("$2a$hash");
        when(usuarioRepository.save(any(Usuario.class))).thenAnswer(inv -> inv.getArgument(0));

        Usuario usuario = usuarioService.registrar(registro(Rol.HUESPED));

        assertEquals("huesped@openlodge.com", usuario.getEmail());
        assertEquals("$2a$hash", usuario.getPassword());
        assertEquals(0, usuario.getIntentosFallidos());
        assertEquals(Rol.HUESPED, usuario.getRol());
    }

    @Test
    @DisplayName("CU-02: login correcto reinicia intentos fallidos")
    void loginCorrecto() {
        Usuario usuario = usuarioActivo();
        usuario.setIntentosFallidos(2);
        when(usuarioRepository.findByEmailIgnoreCase("huesped@openlodge.com")).thenReturn(Optional.of(usuario));
        when(passwordEncoder.matches("secreto123", "hash")).thenReturn(true);
        when(usuarioRepository.save(any(Usuario.class))).thenAnswer(inv -> inv.getArgument(0));

        Usuario logueado = usuarioService.login(new LoginRequest("huesped@openlodge.com", "secreto123"));

        assertEquals(0, logueado.getIntentosFallidos());
        assertEquals(null, logueado.getBloqueadoHasta());
    }

    @Test
    @DisplayName("CU-02: contraseña incorrecta incrementa intentos")
    void loginIncorrectoIncrementaIntentos() {
        Usuario usuario = usuarioActivo();
        when(usuarioRepository.findByEmailIgnoreCase("huesped@openlodge.com")).thenReturn(Optional.of(usuario));
        when(passwordEncoder.matches("incorrecta", "hash")).thenReturn(false);
        when(usuarioRepository.save(any(Usuario.class))).thenAnswer(inv -> inv.getArgument(0));

        assertThrows(CredencialesInvalidasException.class,
                () -> usuarioService.login(new LoginRequest("huesped@openlodge.com", "incorrecta")));
        assertEquals(1, usuario.getIntentosFallidos());
    }

    @Test
    @DisplayName("CU-02: bloquea la cuenta al alcanzar el máximo de intentos")
    void bloqueaCuentaPorIntentos() {
        Usuario usuario = usuarioActivo();
        usuario.setIntentosFallidos(2);
        when(usuarioRepository.findByEmailIgnoreCase("huesped@openlodge.com")).thenReturn(Optional.of(usuario));
        when(passwordEncoder.matches("incorrecta", "hash")).thenReturn(false);
        when(usuarioRepository.save(any(Usuario.class))).thenAnswer(inv -> inv.getArgument(0));

        assertThrows(CuentaBloqueadaException.class,
                () -> usuarioService.login(new LoginRequest("huesped@openlodge.com", "incorrecta")));
        assertNotNull(usuario.getBloqueadoHasta());
        assertEquals(3, usuario.getIntentosFallidos());
    }

    @Test
    @DisplayName("CU-02: rechaza el login mientras la cuenta está bloqueada")
    void rechazaLoginCuentaBloqueada() {
        Usuario usuario = usuarioActivo();
        usuario.setBloqueadoHasta(LocalDateTime.now().plusMinutes(10));
        when(usuarioRepository.findByEmailIgnoreCase("huesped@openlodge.com")).thenReturn(Optional.of(usuario));

        assertThrows(CuentaBloqueadaException.class,
                () -> usuarioService.login(new LoginRequest("huesped@openlodge.com", "secreto123")));
    }

    @Test
    @DisplayName("CU-02: una cuenta dada de baja no puede iniciar sesión")
    void rechazaLoginCuentaInactiva() {
        Usuario usuario = usuarioActivo();
        usuario.setActivo(false);
        when(usuarioRepository.findByEmailIgnoreCase("huesped@openlodge.com")).thenReturn(Optional.of(usuario));

        assertThrows(CredencialesInvalidasException.class,
                () -> usuarioService.login(new LoginRequest("huesped@openlodge.com", "secreto123")));
    }

    @Test
    @DisplayName("CU-02: email inexistente devuelve credenciales inválidas")
    void rechazaEmailInexistente() {
        when(usuarioRepository.findByEmailIgnoreCase(anyString())).thenReturn(Optional.empty());

        assertThrows(CredencialesInvalidasException.class,
                () -> usuarioService.login(new LoginRequest("nadie@openlodge.com", "secreto123")));
    }

    private RegistroRequest registro(Rol rol) {
        return new RegistroRequest("Ignacio", "Albrecht", "  HUESPED@OpenLodge.com ",
                "secreto123", "+54 9 342 5111222", rol);
    }

    private Usuario usuarioActivo() {
        Usuario usuario = new Usuario();
        usuario.setId(1L);
        usuario.setNombre("Ignacio");
        usuario.setApellido("Albrecht");
        usuario.setEmail("huesped@openlodge.com");
        usuario.setPassword("hash");
        usuario.setTelefono("+54 9 342 5111222");
        usuario.setRol(Rol.HUESPED);
        usuario.setActivo(true);
        usuario.setIntentosFallidos(0);
        return usuario;
    }
}
