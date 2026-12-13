package com.ies.openlodge.repository;

import com.ies.openlodge.model.Reserva;
import com.ies.openlodge.model.enums.EstadoReserva;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.Collection;
import java.util.List;

@Repository
public interface ReservaRepository extends JpaRepository<Reserva, Long> {

    List<Reserva> findAllByOrderByFechaCreacionDesc();

    List<Reserva> findByHuespedIdOrderByFechaCreacionDesc(Long idHuesped);

    List<Reserva> findByAlojamientoAnfitrionIdOrderByFechaCreacionDesc(Long idAnfitrion);

    List<Reserva> findByAlojamientoIdAndEstadoInOrderByFechaDesdeAsc(Long idAlojamiento, Collection<EstadoReserva> estados);

    List<Reserva> findByEstadoInAndFechaHastaBefore(Collection<EstadoReserva> estados, LocalDate fecha);

    @Query("""
            select count(r)
            from Reserva r
            where r.alojamiento.id = :alojamientoId
              and r.estado in :estados
              and r.fechaDesde < :hasta
              and r.fechaHasta > :desde
              and r.id <> :ignorarReservaId
            """)
    long contarSolapamientos(
            @Param("alojamientoId") Long alojamientoId,
            @Param("desde") LocalDate desde,
            @Param("hasta") LocalDate hasta,
            @Param("estados") Collection<EstadoReserva> estados,
            @Param("ignorarReservaId") Long ignorarReservaId
    );
}
