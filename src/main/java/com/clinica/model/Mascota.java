package com.clinica.model;

import com.clinica.model.Visita;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

@Entity
@Table(name = "mascota")
public class Mascota {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @Column(name = "nombre", length = 50, nullable = false)
    private String nombre;

    @Column(name = "especie", length = 30, nullable = false)
    private String especie;

    @Column(name = "fecha_nacimiento")
    private LocalDate fechaNacimiento;

    @Column(name = "nombre_dueno", length = 80, nullable = false)
    private String nombreDueno;

    @Column(name = "telefono_dueno", length = 20)
    private String telefonoDueno;

    @Column(name = "ultima_visita")
    private LocalDate ultimaVisita;

    @OneToMany(mappedBy = "mascota", cascade = CascadeType.ALL)
    private List<Visita> visitas = new ArrayList<>();

    public Mascota() {
    }

    public Mascota(
            String nombre,
            String especie,
            LocalDate fechaNacimiento,
            String nombreDueno,
            String telefonoDueno,
            LocalDate ultimaVisita
    ) {
        this.nombre = nombre;
        this.especie = especie;
        this.fechaNacimiento = fechaNacimiento;
        this.nombreDueno = nombreDueno;
        this.telefonoDueno = telefonoDueno;
        this.ultimaVisita = ultimaVisita;
    }

    public void agregarVisita(Visita visita) {
        if (visita == null) {
            return;
        }
        visitas.add(visita);
        visita.setMascota(this);
    }

    public void eliminarVisita(Visita visita) {
        if (visita == null) {
            return;
        }
        visitas.remove(visita);
        if (visita.getMascota() == this) {
            visita.setMascota(null);
        }
    }

    public Integer getId() {
        return id;
    }

    public String getNombre() {
        return nombre;
    }

    public void setNombre(String nombre) {
        this.nombre = nombre;
    }

    public String getEspecie() {
        return especie;
    }

    public void setEspecie(String especie) {
        this.especie = especie;
    }

    public LocalDate getFechaNacimiento() {
        return fechaNacimiento;
    }

    public void setFechaNacimiento(LocalDate fechaNacimiento) {
        this.fechaNacimiento = fechaNacimiento;
    }

    public String getNombreDueno() {
        return nombreDueno;
    }

    public void setNombreDueno(String nombreDueno) {
        this.nombreDueno = nombreDueno;
    }

    public String getTelefonoDueno() {
        return telefonoDueno;
    }

    public void setTelefonoDueno(String telefonoDueno) {
        this.telefonoDueno = telefonoDueno;
    }

    public LocalDate getUltimaVisita() {
        return ultimaVisita;
    }

    public void setUltimaVisita(LocalDate ultimaVisita) {
        this.ultimaVisita = ultimaVisita;
    }

    public List<Visita> getVisitas() {
        return visitas;
    }

    public void setVisitas(List<Visita> visitas) {
        this.visitas = visitas == null ? new ArrayList<>() : visitas;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof Mascota other)) {
            return false;
        }
        return id != null && Objects.equals(id, other.id);
    }

    @Override
    public int hashCode() {
        return getClass().hashCode();
    }
}