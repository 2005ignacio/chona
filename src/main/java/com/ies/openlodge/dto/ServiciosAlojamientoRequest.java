package com.ies.openlodge.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class ServiciosAlojamientoRequest {

    private List<Long> servicioIds;
}
