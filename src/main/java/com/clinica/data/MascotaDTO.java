package com.clinica.data;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.time.LocalDate;
import java.util.List;

@JsonIgnoreProperties(ignoreUnknown = true)
public record MascotaDTO(
        String nombre,
        String especie,
        LocalDate fechaNacimiento,
        String nombreDueno,
        String telefonoDueno,
        List<com.clinica.data.VisitaDTO> visitas
) {
    public MascotaDTO {
        visitas = visitas == null ? List.of() : List.copyOf(visitas);
    }
}