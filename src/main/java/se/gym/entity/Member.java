package se.gym.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.JoinTable;
import jakarta.persistence.ManyToMany;
import jakarta.persistence.Table;
import org.hibernate.proxy.HibernateProxy;

import java.util.HashSet;
import java.util.Objects;
import java.util.Set;

/** Fördjupning: en medlem kan boka många pass och ett pass kan ha många medlemmar (N:M). */
@Entity
@Table(name = "`member`")   // backticks: MEMBER är ett nyckelord i MySQL sedan version 8
public class Member {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @Column(nullable = false, length = 100)
    private String name;

    @Column(nullable = false, unique = true, length = 150)
    private String email;

    // Ägande sida: kopplingstabellen booking (member_id, workout_class_id)
    @ManyToMany
    @JoinTable(
            name = "booking",
            joinColumns = @JoinColumn(name = "member_id"),
            inverseJoinColumns = @JoinColumn(name = "workout_class_id"))
    private Set<WorkoutClass> workoutClasses = new HashSet<>();

    protected Member() {
        // krävs av JPA
    }

    public Member(String name, String email) {
        this.name = name;
        this.email = email;
    }

    public Integer getId() { return id; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
    public Set<WorkoutClass> getWorkoutClasses() { return workoutClasses; }

    /** Hjälpmetod: bokar passet och uppdaterar båda sidor av relationen. */
    public void book(WorkoutClass workoutClass) {
        workoutClasses.add(workoutClass);
        workoutClass.getMembers().add(this);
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
        Member that = (Member) o;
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
        return "Member{id=" + id + ", name='" + name + "', email='" + email + "'}";
    }
}
