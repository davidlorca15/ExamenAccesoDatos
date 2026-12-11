package com.clinica.service;

import com.clinica.model.Mascota;
import com.clinica.model.Visita;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;
import org.hibernate.Session;
import org.hibernate.SessionFactory;
import org.hibernate.Transaction;
import org.hibernate.cfg.Configuration;

public class HibernateService {

    private final SessionFactory sessionFactory;

    public HibernateService() {
        this.sessionFactory = new Configuration().configure().buildSessionFactory();
    }

    public Mascota guardarMascotaConVisitas(Mascota mascota, List<Visita> visitas) {
        Transaction tx = null;
        try (Session session = sessionFactory.openSession()) {
            tx = session.beginTransaction();
            if (visitas != null) {
                for (Visita v : visitas) {
                    mascota.agregarVisita(v);
                }
            }
            recalcularUltimaVisita(mascota);
            session.persist(mascota);
            tx.commit();
            return mascota;
        } catch (Exception e) {
            if (tx != null && tx.isActive()) {
                tx.rollback();
            }
            throw e;
        }
    }

    public Mascota buscarFichaCompleta(Integer id) {
        try (Session session = sessionFactory.openSession()) {
            return session.createQuery(
                            "SELECT DISTINCT m FROM Mascota m LEFT JOIN FETCH m.visitas WHERE m.id = :id",
                            Mascota.class
                    )
                    .setParameter("id", id)
                    .uniqueResult();
        }
    }

    public void moverVisita(Integer visitaId, Integer mascotaDestinoId) {
        Transaction tx = null;
        try (Session session = sessionFactory.openSession()) {
            tx = session.beginTransaction();

            Visita visita = session.find(Visita.class, visitaId);
            if (visita == null) {
                throw new IllegalArgumentException("No existe ninguna visita con ID: " + visitaId);
            }
            Mascota destino = session.find(Mascota.class, mascotaDestinoId);
            if (destino == null) {
                throw new IllegalArgumentException("No existe ninguna mascota con ID: " + mascotaDestinoId);
            }

            Mascota origen = visita.getMascota();
            if (origen != null && origen.getId().equals(destino.getId())) {
                tx.commit();
                return;
            }

            if (origen != null) {
                origen.eliminarVisita(visita);
            }
            destino.agregarVisita(visita);
            recalcularUltimaVisita(origen);
            recalcularUltimaVisita(destino);

            tx.commit();
        } catch (Exception e) {
            if (tx != null && tx.isActive()) {
                tx.rollback();
            }
            throw e;
        }
    }

    public List<Visita> visitasCaras(BigDecimal importeMinimo) {
        try (Session session = sessionFactory.openSession()) {
            return session.createQuery(
                            "SELECT v FROM Visita v JOIN FETCH v.mascota WHERE v.importe > :minimo ORDER BY v.importe DESC",
                            Visita.class
                    )
                    .setParameter("minimo", importeMinimo)
                    .list();
        }
    }

    public List<Mascota> listarMascotas() {
        try (Session session = sessionFactory.openSession()) {
            return session.createQuery("FROM Mascota ORDER BY id", Mascota.class).list();
        }
    }

    public void cerrar() {
        if (sessionFactory != null && !sessionFactory.isClosed()) {
            sessionFactory.close();
        }
    }

    private void recalcularUltimaVisita(Mascota mascota) {
        if (mascota == null) {
            return;
        }
        LocalDate ultima = mascota.getVisitas().stream()
                .map(Visita::getFecha)
                .filter(f -> f != null)
                .max(Comparator.naturalOrder())
                .orElse(null);
        mascota.setUltimaVisita(ultima);
    }
}