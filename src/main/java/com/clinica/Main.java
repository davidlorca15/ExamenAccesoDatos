package com.clinica;

import com.clinica.data.MascotaDTO;
import com.clinica.model.Mascota;
import com.clinica.model.Visita;
import com.clinica.service.FicheroService;
import com.clinica.service.HibernateService;
import com.clinica.service.JdbcService;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Scanner;

public class Main {

    public static void main(String[] args) {
        FicheroService ficheroService = new FicheroService();
        HibernateService hibernateService = new HibernateService();
        JdbcService jdbcService = new JdbcService();

        try (Scanner sc = new Scanner(System.in)) {
            // Mostrar agenda al ejecutar (desde mascotas.json para hoy)
            System.out.println("=== AGENDA (hoy) ===");
            mostrarAgendaHoy(ficheroService);

            boolean salir = false;
            while (!salir) {
                System.out.println("\n=== MENU CLINICA ===");
                System.out.println("1) Mostrar agenda (hoy)");
                System.out.println("2) Registrar mascota con visita");
                System.out.println("3) Generar agenda en un .txt");
                System.out.println("4) Registrar visita (JDBC)");
                System.out.println("5) Ver facturacion por mascota (JDBC)");
                System.out.println("6) Buscar ficha completa (Hibernate)");
                System.out.println("7) Mover visita (Hibernate)");
                System.out.println("8) Visitas caras (> 50.00) (Hibernate)");
                System.out.println("0) Salir");
                System.out.print("Opcion: ");
                String op = sc.nextLine().trim();

                try {
                    switch (op) {
                        case "1":
                            mostrarAgendaHoy(ficheroService);
                            break;
                        case "2":
                            registrarMascotaConVisita(sc, hibernateService);
                            break;
                        case "3":
                            generarAgendaTxt(sc, ficheroService);
                            break;
                        case "4":
                            registrarVisitaDesdeConsola(sc, jdbcService);
                            break;
                        case "5":
                            verFacturacionPorMascota(jdbcService);
                            break;
                        case "6":
                            buscarFichaCompleta(sc, hibernateService);
                            break;
                        case "7":
                            moverVisitaDesdeConsola(sc, hibernateService);
                            break;
                        case "8":
                            visitasCaras(hibernateService);
                            break;
                        case "0":
                            salir = true;
                            break;
                        default:
                            System.out.println("Opcion no valida.");
                    }
                } catch (Exception e) {
                    System.out.println("Error: " + e.getMessage());
                }
            }
        } finally {
            hibernateService.cerrar();
        }
        System.out.println("Fin.");
    }

    private static void mostrarAgendaHoy(FicheroService ficheroService) {
        try {
            List<MascotaDTO> mascotas = ficheroService.leerMascotas("mascotas.json");
            LocalDate hoy = LocalDate.now();
            System.out.println("Fecha: " + hoy);
            ficheroService.generarAgenda(mascotas, hoy, "agenda_" + hoy + ".txt");
        } catch (Exception e) {
            System.out.println("No se pudo mostrar agenda: " + e.getMessage());
        }
    }

    private static void registrarMascotaConVisita(Scanner sc, HibernateService hibernateService) {
        System.out.println("--- Registrar mascota con visita ---");
        System.out.print("Nombre mascota: ");
        String nombre = sc.nextLine().trim();
        System.out.print("Especie: ");
        String especie = sc.nextLine().trim();
        System.out.print("Fecha nacimiento (AAAA-MM-DD): ");
        LocalDate fn = LocalDate.parse(sc.nextLine().trim());
        System.out.print("Nombre dueno: ");
        String dueno = sc.nextLine().trim();
        System.out.print("Telefono dueno: ");
        String tel = sc.nextLine().trim();

        System.out.print("Fecha visita (AAAA-MM-DD): ");
        LocalDate fv = LocalDate.parse(sc.nextLine().trim());
        System.out.print("Motivo visita: ");
        String motivo = sc.nextLine().trim();
        System.out.print("Importe visita (ej. 30.00): ");
        BigDecimal imp = new BigDecimal(sc.nextLine().trim().replace(",", "."));

        Mascota nueva = new Mascota(nombre, especie, fn, dueno, tel, null);
        Visita v = new Visita(fv, motivo, imp);
        Mascota guardada = hibernateService.guardarMascotaConVisitas(nueva, List.of(v));
        System.out.println("Mascota guardada con ID #" + guardada.getId());
    }

    private static void generarAgendaTxt(Scanner sc, FicheroService ficheroService) {
        try {
            System.out.print("Fecha para agenda (AAAA-MM-DD): ");
            LocalDate dia = LocalDate.parse(sc.nextLine().trim());
            List<MascotaDTO> mascotas = ficheroService.leerMascotas("mascotas.json");
            String ruta = "agenda_" + dia + ".txt";
            ficheroService.generarAgenda(mascotas, dia, ruta);
            System.out.println("Agenda generada en: " + ruta);
        } catch (Exception e) {
            System.out.println("No se pudo generar agenda: " + e.getMessage());
        }
    }

    private static void registrarVisitaDesdeConsola(Scanner sc, JdbcService jdbcService) {
        try {
            System.out.print("ID mascota: ");
            int idMascota = Integer.parseInt(sc.nextLine().trim());
            System.out.print("Fecha (AAAA-MM-DD): ");
            LocalDate fecha = LocalDate.parse(sc.nextLine().trim());
            System.out.print("Motivo: ");
            String motivo = sc.nextLine().trim();
            System.out.print("Importe (ej. 45.00): ");
            BigDecimal importe = new BigDecimal(sc.nextLine().trim().replace(",", "."));
            jdbcService.registrarVisita(idMascota, fecha, motivo, importe);
            System.out.println("Visita registrada.");
        } catch (Exception e) {
            System.out.println("No se pudo registrar visita: " + e.getMessage());
        }
    }

    private static void verFacturacionPorMascota(JdbcService jdbcService) {
        try {
            System.out.println("--- Facturacion por mascota ---");
            jdbcService.facturacionPorMascota()
                    .forEach((id, total) -> System.out.println("Mascota #" + id + ": " + total + " EUR"));
        } catch (Exception e) {
            System.out.println("Error facturacion: " + e.getMessage());
        }
    }

    private static void buscarFichaCompleta(Scanner sc, HibernateService hibernateService) {
        try {
            System.out.print("ID mascota: ");
            int id = Integer.parseInt(sc.nextLine().trim());
            Mascota ficha = hibernateService.buscarFichaCompleta(id);
            if (ficha == null) {
                System.out.println("No existe mascota con ID " + id);
                return;
            }
            System.out.println("--- Ficha #" + ficha.getId() + " " + ficha.getNombre()
                    + " (dueno: " + ficha.getNombreDueno() + ") ---");
            if (ficha.getVisitas() == null || ficha.getVisitas().isEmpty()) {
                System.out.println("Sin visitas.");
            } else {
                for (Visita v : ficha.getVisitas()) {
                    System.out.println(v.getFecha() + " | " + v.getMotivo() + " | " + v.getImporte());
                }
            }
        } catch (Exception e) {
            System.out.println("Error buscando ficha: " + e.getMessage());
        }
    }

    private static void moverVisitaDesdeConsola(Scanner sc, HibernateService hibernateService) {
        try {
            System.out.print("ID visita: ");
            int visitaId = Integer.parseInt(sc.nextLine().trim());
            System.out.print("ID mascota destino: ");
            int destinoId = Integer.parseInt(sc.nextLine().trim());
            hibernateService.moverVisita(visitaId, destinoId);
            System.out.println("Visita movida.");
        } catch (Exception e) {
            System.out.println("No se pudo mover visita: " + e.getMessage());
        }
    }

    private static void visitasCaras(HibernateService hibernateService) {
        try {
            System.out.println("--- Visitas caras (> 50.00) ---");
            List<Visita> lista = hibernateService.visitasCaras(new BigDecimal("50.00"));
            if (lista.isEmpty()) {
                System.out.println("No hay visitas > 50.00");
                return;
            }
            for (Visita v : lista) {
                System.out.println(v.getFecha() + " | " + v.getMotivo() + " | " + v.getImporte()
                        + " | " + (v.getMascota() != null ? v.getMascota().getNombre() : "N/A")
                        + " | " + (v.getMascota() != null ? v.getMascota().getNombreDueno() : "N/A"));
            }
        } catch (Exception e) {
            System.out.println("Error: " + e.getMessage());
        }
    }
}
