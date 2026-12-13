package com.ies.openlodge.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class ServicioResponse {

    private Long id;
    private String nombre;
    private Boolean activo;
    private Long cantidadAlojamientos;
}
