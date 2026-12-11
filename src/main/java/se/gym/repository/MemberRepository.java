package se.gym.repository;

import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityManagerFactory;
import jakarta.persistence.EntityTransaction;
import se.gym.entity.Member;
import se.gym.entity.WorkoutClass;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** Fördjupning: medlemmar och bokningar (N:M via kopplingstabellen booking). */
public class MemberRepository {

    private final EntityManagerFactory emf;

    /** Resultatrad för "antal bokningar per pass". */
    public record BookingCount(String workoutClassName, int maxSpots, long bookings) {
    }

    public MemberRepository(EntityManagerFactory emf) {
        this.emf = emf;
    }

    public List<Member> findAll() {
        try (EntityManager em = emf.createEntityManager()) {
            return em.createQuery("select m from Member m order by m.id", Member.class)
                    .getResultList();
        }
    }

    /**
     * Bokar en medlem på ett pass. Körs i en transaktion.
     * Kastar IllegalStateException om medlemmen redan är bokad eller om passet är fullt,
     * och då rullas transaktionen tillbaka.
     */
    public void book(Integer memberId, Integer workoutClassId) {
        try (EntityManager em = emf.createEntityManager()) {
            EntityTransaction tx = em.getTransaction();
            try {
                tx.begin();
                Member member = em.find(Member.class, memberId);
                WorkoutClass workoutClass = em.find(WorkoutClass.class, workoutClassId);
                if (member == null || workoutClass == null) {
                    throw new IllegalArgumentException("Medlem eller pass finns inte");
                }
                if (member.getWorkoutClasses().contains(workoutClass)) {
                    throw new IllegalStateException(member.getName() + " är redan bokad på " + workoutClass.getName());
                }
                if (workoutClass.getMembers().size() >= workoutClass.getMaxSpots()) {
                    throw new IllegalStateException(workoutClass.getName() + " är fullbokat");
                }
                // Hjälpmetoden uppdaterar båda sidor. Member är ägande sida, så det är
                // Member.workoutClasses som ger raden i booking vid commit.
                member.book(workoutClass);
                tx.commit();
            } catch (RuntimeException e) {
                if (tx.isActive()) {
                    tx.rollback();
                }
                throw e;
            }
        }
    }

    /** Visar en medlems bokade pass, med instruktör, sorterade på veckodag och tid. */
    public List<WorkoutClass> findWorkoutClassesForMember(Integer memberId) {
        try (EntityManager em = emf.createEntityManager()) {
            List<WorkoutClass> result = new ArrayList<>(em.createQuery("""
                            select wc from Member m
                            join m.workoutClasses wc
                            join fetch wc.instructor
                            where m.id = :memberId""", WorkoutClass.class)
                    .setParameter("memberId", memberId)
                    .getResultList());
            // Sorteras i Java: veckodagen ligger som text i databasen, och där
            // skulle order by ge bokstavsordning (FRIDAY före MONDAY).
            result.sort(Comparator.comparing(WorkoutClass::getWeekday)
                    .thenComparing(WorkoutClass::getStartTime));
            return result;
        }
    }

    /** Antal bokningar per pass (motsvarar SQL-frågan i README.md). */
    public List<BookingCount> countBookingsPerClass() {
        try (EntityManager em = emf.createEntityManager()) {
            List<Object[]> rows = em.createQuery("""
                            select wc.name, wc.maxSpots, count(m)
                            from WorkoutClass wc
                            left join wc.members m
                            group by wc.id, wc.name, wc.maxSpots
                            order by count(m) desc, wc.name""", Object[].class)
                    .getResultList();
            return rows.stream()
                    .map(row -> new BookingCount((String) row[0], (Integer) row[1], (Long) row[2]))
                    .toList();
        }
    }
}
