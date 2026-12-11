package se.gym.repository;

import jakarta.persistence.EntityGraph;
import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityManagerFactory;
import se.gym.entity.Instructor;

import java.util.Map;
import java.util.Optional;

/**
 * Läser instruktörer med deras pass (1:N från @OneToMany-sidan).
 * Visar entity graph som alternativ till join fetch, som i lärarens OneToManyMain.
 */
public class InstructorRepository {

    private final EntityManagerFactory emf;

    public InstructorRepository(EntityManagerFactory emf) {
        this.emf = emf;
    }

    /**
     * Hämtar instruktören och alla pass i en enda fråga med den namngivna entity graphen
     * "Instructor.withWorkoutClasses". Utan grafen är listan lazy och kan inte läsas
     * efter att EntityManager har stängts.
     */
    public Optional<Instructor> findByIdWithWorkoutClasses(Integer id) {
        try (EntityManager em = emf.createEntityManager()) {
            EntityGraph<?> graph = em.getEntityGraph("Instructor.withWorkoutClasses");
            Instructor instructor = em.find(Instructor.class, id,
                    Map.of("jakarta.persistence.fetchgraph", graph));
            return Optional.ofNullable(instructor);
        }
    }
}
