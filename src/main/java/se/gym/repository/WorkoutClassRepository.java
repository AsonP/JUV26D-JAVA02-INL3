package se.gym.repository;

import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityManagerFactory;
import se.gym.entity.Instructor;
import se.gym.entity.WorkoutClass;

import java.time.DayOfWeek;
import java.util.List;
import java.util.Optional;

/**
 * CRUD för träningspass.
 * - Skrivande metoder (create, update, delete) körs via inTransaction: commit, eller rollback vid fel.
 * - Läsande metoder öppnar en EntityManager i try-with-resources, så den stängs alltid.
 * - JOIN FETCH hämtar instruktören i samma fråga, så den går att läsa
 *   även efter att EntityManager har stängts.
 */
public class WorkoutClassRepository extends BaseRepository {

    public WorkoutClassRepository(EntityManagerFactory emf) {
        super(emf);
    }

    // ---------------------------------------------------------------- CREATE

    /** Sparar ett nytt pass och kopplar det till instruktören med angivet id. */
    public WorkoutClass create(WorkoutClass workoutClass, Integer instructorId) {
        return inTransaction(em -> {
            Instructor instructor = em.find(Instructor.class, instructorId);
            if (instructor == null) {
                throw new IllegalArgumentException("Instruktör med id " + instructorId + " finns inte");
            }
            instructor.addWorkoutClass(workoutClass);   // sätter båda sidor av relationen
            em.persist(workoutClass);
            return workoutClass;
        });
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
        return inTransaction(em -> {
            if (workoutClass.getId() == null || em.find(WorkoutClass.class, workoutClass.getId()) == null) {
                throw new IllegalArgumentException("Passet finns inte i databasen och kan inte uppdateras");
            }
            return em.merge(workoutClass);
        });
    }

    // ---------------------------------------------------------------- DELETE

    /** Tar bort passet. Returnerar true om något togs bort. Bokningar tas bort via ON DELETE CASCADE. */
    public boolean delete(Integer id) {
        return inTransaction(em -> {
            WorkoutClass workoutClass = em.find(WorkoutClass.class, id);
            if (workoutClass == null) {
                return false;
            }
            em.remove(workoutClass);
            return true;
        });
    }
}
