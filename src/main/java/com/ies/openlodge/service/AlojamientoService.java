package com.ies.openlodge.service;

import com.ies.openlodge.dto.AlojamientoRequest;
import com.ies.openlodge.dto.ServiciosAlojamientoRequest;
import com.ies.openlodge.exception.AccesoDenegadoException;
import com.ies.openlodge.exception.RecursoNoEncontradoException;
import com.ies.openlodge.exception.ReglaNegocioException;
import com.ies.openlodge.model.Alojamiento;
import com.ies.openlodge.model.Usuario;
import com.ies.openlodge.model.enums.Rol;
import com.ies.openlodge.repository.AlojamientoRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.Locale;

@Service
@RequiredArgsConstructor
public class AlojamientoService {

    private final AlojamientoRepository alojamientoRepository;
    private final ServicioService servicioService;
    private final UsuarioService usuarioService;

    @Value("${openlodge.precio-minimo}")
    private BigDecimal precioMinimo;

    @Value("${openlodge.capacidad-minima}")
    private Integer capacidadMinima;

    public List<Alojamiento> listar(String ciudad, Integer capacidad, BigDecimal precioMax, String servicio) {
        String ciudadNorm = ciudad == null ? "" : ciudad.trim().toLowerCase(Locale.ROOT);
        String servicioNorm = servicio == null ? "" : servicio.trim().toLowerCase(Locale.ROOT);

        return alojamientoRepository.findAllByActivoTrue().stream()
                .filter(a -> ciudadNorm.isEmpty()
                        || a.getCiudad().toLowerCase(Locale.ROOT).contains(ciudadNorm)
                        || a.getNombre().toLowerCase(Locale.ROOT).contains(ciudadNorm))
                .filter(a -> capacidad == null || capacidad <= 0 || a.getCapacidad() >= capacidad)
                .filter(a -> precioMax == null || a.getPrecioNoche().compareTo(precioMax) <= 0)
                .filter(a -> servicioNorm.isEmpty() || a.getServicios().stream()
                        .anyMatch(s -> s.getNombre().toLowerCase(Locale.ROOT).contains(servicioNorm)))
                .toList();
    }

    public Alojamiento obtener(Long id) {
        Alojamiento alojamiento = alojamientoRepository.findById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("Alojamiento no encontrado"));
        if (!Boolean.TRUE.equals(alojamiento.getActivo())) {
            throw new RecursoNoEncontradoException("Alojamiento no encontrado");
        }
        return alojamiento;
    }

    public List<Alojamiento> listarPorAnfitrion(Long idAnfitrion, Long idActor) {
        Usuario actor = usuarioService.obtenerActor(idActor);
        if (!actor.getId().equals(idAnfitrion) && actor.getRol() != Rol.ADMIN) {
            throw new AccesoDenegadoException("No tiene permiso para ver estos alojamientos");
        }
        return alojamientoRepository.findAllByAnfitrionId(idAnfitrion);
    }

    @Transactional
    public Alojamiento crear(AlojamientoRequest request, Long idActor) {
        Usuario anfitrion = usuarioService.exigirRol(idActor, Rol.ANFITRION);
        validarPrecioCapacidad(request.getPrecioNoche(), request.getCapacidad());

        Alojamiento alojamiento = new Alojamiento();
        aplicarDatos(alojamiento, request);
        alojamiento.setAnfitrion(anfitrion);
        alojamiento.setActivo(true);
        alojamiento.setServicios(servicioService.resolverServicios(request.getServicioIds()));
        return alojamientoRepository.save(alojamiento);
    }

    @Transactional
    public Alojamiento actualizar(Long id, AlojamientoRequest request, Long idActor) {
        Alojamiento alojamiento = obtenerEntidad(id);
        Usuario actor = usuarioService.obtenerActor(idActor);
        verificarPropietario(alojamiento, actor);
        validarPrecioCapacidad(request.getPrecioNoche(), request.getCapacidad());

        aplicarDatos(alojamiento, request);
        if (request.getServicioIds() != null) {
            alojamiento.setServicios(servicioService.resolverServicios(request.getServicioIds()));
        }
        return alojamientoRepository.save(alojamiento);
    }

    @Transactional
    public Alojamiento actualizarServicios(Long id, ServiciosAlojamientoRequest request, Long idActor) {
        Alojamiento alojamiento = obtenerEntidad(id);
        Usuario actor = usuarioService.obtenerActor(idActor);
        verificarPropietario(alojamiento, actor);
        alojamiento.setServicios(servicioService.resolverServicios(request.getServicioIds()));
        return alojamientoRepository.save(alojamiento);
    }

    @Transactional
    public Alojamiento darDeBaja(Long id, Long idActor) {
        Alojamiento alojamiento = obtenerEntidad(id);
        Usuario actor = usuarioService.obtenerActor(idActor);
        verificarPropietario(alojamiento, actor);
        alojamiento.setActivo(false);
        return alojamientoRepository.save(alojamiento);
    }

    @Transactional
    public Alojamiento reactivar(Long id, Long idActor) {
        Alojamiento alojamiento = obtenerEntidad(id);
        Usuario actor = usuarioService.obtenerActor(idActor);
        verificarPropietario(alojamiento, actor);
        alojamiento.setActivo(true);
        return alojamientoRepository.save(alojamiento);
    }

    @Transactional
    public Alojamiento obtenerParaReserva(Long id) {
        Alojamiento alojamiento = alojamientoRepository.findByIdForUpdate(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("Alojamiento no encontrado"));
        if (!Boolean.TRUE.equals(alojamiento.getActivo())) {
            throw new RecursoNoEncontradoException("Alojamiento no encontrado");
        }
        return alojamiento;
    }

    public Alojamiento obtenerEntidad(Long id) {
        return alojamientoRepository.findById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("Alojamiento no encontrado"));
    }

    private void aplicarDatos(Alojamiento alojamiento, AlojamientoRequest request) {
        alojamiento.setNombre(request.getNombre().trim());
        alojamiento.setCiudad(request.getCiudad().trim());
        alojamiento.setDireccion(request.getDireccion().trim());
        alojamiento.setDescripcion(request.getDescripcion().trim());
        alojamiento.setImagen(request.getImagen() == null ? null : request.getImagen().trim());
        alojamiento.setPrecioNoche(request.getPrecioNoche());
        alojamiento.setCapacidad(request.getCapacidad());
    }

    private void validarPrecioCapacidad(BigDecimal precioNoche, Integer capacidad) {
        if (precioNoche == null || precioNoche.compareTo(precioMinimo) < 0) {
            throw new ReglaNegocioException("El precio por noche debe ser mayor o igual a " + precioMinimo);
        }
        if (capacidad == null || capacidad < capacidadMinima) {
            throw new ReglaNegocioException("La capacidad debe ser mayor o igual a " + capacidadMinima);
        }
    }

    private void verificarPropietario(Alojamiento alojamiento, Usuario actor) {
        if (!alojamiento.getAnfitrion().getId().equals(actor.getId())) {
            throw new AccesoDenegadoException("No tiene permiso para modificar este alojamiento");
        }
    }
}
