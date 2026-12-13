package com.ies.openlodge.config;

import com.ies.openlodge.model.Alojamiento;
import com.ies.openlodge.model.Reserva;
import com.ies.openlodge.model.Servicio;
import com.ies.openlodge.model.Usuario;
import com.ies.openlodge.model.enums.EstadoReserva;
import com.ies.openlodge.model.enums.Rol;
import com.ies.openlodge.repository.AlojamientoRepository;
import com.ies.openlodge.repository.ReservaRepository;
import com.ies.openlodge.repository.ServicioRepository;
import com.ies.openlodge.repository.UsuarioRepository;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Carga datos de ejemplo la primera vez que arranca la aplicación.
 * Solo inserta cuando la tabla correspondiente está vacía.
 */
@Component
@RequiredArgsConstructor
public class DataInitializer implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DataInitializer.class);

    private final UsuarioRepository usuarioRepository;
    private final ServicioRepository servicioRepository;
    private final AlojamientoRepository alojamientoRepository;
    private final ReservaRepository reservaRepository;
    private final PasswordEncoder passwordEncoder;

    @Override
    @Transactional
    public void run(String... args) {
        Map<String, Usuario> usuarios = inicializarUsuarios();
        Map<String, Servicio> servicios = inicializarServicios();
        Map<String, Alojamiento> alojamientos = inicializarAlojamientos(usuarios, servicios);
        inicializarReservas(usuarios, alojamientos);
    }

    private Map<String, Usuario> inicializarUsuarios() {
        Map<String, Usuario> usuarios = new HashMap<>();
        if (usuarioRepository.count() > 0) {
            usuarioRepository.findAll().forEach(u -> usuarios.put(u.getEmail(), u));
            return usuarios;
        }

        usuarios.put("huesped@openlodge.com", crearUsuario(
                "Ignacio", "Albrecht", "huesped@openlodge.com", "huesped123",
                "+54 9 342 5111222", Rol.HUESPED));
        usuarios.put("anfitrion@openlodge.com", crearUsuario(
                "Matías", "Ballesta", "anfitrion@openlodge.com", "anfitrion123",
                "+54 9 342 5333444", Rol.ANFITRION));
        usuarios.put("admin@openlodge.com", crearUsuario(
                "Máximo", "Stebler", "admin@openlodge.com", "admin123",
                "+54 9 342 5555666", Rol.ADMIN));

        log.info("Datos iniciales: {} usuarios creados", usuarios.size());
        return usuarios;
    }

    private Usuario crearUsuario(String nombre, String apellido, String email, String clave,
                                 String telefono, Rol rol) {
        Usuario usuario = new Usuario();
        usuario.setNombre(nombre);
        usuario.setApellido(apellido);
        usuario.setEmail(email);
        usuario.setPassword(passwordEncoder.encode(clave));
        usuario.setTelefono(telefono);
        usuario.setRol(rol);
        usuario.setActivo(true);
        usuario.setIntentosFallidos(0);
        return usuarioRepository.save(usuario);
    }

    private Map<String, Servicio> inicializarServicios() {
        Map<String, Servicio> servicios = new HashMap<>();
        if (servicioRepository.count() > 0) {
            servicioRepository.findAll().forEach(s -> servicios.put(s.getNombre(), s));
            return servicios;
        }

        List<String> nombres = List.of(
                "WiFi",
                "Pileta",
                "Estacionamiento",
                "Aire Acondicionado",
                "Parrilla",
                "Apto Mascotas"
        );

        for (String nombre : nombres) {
            Servicio servicio = new Servicio();
            servicio.setNombre(nombre);
            servicio.setActivo(true);
            servicios.put(nombre, servicioRepository.save(servicio));
        }

        log.info("Datos iniciales: {} servicios creados", servicios.size());
        return servicios;
    }

    private Map<String, Alojamiento> inicializarAlojamientos(Map<String, Usuario> usuarios,
                                                             Map<String, Servicio> servicios) {
        Map<String, Alojamiento> alojamientos = new HashMap<>();
        if (alojamientoRepository.count() > 0) {
            alojamientoRepository.findAll().forEach(a -> alojamientos.put(a.getNombre(), a));
            return alojamientos;
        }

        Usuario anfitrion = usuarios.get("anfitrion@openlodge.com");
        if (anfitrion == null) {
            log.warn("No se encontró el anfitrión de ejemplo; no se cargan alojamientos");
            return alojamientos;
        }

        alojamientos.put("Cabaña del Lago", crearAlojamiento(
                "Cabaña del Lago", "Santa Fe", "Costanera Este, Santa Fe",
                "Hermoso alojamiento equipado con todas las comodidades para una estadía confortable frente a la laguna Setúbal.",
                "https://images.unsplash.com/photo-1587061949409-02df41d5e562?auto=format&fit=crop&w=800&q=80",
                new BigDecimal("45000"), 4, anfitrion,
                serviciosDe(servicios, "WiFi", "Pileta", "Parrilla", "Aire Acondicionado")));

        alojamientos.put("Dpto Centro", crearAlojamiento(
                "Dpto Centro", "Rosario", "Bv. Oroño 850, Rosario",
                "Departamento luminoso en pleno centro rosarino, ideal para escapadas de fin de semana o viajes ejecutivos.",
                "https://images.unsplash.com/photo-1522708323590-d24dbb6b0267?auto=format&fit=crop&w=800&q=80",
                new BigDecimal("28000"), 2, anfitrion,
                serviciosDe(servicios, "WiFi", "Estacionamiento", "Aire Acondicionado")));

        alojamientos.put("Depto Moderno Boulevard", crearAlojamiento(
                "Depto Moderno Boulevard", "Santa Fe", "Bv. Gálvez 1420, Santa Fe",
                "Ubicación privilegiada sobre Boulevard Gálvez con balcón terraza y cercanía al polo gastronómico.",
                "https://images.unsplash.com/photo-1502672260266-1c1ef2d93688?auto=format&fit=crop&w=800&q=80",
                new BigDecimal("32000"), 3, anfitrion,
                serviciosDe(servicios, "WiFi", "Aire Acondicionado")));

        alojamientos.put("Casa Quinta Los Robles", crearAlojamiento(
                "Casa Quinta Los Robles", "Rincón", "Ruta 1 Km 10.5, San José del Rincón",
                "Espaciosa quinta con quincho cerrado, asador criollo y amplio parque arbolado para descansar en familia.",
                "https://images.unsplash.com/photo-1564013799919-ab600027ffc6?auto=format&fit=crop&w=800&q=80",
                new BigDecimal("60000"), 6, anfitrion,
                serviciosDe(servicios, "WiFi", "Pileta", "Parrilla", "Estacionamiento", "Apto Mascotas")));

        alojamientos.put("Loft del Parque", crearAlojamiento(
                "Loft del Parque", "Paraná", "Av. Alameda de la Federación 410, Paraná",
                "Loft de diseño contemporáneo a metros de las barrancas del Parque Urquiza con vista al río.",
                "https://images.unsplash.com/photo-1493809842364-78817add7ffb?auto=format&fit=crop&w=800&q=80",
                new BigDecimal("35000"), 2, anfitrion,
                serviciosDe(servicios, "WiFi", "Estacionamiento", "Apto Mascotas")));

        log.info("Datos iniciales: {} alojamientos creados", alojamientos.size());
        return alojamientos;
    }

    private Alojamiento crearAlojamiento(String nombre, String ciudad, String direccion, String descripcion,
                                         String imagen, BigDecimal precioNoche, int capacidad,
                                         Usuario anfitrion, Set<Servicio> servicios) {
        Alojamiento alojamiento = new Alojamiento();
        alojamiento.setNombre(nombre);
        alojamiento.setCiudad(ciudad);
        alojamiento.setDireccion(direccion);
        alojamiento.setDescripcion(descripcion);
        alojamiento.setImagen(imagen);
        alojamiento.setPrecioNoche(precioNoche);
        alojamiento.setCapacidad(capacidad);
        alojamiento.setActivo(true);
        alojamiento.setAnfitrion(anfitrion);
        alojamiento.setServicios(servicios);
        return alojamientoRepository.save(alojamiento);
    }

    private Set<Servicio> serviciosDe(Map<String, Servicio> servicios, String... nombres) {
        Set<Servicio> resultado = new HashSet<>();
        for (String nombre : nombres) {
            Servicio servicio = servicios.get(nombre);
            if (servicio != null) {
                resultado.add(servicio);
            }
        }
        return resultado;
    }

    private void inicializarReservas(Map<String, Usuario> usuarios, Map<String, Alojamiento> alojamientos) {
        if (reservaRepository.count() > 0) {
            return;
        }

        Usuario huesped = usuarios.get("huesped@openlodge.com");
        if (huesped == null || alojamientos.isEmpty()) {
            log.warn("No hay huésped o alojamientos de ejemplo; no se cargan reservas");
            return;
        }

        crearReserva(alojamientos.get("Cabaña del Lago"), huesped,
                LocalDate.of(2026, 11, 15), LocalDate.of(2026, 11, 20),
                5, new BigDecimal("225000"), EstadoReserva.CONFIRMADA);
        crearReserva(alojamientos.get("Depto Moderno Boulevard"), huesped,
                LocalDate.of(2026, 8, 2), LocalDate.of(2026, 8, 5),
                3, new BigDecimal("96000"), EstadoReserva.FINALIZADA);
        crearReserva(alojamientos.get("Dpto Centro"), huesped,
                LocalDate.of(2026, 7, 10), LocalDate.of(2026, 7, 12),
                2, new BigDecimal("56000"), EstadoReserva.CANCELADA);
        crearReserva(alojamientos.get("Casa Quinta Los Robles"), huesped,
                LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 6),
                5, new BigDecimal("300000"), EstadoReserva.CONFIRMADA);
        crearReserva(alojamientos.get("Loft del Parque"), huesped,
                LocalDate.of(2026, 11, 22), LocalDate.of(2026, 11, 25),
                3, new BigDecimal("105000"), EstadoReserva.CONFIRMADA);

        log.info("Datos iniciales: reservas de ejemplo creadas");
    }

    private void crearReserva(Alojamiento alojamiento, Usuario huesped, LocalDate desde, LocalDate hasta,
                              int noches, BigDecimal montoTotal, EstadoReserva estado) {
        if (alojamiento == null) {
            return;
        }
        Reserva reserva = new Reserva();
        reserva.setAlojamiento(alojamiento);
        reserva.setHuesped(huesped);
        reserva.setFechaDesde(desde);
        reserva.setFechaHasta(hasta);
        reserva.setNoches(noches);
        reserva.setMontoTotal(montoTotal);
        reserva.setEstado(estado);
        reserva.setFechaCreacion(LocalDateTime.now());
        reservaRepository.save(reserva);
    }
}
