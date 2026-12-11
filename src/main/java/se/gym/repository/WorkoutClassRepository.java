package se.gym.repository;

import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityManagerFactory;
import jakarta.persistence.EntityTransaction;
import se.gym.entity.Instructor;
import se.gym.entity.WorkoutClass;

import java.time.DayOfWeek;
import java.util.List;
import java.util.Optional;

/**
 * CRUD för träningspass.
 * - Varje metod öppnar en egen EntityManager i try-with-resources, så den stängs alltid.
 * - Skrivande metoder (create, update, delete) körs i en transaktion:
 *   begin → arbete → commit, och rollback i catch om något går fel.
 * - Läsande metoder använder join fetch så att instruktören är laddad
 *   även efter att EntityManager har stängts.
 */
public class WorkoutClassRepository {

    private final EntityManagerFactory emf;

    public WorkoutClassRepository(EntityManagerFactory emf) {
        this.emf = emf;
    }

    // ---------------------------------------------------------------- CREATE

    /** Sparar ett nytt pass och kopplar det till instruktören med angivet id. */
    public WorkoutClass create(WorkoutClass workoutClass, Integer instructorId) {
        try (EntityManager em = emf.createEntityManager()) {
            EntityTransaction tx = em.getTransaction();
            try {
                tx.begin();
                Instructor instructor = em.find(Instructor.class, instructorId);
                if (instructor == null) {
                    throw new IllegalArgumentException("Instruktör med id " + instructorId + " finns inte");
                }
                instructor.addWorkoutClass(workoutClass);   // sätter båda sidor av relationen
                em.persist(workoutClass);
                tx.commit();
                return workoutClass;
            } catch (RuntimeException e) {
                if (tx.isActive()) {
                    tx.rollback();
                }
                throw e;
            }
        }
    }

    // ---------------------------------------------------------------- READ

    public Optional<WorkoutClass> findById(Integer id) {
        try (EntityManager em = emf.createEntityManager()) {
            return em.createQuery("""
                            select wc from WorkoutClass wc
                            join fetch wc.instructor
                            where wc.id = :id""", WorkoutClass.class)
                    .setParameter("id", id)
                    .getResultStream()
                    .findFirst();
        }
    }

    public List<WorkoutClass> findAll() {
        try (EntityManager em = emf.createEntityManager()) {
            return em.createQuery("""
                            select wc from WorkoutClass wc
                            join fetch wc.instructor
                            order by wc.id""", WorkoutClass.class)
                    .getResultList();
        }
    }

    /** JPQL med namngiven parameter (:weekday) – ingen strängsammanfogning. */
    public List<WorkoutClass> findByWeekday(DayOfWeek weekday) {
        try (EntityManager em = emf.createEntityManager()) {
            return em.createQuery("""
                            select wc from WorkoutClass wc
                            join fetch wc.instructor
                            where wc.weekday = :weekday
                            order by wc.startTime""", WorkoutClass.class)
                    .setParameter("weekday", weekday)
                    .getResultList();
        }
    }

    // ---------------------------------------------------------------- UPDATE

    /** Uppdaterar ett befintligt pass (t.ex. ändrad tid eller antal platser) med merge. */
    public WorkoutClass update(WorkoutClass workoutClass) {
        try (EntityManager em = emf.createEntityManager()) {
            EntityTransaction tx = em.getTransaction();
            try {
                tx.begin();
                if (workoutClass.getId() == null || em.find(WorkoutClass.class, workoutClass.getId()) == null) {
                    throw new IllegalArgumentException("Passet finns inte i databasen och kan inte uppdateras");
                }
                WorkoutClass merged = em.merge(workoutClass);
                tx.commit();
                return merged;
            } catch (RuntimeException e) {
                if (tx.isActive()) {
                    tx.rollback();
                }
                throw e;
            }
        }
    }

    // ---------------------------------------------------------------- DELETE

    /** Tar bort passet. Returnerar true om något togs bort. Bokningar tas bort via ON DELETE CASCADE. */
    public boolean delete(Integer id) {
        try (EntityManager em = emf.createEntityManager()) {
            EntityTransaction tx = em.getTransaction();
            try {
                tx.begin();
                WorkoutClass workoutClass = em.find(WorkoutClass.class, id);
                if (workoutClass == null) {
                    tx.commit();          // inget att ta bort, avsluta transaktionen normalt
                    return false;
                }
                em.remove(workoutClass);
                tx.commit();
                return true;
            } catch (RuntimeException e) {
                if (tx.isActive()) {
                    tx.rollback();
                }
                throw e;
            }
        }
    }
}
