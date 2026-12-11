package se.gym.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.NamedAttributeNode;
import jakarta.persistence.NamedEntityGraph;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import org.hibernate.proxy.HibernateProxy;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/** En instruktör leder många pass (1:N). */
@Entity
@Table(name = "instructor")
// Namngiven entity graph: hämtar instruktören tillsammans med alla pass i samma fråga
// (som lärarens Organization.withMembers). Används i InstructorRepository.
@NamedEntityGraph(name = "Instructor.withWorkoutClasses",
        attributeNodes = @NamedAttributeNode("workoutClasses"))
public class Instructor {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)   // AUTO_INCREMENT i MySQL
    private Integer id;

    @Column(nullable = false, length = 100)
    private String name;

    @Column(nullable = false, length = 20)
    private String phone;

    // Inverterad sida: kopplingen ägs av WorkoutClass.instructor (kolumnen instructor_id)
    @OneToMany(mappedBy = "instructor")
    private List<WorkoutClass> workoutClasses = new ArrayList<>();

    protected Instructor() {
        // krävs av JPA
    }

    public Instructor(String name, String phone) {
        this.name = name;
        this.phone = phone;
    }

    public Integer getId() { return id; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getPhone() { return phone; }
    public void setPhone(String phone) { this.phone = phone; }
    public List<WorkoutClass> getWorkoutClasses() { return workoutClasses; }

    /** Hjälpmetod: kopplar passet till instruktören och uppdaterar båda sidor av relationen. */
    public void addWorkoutClass(WorkoutClass workoutClass) {
        workoutClasses.add(workoutClass);
        workoutClass.setInstructor(this);
    }

    // equals/hashCode som i lärarens kod: tar hänsyn till Hibernates proxyobjekt.
    // Två objekt är lika om de har samma id. hashCode är densamma för alla objekt av klassen,
    // så den ändras inte när id sätts vid persist (viktigt när objekten ligger i en Set).
    @Override
    public final boolean equals(Object o) {
        if (this == o) return true;
        if (o == null) return false;
        Class<?> oEffectiveClass = o instanceof HibernateProxy proxy
                ? proxy.getHibernateLazyInitializer().getPersistentClass() : o.getClass();
        Class<?> thisEffectiveClass = this instanceof HibernateProxy proxy
                ? proxy.getHibernateLazyInitializer().getPersistentClass() : this.getClass();
        if (thisEffectiveClass != oEffectiveClass) return false;
        Instructor that = (Instructor) o;
        return getId() != null && Objects.equals(getId(), that.getId());
    }

    @Override
    public final int hashCode() {
        return this instanceof HibernateProxy proxy
                ? proxy.getHibernateLazyInitializer().getPersistentClass().hashCode()
                : getClass().hashCode();
    }

    @Override
    public String toString() {
        // workoutClasses tas inte med – listan är lazy och kan inte läsas när EntityManager är stängd
        return "Instructor{id=" + id + ", name='" + name + "', phone='" + phone + "'}";
    }
}
