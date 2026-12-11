package com.clinica.service;

import com.clinica.data.MascotaDTO;
import com.clinica.data.VisitaDTO;
import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.Date;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

public class JdbcService {

    private final String url;
    private final String usuario;
    private final String password;

    public JdbcService() {
        this(
                "jdbc:mysql://localhost:3307/veterinaria?useSSL=false&serverTimezone=UTC&allowPublicKeyRetrieval=true",
                "root",
                "root123"
        );
    }

    public JdbcService(String url, String usuario, String password) {
        this.url = url;
        this.usuario = usuario;
        this.password = password;
    }

    public Connection getConnection() throws SQLException {
        return DriverManager.getConnection(url, usuario, password);
    }

    public int importarMascotas(List<MascotaDTO> mascotas) throws SQLException {
        String sqlExiste = "SELECT COUNT(*) FROM mascota WHERE nombre = ? AND nombre_dueno = ?";
        String sqlMascota = "INSERT INTO mascota (nombre, especie, fecha_nacimiento, nombre_dueno, telefono_dueno, ultima_visita) "
                + "VALUES (?, ?, ?, ?, ?, ?)";
        String sqlVisita = "INSERT INTO visita (fecha, motivo, importe, mascota_id) VALUES (?, ?, ?, ?)";
        int insertadas = 0;

        try (Connection conn = getConnection()) {
            conn.setAutoCommit(false);
            try (PreparedStatement psExiste = conn.prepareStatement(sqlExiste);
                 PreparedStatement psMascota = conn.prepareStatement(sqlMascota, Statement.RETURN_GENERATED_KEYS);
                 PreparedStatement psVisita = conn.prepareStatement(sqlVisita)) {

                for (MascotaDTO m : mascotas) {
                    psExiste.setString(1, m.nombre());
                    psExiste.setString(2, m.nombreDueno());
                    try (ResultSet rs = psExiste.executeQuery()) {
                        rs.next();
                        if (rs.getInt(1) > 0) {
                            continue;
                        }
                    }

                    LocalDate ultima = m.visitas().stream()
                            .map(VisitaDTO::fecha)
                            .filter(Objects::nonNull)
                            .max(Comparator.naturalOrder())
                            .orElse(null);

                    psMascota.setString(1, m.nombre());
                    psMascota.setString(2, m.especie());
                    psMascota.setObject(3, m.fechaNacimiento());
                    psMascota.setString(4, m.nombreDueno());
                    psMascota.setString(5, m.telefonoDueno());
                    psMascota.setObject(6, ultima);
                    psMascota.executeUpdate();

                    int mascotaId;
                    try (ResultSet keys = psMascota.getGeneratedKeys()) {
                        keys.next();
                        mascotaId = keys.getInt(1);
                    }

                    for (VisitaDTO v : m.visitas()) {
                        psVisita.setObject(1, v.fecha());
                        psVisita.setString(2, v.motivo());
                        psVisita.setBigDecimal(3, v.importe());
                        psVisita.setInt(4, mascotaId);
                        psVisita.executeUpdate();
                    }
                    insertadas++;
                }
                conn.commit();
            } catch (SQLException e) {
                conn.rollback();
                throw e;
            }
        }
        return insertadas;
    }

    public void registrarVisita(int mascotaId, LocalDate fecha, String motivo, BigDecimal importe) throws SQLException {
        String sqlVisita = "INSERT INTO visita (fecha, motivo, importe, mascota_id) VALUES (?, ?, ?, ?)";
        String sqlMascota = "UPDATE mascota SET ultima_visita = ? WHERE id = ?";

        try (Connection conn = getConnection()) {
            conn.setAutoCommit(false);
            try (PreparedStatement psVisita = conn.prepareStatement(sqlVisita);
                 PreparedStatement psMascota = conn.prepareStatement(sqlMascota)) {

                psVisita.setObject(1, fecha);
                psVisita.setString(2, motivo);
                psVisita.setBigDecimal(3, importe);
                psVisita.setInt(4, mascotaId);
                psVisita.executeUpdate();

                psMascota.setObject(1, fecha);
                psMascota.setInt(2, mascotaId);
                if (psMascota.executeUpdate() == 0) {
                    throw new SQLException("No existe ninguna mascota con ID: " + mascotaId);
                }
                conn.commit();
            } catch (SQLException e) {
                conn.rollback();
                throw e;
            }
        }
    }

    public Map<Integer, BigDecimal> facturacionPorMascota() throws SQLException {
        String sql = "SELECT m.id, COALESCE(SUM(v.importe), 0.00) AS total "
                + "FROM mascota m LEFT JOIN visita v ON v.mascota_id = m.id "
                + "GROUP BY m.id ORDER BY m.id";
        Map<Integer, BigDecimal> resultado = new LinkedHashMap<>();

        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                resultado.put(rs.getInt("id"), rs.getBigDecimal("total"));
            }
        }
        return resultado;
    }

    public List<String> listarResumenMascotas() throws SQLException {
        String sql = "SELECT id, nombre, especie, nombre_dueno, ultima_visita FROM mascota ORDER BY id";
        List<String> resultado = new ArrayList<>();

        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                int id = rs.getInt("id");
                String nombre = rs.getString("nombre");
                String especie = rs.getString("especie");
                String dueno = rs.getString("nombre_dueno");
                Date ultimaVisitaSql = rs.getDate("ultima_visita");
                LocalDate ultimaVisita = ultimaVisitaSql != null ? ultimaVisitaSql.toLocalDate() : null;

                resultado.add("#" + id + " - " + nombre + " (" + especie + ") | Dueño: " + dueno
                        + " | Última visita: " + ultimaVisita);
            }
        }
        return resultado;
    }

    public boolean actualizarTelefonoDueno(int mascotaId, String nuevoTelefono) throws SQLException {
        String sql = "UPDATE mascota SET telefono_dueno = ? WHERE id = ?";

        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, nuevoTelefono);
            ps.setInt(2, mascotaId);
            return ps.executeUpdate() > 0;
        }
    }

    public BigDecimal calcularTotalFacturadoMascota(int mascotaId) throws SQLException {
        String sql = "SELECT COALESCE(SUM(importe), 0.00) AS total FROM visita WHERE mascota_id = ?";

        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, mascotaId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    BigDecimal total = rs.getBigDecimal("total");
                    return total != null ? total : BigDecimal.ZERO;
                }
            }
        }
        return BigDecimal.ZERO;
    }
}