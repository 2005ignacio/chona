package com.ies.openlodge.service;

import com.ies.openlodge.dto.ActualizarPerfilRequest;
import com.ies.openlodge.dto.LoginRequest;
import com.ies.openlodge.dto.RegistroRequest;
import com.ies.openlodge.exception.AccesoDenegadoException;
import com.ies.openlodge.exception.ConflictoException;
import com.ies.openlodge.exception.CredencialesInvalidasException;
import com.ies.openlodge.exception.CuentaBloqueadaException;
import com.ies.openlodge.exception.NoAutenticadoException;
import com.ies.openlodge.exception.RecursoNoEncontradoException;
import com.ies.openlodge.exception.ReglaNegocioException;
import com.ies.openlodge.model.Usuario;
import com.ies.openlodge.model.enums.Rol;
import com.ies.openlodge.repository.UsuarioRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;

@Service
@RequiredArgsConstructor
public class UsuarioService {

    private static final String MENSAJE_CREDENCIALES = "Credenciales inválidas. Compruebe los datos ingresados";
    private static final String MENSAJE_NO_AUTENTICADO = "Debe iniciar sesión";

    private final UsuarioRepository usuarioRepository;
    private final PasswordEncoder passwordEncoder;

    @Value("${openlodge.max-intentos-fallidos}")
    private int maxIntentosFallidos;

    @Value("${openlodge.bloqueo-minutos}")
    private long bloqueoMinutos;

    public Usuario registrar(RegistroRequest request) {
        validarRolRegistro(request.getRol());
        String email = normalizarEmail(request.getEmail());
        if (usuarioRepository.existsByEmailIgnoreCase(email)) {
            throw new ConflictoException("El email ya se encuentra en uso");
        }

        Usuario usuario = new Usuario();
        usuario.setNombre(request.getNombre().trim());
        usuario.setApellido(request.getApellido().trim());
        usuario.setEmail(email);
        usuario.setPassword(passwordEncoder.encode(request.getPassword()));
        usuario.setTelefono(request.getTelefono().trim());
        usuario.setRol(request.getRol());
        usuario.setActivo(true);
        usuario.setIntentosFallidos(0);
        usuario.setBloqueadoHasta(null);
        return usuarioRepository.save(usuario);
    }

    public Usuario login(LoginRequest request) {
        Usuario usuario = usuarioRepository.findByEmailIgnoreCase(normalizarEmail(request.getEmail()))
                .orElseThrow(() -> new CredencialesInvalidasException(MENSAJE_CREDENCIALES));

        if (!Boolean.TRUE.equals(usuario.getActivo())) {
            throw new CredencialesInvalidasException(MENSAJE_CREDENCIALES);
        }

        LocalDateTime ahora = LocalDateTime.now();
        if (usuario.getBloqueadoHasta() != null) {
            if (ahora.isBefore(usuario.getBloqueadoHasta())) {
                throw new CuentaBloqueadaException("La cuenta está bloqueada. Intente nuevamente más tarde");
            }
            usuario.setIntentosFallidos(0);
            usuario.setBloqueadoHasta(null);
        }

        if (!passwordEncoder.matches(request.getPassword(), usuario.getPassword())) {
            int intentos = (usuario.getIntentosFallidos() == null ? 0 : usuario.getIntentosFallidos()) + 1;
            usuario.setIntentosFallidos(intentos);

            if (intentos >= maxIntentosFallidos) {
                usuario.setBloqueadoHasta(ahora.plusMinutes(bloqueoMinutos));
                usuarioRepository.save(usuario);
                throw new CuentaBloqueadaException("La cuenta está bloqueada por demasiados intentos fallidos. Intente nuevamente en "
                        + bloqueoMinutos + " minutos");
            }

            usuarioRepository.save(usuario);
            throw new CredencialesInvalidasException(MENSAJE_CREDENCIALES);
        }

        usuario.setIntentosFallidos(0);
        usuario.setBloqueadoHasta(null);
        return usuarioRepository.save(usuario);
    }

    public Usuario obtenerPorId(Long id) {
        return usuarioRepository.findById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("Usuario no encontrado"));
    }

    public Usuario actualizarPerfil(Long id, Long idActor, ActualizarPerfilRequest request) {
        Usuario actor = obtenerActor(idActor);
        if (!actor.getId().equals(id)) {
            throw new AccesoDenegadoException("No tiene permiso para modificar este perfil");
        }

        Usuario usuario = obtenerPorId(id);
        String email = normalizarEmail(request.getEmail());
        usuarioRepository.findByEmailIgnoreCase(email).ifPresent(existente -> {
            if (!existente.getId().equals(id)) {
                throw new ConflictoException("El email ya se encuentra en uso");
            }
        });

        usuario.setNombre(request.getNombre().trim());
        usuario.setApellido(request.getApellido().trim());
        usuario.setEmail(email);
        usuario.setTelefono(request.getTelefono().trim());
        if (request.getClave() != null && !request.getClave().isBlank()) {
            usuario.setPassword(passwordEncoder.encode(request.getClave()));
        }
        return usuarioRepository.save(usuario);
    }

    public void darDeBaja(Long id, Long idActor) {
        Usuario actor = obtenerActor(idActor);
        if (!actor.getId().equals(id)) {
            throw new AccesoDenegadoException("No tiene permiso para dar de baja esta cuenta");
        }
        Usuario usuario = obtenerPorId(id);
        usuario.setActivo(false);
        usuarioRepository.save(usuario);
    }

    public Usuario obtenerActor(Long idUsuario) {
        if (idUsuario == null) {
            throw new NoAutenticadoException(MENSAJE_NO_AUTENTICADO);
        }
        Usuario usuario = usuarioRepository.findById(idUsuario)
                .orElseThrow(() -> new NoAutenticadoException(MENSAJE_NO_AUTENTICADO));
        if (!Boolean.TRUE.equals(usuario.getActivo())) {
            throw new NoAutenticadoException(MENSAJE_NO_AUTENTICADO);
        }
        return usuario;
    }

    public Usuario exigirRol(Long idUsuario, Rol... roles) {
        Usuario usuario = obtenerActor(idUsuario);
        exigirRol(usuario, roles);
        return usuario;
    }

    public void exigirRol(Usuario usuario, Rol... roles) {
        for (Rol rol : roles) {
            if (usuario.getRol() == rol) {
                return;
            }
        }
        throw new AccesoDenegadoException("No tiene permisos para realizar esta acción");
    }

    private void validarRolRegistro(Rol rol) {
        if (rol != Rol.HUESPED && rol != Rol.ANFITRION) {
            throw new ReglaNegocioException("Solo se puede registrar como HUESPED o ANFITRION");
        }
    }

    private String normalizarEmail(String email) {
        return email == null ? null : email.trim().toLowerCase();
    }
}
