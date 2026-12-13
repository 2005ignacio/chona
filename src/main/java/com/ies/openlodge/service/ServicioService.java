package com.ies.openlodge.service;

import com.ies.openlodge.dto.ServicioRequest;
import com.ies.openlodge.dto.ServicioResponse;
import com.ies.openlodge.exception.ConflictoException;
import com.ies.openlodge.exception.RecursoNoEncontradoException;
import com.ies.openlodge.exception.ReglaNegocioException;
import com.ies.openlodge.model.Servicio;
import com.ies.openlodge.model.enums.Rol;
import com.ies.openlodge.repository.AlojamientoRepository;
import com.ies.openlodge.repository.ServicioRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class ServicioService {

    private final ServicioRepository servicioRepository;
    private final AlojamientoRepository alojamientoRepository;
    private final UsuarioService usuarioService;

    public List<ServicioResponse> listar() {
        return servicioRepository.findAllByActivoTrue().stream()
                .map(this::aResponse)
                .toList();
    }

    public ServicioResponse obtener(Long id) {
        Servicio servicio = servicioRepository.findById(id)
                .filter(s -> Boolean.TRUE.equals(s.getActivo()))
                .orElseThrow(() -> new RecursoNoEncontradoException("Servicio no encontrado"));
        return aResponse(servicio);
    }

    public ServicioResponse crear(ServicioRequest request, Long idActor) {
        usuarioService.exigirRol(idActor, Rol.ADMIN);
        String nombre = request.getNombre().trim();
        if (servicioRepository.existsByNombreIgnoreCase(nombre)) {
            throw new ConflictoException("El nombre del servicio ya existe");
        }

        Servicio servicio = new Servicio();
        servicio.setNombre(nombre);
        servicio.setActivo(true);
        return aResponse(servicioRepository.save(servicio));
    }

    public ServicioResponse actualizar(Long id, ServicioRequest request, Long idActor) {
        usuarioService.exigirRol(idActor, Rol.ADMIN);
        Servicio servicio = obtenerEntidad(id);
        String nombre = request.getNombre().trim();
        servicioRepository.findByNombreIgnoreCase(nombre).ifPresent(existente -> {
            if (!existente.getId().equals(id)) {
                throw new ConflictoException("El nombre del servicio ya existe");
            }
        });
        servicio.setNombre(nombre);
        return aResponse(servicioRepository.save(servicio));
    }

    public ServicioResponse eliminar(Long id, Long idActor) {
        usuarioService.exigirRol(idActor, Rol.ADMIN);
        Servicio servicio = obtenerEntidad(id);
        if (alojamientoRepository.contarActivosConServicio(id) > 0) {
            throw new ConflictoException("No se puede dar de baja un servicio asociado a alojamientos activos");
        }
        servicio.setActivo(false);
        return aResponse(servicioRepository.save(servicio));
    }

    public Set<Servicio> resolverServicios(List<Long> ids) {
        if (ids == null || ids.isEmpty()) {
            return new HashSet<>();
        }

        Set<Long> idsUnicos = new HashSet<>(ids);
        List<Servicio> encontrados = servicioRepository.findAllById(idsUnicos);
        if (encontrados.size() != idsUnicos.size()) {
            throw new ReglaNegocioException("Uno o más servicios no existen");
        }
        for (Servicio servicio : encontrados) {
            if (!Boolean.TRUE.equals(servicio.getActivo())) {
                throw new ReglaNegocioException("Uno o más servicios están inactivos");
            }
        }
        return new HashSet<>(encontrados);
    }

    public Servicio obtenerEntidad(Long id) {
        return servicioRepository.findById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("Servicio no encontrado"));
    }

    private ServicioResponse aResponse(Servicio servicio) {
        return new ServicioResponse(
                servicio.getId(),
                servicio.getNombre(),
                servicio.getActivo(),
                alojamientoRepository.contarActivosConServicio(servicio.getId())
        );
    }
}
