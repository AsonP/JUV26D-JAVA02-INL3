package se.gym;

import jakarta.persistence.EntityManagerFactory;
import se.gym.config.DatabaseConfig;
import se.gym.entity.Member;
import se.gym.entity.WorkoutClass;
import se.gym.repository.InstructorRepository;
import se.gym.repository.MemberRepository;
import se.gym.repository.WorkoutClassRepository;

import java.time.DayOfWeek;
import java.time.LocalTime;
import java.util.List;

/**
 * Visar alla CRUD-operationer i WorkoutClassRepository samt (fördjupning) medlemmar och bokningar.
 * Kör sql/create.sql först så att databasen har sin testdata.
 *
 * Miljövariabler i körkonfigurationen: MYSQL_URL, MYSQL_USER, MYSQL_PASS.
 */
public class Main {

    // Instansmetod som startpunkt (Java 25+), samma skrivsätt som lärarens exempel
    void main() {
        // EntityManagerFactory stängs automatiskt av try-with-resources, även vid fel.
        // Då stänger Hibernate också alla anslutningar till databasen.
        try (EntityManagerFactory emf = DatabaseConfig.createEntityManagerFactory()) {

            WorkoutClassRepository workoutRepo = new WorkoutClassRepository(emf);
            MemberRepository memberRepo = new MemberRepository(emf);
            InstructorRepository instructorRepo = new InstructorRepository(emf);

            // ---------------------------------------------------- findAll
            heading("findAll – alla pass");
            printList(workoutRepo.findAll());

            // ---------------------------------------------------- create
            heading("create – nytt pass (Zumba, torsdag 18:30, instruktör id 2)");
            WorkoutClass zumba = workoutRepo.create(
                    new WorkoutClass("Zumba", DayOfWeek.THURSDAY, LocalTime.of(18, 30), 25), 2);
            IO.println("Skapat: " + zumba);

            // ---------------------------------------------------- findById
            heading("findById – hämta det nya passet");
            Integer zumbaId = zumba.getId();
            workoutRepo.findById(zumbaId).ifPresentOrElse(
                    wc -> IO.println("Hittade: " + wc),
                    () -> IO.println("Hittade inget pass med id " + zumbaId));

            // ---------------------------------------------------- findByWeekday
            heading("findByWeekday – pass på måndagar, sorterade på starttid");
            printList(workoutRepo.findByWeekday(DayOfWeek.MONDAY));

            // ---------------------------------------------------- update
            heading("update – flytta Zumba till 19:00 och sätt 30 platser");
            WorkoutClass toUpdate = workoutRepo.findById(zumbaId).orElseThrow();
            toUpdate.setStartTime(LocalTime.of(19, 0));
            toUpdate.setMaxSpots(30);
            workoutRepo.update(toUpdate);
            IO.println("Efter update: " + workoutRepo.findById(zumbaId).orElseThrow());

            // ---------------------------------------------------- rollback-exempel
            heading("create med fel – max_spots = 0 bryter mot CHECK, transaktionen rullas tillbaka");
            try {
                workoutRepo.create(new WorkoutClass("Felpass", DayOfWeek.SUNDAY, LocalTime.of(10, 0), 0), 1);
                IO.println("Oväntat: passet sparades");
            } catch (RuntimeException e) {
                IO.println("Fel fångat, rollback gjord: " + e.getClass().getSimpleName());
            }
            IO.println("Antal pass efter misslyckad create: " + workoutRepo.findAll().size());

            // ---------------------------------------------------- delete
            heading("delete – ta bort Zumba");
            boolean deleted = workoutRepo.delete(zumbaId);
            IO.println("Borttaget: " + deleted);
            IO.println("findById efter delete: "
                    + workoutRepo.findById(zumbaId).map(WorkoutClass::toString).orElse("finns inte längre"));

            // ---------------------------------------------------- entity graph
            heading("Entity graph – instruktör (id 1) med alla pass, från @OneToMany-sidan");
            instructorRepo.findByIdWithWorkoutClasses(1).ifPresent(instructor -> {
                IO.println(instructor.getName() + " leder:");
                instructor.getWorkoutClasses().forEach(wc -> IO.println("   " + wc.getWeekday() + " "
                        + wc.getStartTime() + "  " + wc.getName()));
            });

            // ==================================================== Fördjupning
            heading("Fördjupning – alla medlemmar");
            List<Member> members = memberRepo.findAll();
            printList(members);

            heading("Fördjupning – bokningar per medlem");
            for (Member member : members) {
                IO.println(member.getName() + ":");
                memberRepo.findWorkoutClassesForMember(member.getId())
                        .forEach(wc -> IO.println("   " + wc.getWeekday() + " " + wc.getStartTime()
                                + "  " + wc.getName() + " (" + wc.getInstructor().getName() + ")"));
            }

            heading("Fördjupning – boka Lisa Ek (id 1) på Box (id 5)");
            bookAndReport(memberRepo, 1, 5);
            memberRepo.findWorkoutClassesForMember(1)
                    .forEach(wc -> IO.println("   " + wc.getWeekday() + " " + wc.getStartTime()
                            + "  " + wc.getName()));

            heading("Fördjupning – försök boka samma pass igen");
            bookAndReport(memberRepo, 1, 5);

            heading("Fördjupning – antal bokningar per pass");
            memberRepo.countBookingsPerClass().forEach(row ->
                    IO.println("   %-15s %d av %d platser".formatted(
                            row.workoutClassName(), row.bookings(), row.maxSpots())));
        }
    }

    private static void bookAndReport(MemberRepository memberRepo, int memberId, int workoutClassId) {
        try {
            memberRepo.book(memberId, workoutClassId);
            IO.println("Bokning klar.");
        } catch (IllegalStateException | IllegalArgumentException e) {
            IO.println("Bokningen gick inte: " + e.getMessage());
        }
    }

    private static void heading(String text) {
        IO.println();
        IO.println("=== " + text + " ===");
    }

    private static void printList(List<?> list) {
        list.forEach(item -> IO.println("   " + item));
    }
}
