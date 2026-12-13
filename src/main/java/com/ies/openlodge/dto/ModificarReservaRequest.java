package com.ies.openlodge.dto;

import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class ModificarReservaRequest {

    @NotNull(message = "La fecha de ingreso es obligatoria")
    private LocalDate fechaDesde;

    @NotNull(message = "La fecha de salida es obligatoria")
    private LocalDate fechaHasta;
}
