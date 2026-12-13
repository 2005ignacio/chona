package com.ies.openlodge.dto;

import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class ReservaRequest {

    @NotNull(message = "El alojamiento es obligatorio")
    private Long alojamientoId;

    @NotNull(message = "La fecha de ingreso es obligatoria")
    private LocalDate fechaDesde;

    @NotNull(message = "La fecha de salida es obligatoria")
    private LocalDate fechaHasta;
}
