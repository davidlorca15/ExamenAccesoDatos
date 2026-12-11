package com.clinica.data;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.math.BigDecimal;
import java.time.LocalDate;

@JsonIgnoreProperties(ignoreUnknown = true)
public record VisitaDTO(
        LocalDate fecha,
        String motivo,
        BigDecimal importe
) {
}