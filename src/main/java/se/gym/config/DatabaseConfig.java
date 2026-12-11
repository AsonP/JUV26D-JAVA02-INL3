package se.gym.config;

import jakarta.persistence.EntityManagerFactory;
import jakarta.persistence.Persistence;
import jakarta.persistence.PersistenceConfiguration;
import se.gym.entity.Instructor;
import se.gym.entity.Member;
import se.gym.entity.WorkoutClass;

/**
 * Konfiguration i Java-kod i stället för persistence.xml (Jakarta Persistence 3.2),
 * på samma sätt som lärarens JPAMain.
 *
 * Hibernate sköter anslutningarna till databasen själv. När EntityManagerFactory
 * stängs stänger Hibernate också alla anslutningar.
 *
 * Anslutningsuppgifterna läses från miljövariabler (som IntelliJ hämtar från .env),
 * så inga lösenord finns i koden:
 *   MYSQL_URL   t.ex. jdbc:mysql://localhost:3309/gymdb
 *   MYSQL_USER  t.ex. root
 *   MYSQL_PASS  lösenordet
 */
public final class DatabaseConfig {

    private DatabaseConfig() {
    }

    /** Skapar EntityManagerFactory. Den som anropar ansvarar för att stänga den. */
    public static EntityManagerFactory createEntityManagerFactory() {
        PersistenceConfiguration config = new PersistenceConfiguration("gymdb")
                .managedClass(Instructor.class)
                .managedClass(WorkoutClass.class)
                .managedClass(Member.class)
                .property(PersistenceConfiguration.JDBC_URL, requireEnv("MYSQL_URL"))
                .property(PersistenceConfiguration.JDBC_USER, requireEnv("MYSQL_USER"))
                .property(PersistenceConfiguration.JDBC_PASSWORD, requireEnv("MYSQL_PASS"))
                // Hibernate ska inte skapa eller ändra tabeller – det gör sql/create.sql
                .property("jakarta.persistence.schema-generation.database.action", "none")
                // Visa SQL:en som Hibernate skickar, som i lärarens exempel
                .property("hibernate.show_sql", "true")
                .property("hibernate.format_sql", "true")
                .property("hibernate.highlight_sql", "true");

        return Persistence.createEntityManagerFactory(config);
    }

    private static String requireEnv(String name) {
        String value = System.getenv(name);
        if (value == null || value.isBlank()) {
            throw new IllegalStateException("Miljövariabeln " + name
                    + " saknas. Lägg in .env-filen under Environment variables i körkonfigurationen i IntelliJ.");
        }
        return value;
    }
}
