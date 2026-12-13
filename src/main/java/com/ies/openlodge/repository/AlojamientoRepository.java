package com.ies.openlodge.repository;

import com.ies.openlodge.model.Alojamiento;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface AlojamientoRepository extends JpaRepository<Alojamiento, Long> {

    List<Alojamiento> findAllByActivoTrue();

    List<Alojamiento> findAllByAnfitrionId(Long idAnfitrion);

    @Query("select count(a) from Alojamiento a join a.servicios s where s.id = :servicioId and a.activo = true")
    long contarActivosConServicio(@Param("servicioId") Long servicioId);

    @Query(value = "select * from alojamiento where id = :id for update", nativeQuery = true)
    Optional<Alojamiento> findByIdForUpdate(@Param("id") Long id);
}
