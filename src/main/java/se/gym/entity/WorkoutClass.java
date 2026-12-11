package se.gym.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToMany;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import org.hibernate.proxy.HibernateProxy;

import java.time.DayOfWeek;
import java.time.LocalTime;
import java.util.HashSet;
import java.util.Objects;
import java.util.Set;

/** Ett träningspass. Många pass hör till en instruktör (N:1). */
@Entity
@Table(name = "workout_class")
public class WorkoutClass {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @Column(nullable = false, length = 100)
    private String name;

    // Sparas som text, t.ex. 'MONDAY', vilket matchar CHECK-villkoret i create.sql
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 9)
    private DayOfWeek weekday;

    @Column(name = "start_time", nullable = false)
    private LocalTime startTime;

    @Column(name = "max_spots", nullable = false)
    private int maxSpots;

    // Ägande sida av 1:N-relationen – här finns främmande nyckeln instructor_id
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "instructor_id", nullable = false)
    private Instructor instructor;

    // Fördjupning: inverterad sida av N:M-relationen, ägs av Member.workoutClasses
    @ManyToMany(mappedBy = "workoutClasses")
    private Set<Member> members = new HashSet<>();

    protected WorkoutClass() {
        // krävs av JPA
    }

    public WorkoutClass(String name, DayOfWeek weekday, LocalTime startTime, int maxSpots) {
        this.name = name;
        this.weekday = weekday;
        this.startTime = startTime;
        this.maxSpots = maxSpots;
    }

    public Integer getId() { return id; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public DayOfWeek getWeekday() { return weekday; }
    public void setWeekday(DayOfWeek weekday) { this.weekday = weekday; }
    public LocalTime getStartTime() { return startTime; }
    public void setStartTime(LocalTime startTime) { this.startTime = startTime; }
    public int getMaxSpots() { return maxSpots; }
    public void setMaxSpots(int maxSpots) { this.maxSpots = maxSpots; }
    public Instructor getInstructor() { return instructor; }
    public void setInstructor(Instructor instructor) { this.instructor = instructor; }
    public Set<Member> getMembers() { return members; }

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
        WorkoutClass that = (WorkoutClass) o;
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
        // Instruktörens namn hämtas med JOIN FETCH i repositoryt, så det går att läsa här
        return "WorkoutClass{id=" + id + ", name='" + name + "', weekday=" + weekday
                + ", startTime=" + startTime + ", maxSpots=" + maxSpots
                + ", instructor='" + (instructor != null ? instructor.getName() : "-") + "'}";
    }
}
