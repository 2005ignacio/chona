package com.ies.openlodge.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class AlojamientoRequest {

    @NotBlank(message = "El nombre del alojamiento es obligatorio")
    private String nombre;

    @NotBlank(message = "La ciudad es obligatoria")
    private String ciudad;

    @NotBlank(message = "La dirección es obligatoria")
    private String direccion;

    @NotBlank(message = "La descripción es obligatoria")
    private String descripcion;

    private String imagen;

    @NotNull(message = "El precio por noche es obligatorio")
    private BigDecimal precioNoche;

    @NotNull(message = "La capacidad es obligatoria")
    private Integer capacidad;

    private List<Long> servicioIds;
}
