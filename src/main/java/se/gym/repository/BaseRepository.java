package se.gym.repository;

import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityManagerFactory;
import jakarta.persistence.EntityTransaction;

import java.util.function.Consumer;
import java.util.function.Function;

/**
 * Gemensam bas för repositoryn, byggd efter lärarens ActorRepository:
 * - EntityManagerFactory skickas in i konstruktorn.
 * - inTransaction/inTransactionVoid kör skrivande arbete i en transaktion:
 *   begin → arbete → commit, och rollback om något går fel.
 * - EntityManager öppnas i try-with-resources och stängs därför alltid.
 */
public abstract class BaseRepository {

    protected final EntityManagerFactory emf;

    protected BaseRepository(EntityManagerFactory emf) {
        this.emf = emf;
    }

    /** Kör arbete som returnerar ett värde i en transaktion. */
    protected <T> T inTransaction(Function<EntityManager, T> work) {
        try (EntityManager em = emf.createEntityManager()) {
            EntityTransaction tx = em.getTransaction();
            try {
                tx.begin();
                T result = work.apply(em);
                tx.commit();
                return result;
            } catch (RuntimeException e) {
                if (tx.isActive()) {   // bara en pågående transaktion kan rullas tillbaka
                    tx.rollback();
                }
                throw e;
            }
        }
    }

    /** Kör arbete utan returvärde i en transaktion. */
    protected void inTransactionVoid(Consumer<EntityManager> work) {
        inTransaction(em -> {
            work.accept(em);
            return null;
        });
    }
}
