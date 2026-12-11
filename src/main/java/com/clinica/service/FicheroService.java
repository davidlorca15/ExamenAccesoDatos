package com.clinica.service;

import com.clinica.data.MascotaDTO;
import com.clinica.data.VisitaDTO;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public class FicheroService {

    private final ObjectMapper objectMapper;

    public FicheroService() {
        this.objectMapper = new ObjectMapper();
        this.objectMapper.registerModule(new JavaTimeModule());
    }

    public List<MascotaDTO> leerMascotas(String nombreArchivo) {
        try {
            return leerMascotasDesdeClasspath(nombreArchivo);
        } catch (Exception e) {
            try {
                return leerMascotasDesdeArchivo(Path.of(nombreArchivo));
            } catch (Exception ex) {
                throw new RuntimeException("No se pudo cargar el archivo de mascotas: " + nombreArchivo, ex);
            }
        }
    }

    public List<MascotaDTO> leerMascotasDesdeClasspath(String recurso) throws IOException {
        try (InputStream is = getClass().getClassLoader().getResourceAsStream(recurso)) {
            if (is == null) {
                throw new IOException("Recurso no encontrado en classpath: " + recurso);
            }
            return objectMapper.readValue(is, new TypeReference<List<MascotaDTO>>() {});
        }
    }

    public List<MascotaDTO> leerMascotasDesdeArchivo(Path ruta) throws IOException {
        if (!Files.exists(ruta)) {
            throw new IOException("Archivo no encontrado en disco: " + ruta);
        }
        return objectMapper.readValue(ruta.toFile(), new TypeReference<List<MascotaDTO>>() {});
    }

    public void generarAgenda(List<MascotaDTO> mascotas, LocalDate fecha, String rutaArchivo) throws IOException {
        Path destino = Path.of(rutaArchivo);
        if (destino.getParent() != null) {
            Files.createDirectories(destino.getParent());
        }

        List<String[]> citas = new ArrayList<>();
        for (MascotaDTO m : mascotas) {
            for (VisitaDTO v : m.visitas()) {
                if (fecha.equals(v.fecha())) {
                    citas.add(new String[]{m.nombre(), v.motivo()});
                }
            }
        }
        citas.sort(Comparator.comparing(c -> c[0]));

        List<String> lineas = new ArrayList<>();
        lineas.add("AGENDA DEL " + fecha);
        if (citas.isEmpty()) {
            lineas.add("No hay visitas en esta fecha.");
        } else {
            for (String[] c : citas) {
                lineas.add(c[0] + " - " + c[1]);
            }
        }

        Files.write(destino, lineas, StandardCharsets.UTF_8);

        System.out.println();
        lineas.forEach(System.out::println);
        System.out.println("Agenda guardada en " + destino);
    }
}