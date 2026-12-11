# Inlämning 3 – JPA-CRUD (gymdb)

Ett gym har instruktörer och träningspass. En instruktör leder många pass (1:N).
Fördjupningen lägger till medlemmar och bokningar (N:M via kopplingstabellen `booking`).

**Teknik:** Java 27, Maven, Jakarta Persistence 3.2 (`jakarta.persistence`) med Hibernate 7.4 som implementation,
MySQL i Docker (`mysql:latest`, version 26.10 vid testkörningen).
Konfigurationen görs i Java-kod med `PersistenceConfiguration`, utan `persistence.xml`, på samma sätt som i lärarens `JPAMain`.

## Innehåll

- [Uppfyllda krav](#uppfyllda-krav)
- [Projektstruktur](#projektstruktur)
- [Så kör du projektet](#så-kör-du-projektet)
- [Designval](#designval)
- [Avvikelser från lärarens exempelkod](#avvikelser-från-lärarens-exempelkod)
- [SQL – `sql/create.sql`](#sql--sqlcreatesql)
- [SQL-frågor och svar](#sql-frågor-och-svar)
- [Körresultat från `Main`](#körresultat-från-main)
- [Java-kod](#java-kod)
- [Övriga filer](#övriga-filer)

## Uppfyllda krav

| Krav i uppgiften | Var det finns |
|---|---|
| 1. Databas `gymdb` med `instructor` och `workout_class`, auto-increment, FK, NOT NULL, CHECK på `max_spots` | `sql/create.sql` |
| 2. Testdata: 3 instruktörer (Sara Holm utan pass) och 5 pass, kan köras flera gånger | `sql/create.sql` (`DROP DATABASE IF EXISTS`) |
| 3. SQL-frågor med svar: veckodag, JOIN, GROUP BY, instruktörer utan pass | [SQL-frågor och svar](#sql-frågor-och-svar), `sql/queries.sql` |
| 4. Entiteter med Hibernate 7 och `jakarta.persistence`: `@OneToMany(mappedBy)` och `@ManyToOne` | `Instructor`, `WorkoutClass` |
| 5. `WorkoutClassRepository` med `create`, `findById`, `findAll`, `update`, `delete`, `findByWeekday` (JPQL med namngiven parameter) | `WorkoutClassRepository` |
| 5. Transaktion med commit och rollback, EntityManager stängs alltid | try/catch med `begin`, `commit` och `rollback` i varje skrivande metod, try-with-resources |
| 6. `Main` visar alla CRUD-operationer | `Main`, [Körresultat](#körresultat-från-main) |
| 7. README.md med SQL och all Java-kod | Den här filen |
| 8. Fördjupning: `member` (unik e-post), `booking` med kompositnyckel, 3 medlemmar, 7 bokningar, SQL för bokningar per pass | `sql/create.sql`, SQL-fråga 5 |
| 9. Fördjupning: `@ManyToMany` med `@JoinTable`, boka medlem, visa en medlems pass, läsning i `Main` | `Member`, `MemberRepository`, `Main` |

| Checklista | Hur |
|---|---|
| `create.sql` kan köras flera gånger utan fel | Tar bort och skapar `gymdb` på nytt |
| Alla metoder med transaktioner, stängd EntityManager och stängd anslutning | try/catch med `commit`/`rollback`, try-with-resources för `EntityManager` och `EntityManagerFactory` |
| Inga lösenord eller hemligheter i repot | Lösenordet ligger i `.env`, som står i `.gitignore` |
| README.md med SQL, frågor och svar och all Java-kod, inklusive fördjupningen | Den här filen |

## Projektstruktur

```
inl3-gymdb/
├── docker-compose.yml            MySQL på port 3309, volym inl3_mysql-data
├── .env.example                  mall för .env (lösenord m.m., .env checkas inte in)
├── pom.xml
├── sql/
│   ├── create.sql                skapar gymdb med tabeller och testdata
│   └── queries.sql               SQL-frågorna nedan
└── src/main/java/se/gym/
    ├── Main.java
    ├── config/DatabaseConfig.java    PersistenceConfiguration + miljövariabler
    ├── entity/                       Instructor, WorkoutClass, Member
    └── repository/                   WorkoutClassRepository, InstructorRepository,
                                      MemberRepository
```

## Så kör du projektet

1. Skapa `.env` från mallen och välj ett lösenord (Windows: `copy .env.example .env`).
   Filen används både av Docker Compose och av körkonfigurationen i IntelliJ.
2. Starta MySQL: `docker compose up -d`
3. Kör `sql/create.sql` i IntelliJ (Database-fönstret, datakälla på port 3309).
   Skriptet tar bort och skapar `gymdb` på nytt, så det går att köra hur många gånger som helst.
4. Koppla `.env` till körkonfigurationen för `Main`: *Run → Edit Configurations → Main →
   Environment variables*, klicka på mappikonen och välj filen `.env`.
5. Kör `Main`. Kör gärna `create.sql` igen före varje körning så att testdatan är som från början.

**Inga lösenord finns i repot.** `docker-compose.yml` hämtar lösenordet med `${MYSQL_PASS}` från `.env`,
och Java läser `MYSQL_URL`, `MYSQL_USER` och `MYSQL_PASS` som miljövariabler. `.env` står i `.gitignore`.

## Designval

- **Ingen `persistence.xml`:** `DatabaseConfig` bygger en `PersistenceConfiguration` med `managedClass(...)`
  och `property(...)`, där adress, användare och lösenord sätts med `PersistenceConfiguration.JDBC_URL` m.fl.
- **Anslutningarna sköts av Hibernate**, inte av en separat HikariCP-pool. Enligt läraren ska man använda
  antingen det ena eller det andra, och se till att anslutningen stängs när programmet är klart.
- **Anslutningen stängs:** `Main` öppnar `EntityManagerFactory` i *try-with-resources*. När den stängs
  stänger Hibernate alla anslutningar till databasen, även om ett fel inträffar.
- **EntityManager stängs alltid:** varje repository-metod öppnar sin `EntityManager` i *try-with-resources*.
- **Transaktioner syns i varje metod:** `create`, `update`, `delete` och `book` har var sitt try-block med
  `tx.begin()` → arbete → `tx.commit()`, och en `catch` som gör `tx.rollback()` om transaktionen är aktiv
  och sedan kastar felet vidare. `Main` visar rollback genom att försöka skapa ett pass med `max_spots = 0`,
  vilket stoppas av CHECK-villkoret.
- **Repositoryn får `EntityManagerFactory` i konstruktorn**, som lärarens `ActorRepository`.
- **JPQL med namngivna parametrar** (`:weekday`, `:id`, `:memberId`), ingen strängsammanfogning.
- **Två sätt att hämta relationer i samma fråga**, båda från föreläsningen:
  - `join fetch` i `WorkoutClassRepository` och `MemberRepository` (pass med instruktör).
  - En namngiven entity graph, `Instructor.withWorkoutClasses`, i `InstructorRepository`
    (instruktör med alla pass, från `@OneToMany`-sidan), som lärarens `Organization.withMembers`.
  Båda undviker `LazyInitializationException` och N+1-frågor.
- **SQL-loggen är påslagen** (`hibernate.show_sql`), så att man ser vilken SQL Hibernate skickar.
- **Hjälpmetoder** (`Instructor.addWorkoutClass`, `Member.book`) uppdaterar båda sidor av relationen.
- **`Set` för N:M och `equals`/`hashCode`** som tar hänsyn till Hibernates proxyobjekt, enligt föreläsningen.
- **`weekday`** lagras som text (`MONDAY` …) med CHECK-villkor och mappas till `java.time.DayOfWeek` med `@Enumerated(STRING)`.
- **`member`** skrivs med backticks eftersom `MEMBER` är ett nyckelord i MySQL sedan version 8.
- **`booking`** har kompositnyckel `(member_id, workout_class_id)` och `ON DELETE CASCADE`,
  så bokningar försvinner när ett pass eller en medlem tas bort.
- **Modern Java:** `void main()` och `IO.println` (Java 25+), textblock för JPQL, `record`,
  mönstermatchning med `instanceof`, `Optional` och `java.time`.

## Avvikelser från lärarens exempelkod

- **Rollback-villkoret är rättat.** I lärarens `ActorRepository` står `if (!tx.isActive()) tx.rollback();`.
  Utropstecknet gör att rollback bara anropas när transaktionen *inte* är aktiv, alltså aldrig när den
  behövs. Här står `if (tx.isActive()) tx.rollback();`.
- **Hibernate skapar inga tabeller.** Lärarens exempel använder `hibernate.hbm2ddl.auto = update`.
  Uppgiften kräver att databasen skapas av `sql/create.sql`, så här är
  `jakarta.persistence.schema-generation.database.action = none`.

## SQL – `sql/create.sql`

```sql
-- =====================================================================
-- Inlämning 3: JPA-CRUD – gymdb
-- Kan köras flera gånger: databasen tas bort och skapas på nytt varje gång.
-- =====================================================================

SET NAMES utf8mb4;   -- så att å, ä, ö läses in rätt oavsett klientens inställning

DROP DATABASE IF EXISTS gymdb;
CREATE DATABASE gymdb CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE gymdb;

-- ---------------------------------------------------------------------
-- Grundkrav: instructor och workout_class
-- ---------------------------------------------------------------------
CREATE TABLE instructor (
    id    INT          NOT NULL AUTO_INCREMENT,
    name  VARCHAR(100) NOT NULL,
    phone VARCHAR(20)  NOT NULL,
    PRIMARY KEY (id)
);

CREATE TABLE workout_class (
    id            INT          NOT NULL AUTO_INCREMENT,
    name          VARCHAR(100) NOT NULL,
    weekday       VARCHAR(9)   NOT NULL,   -- MONDAY ... SUNDAY (matchar java.time.DayOfWeek)
    start_time    TIME         NOT NULL,
    max_spots     INT          NOT NULL,
    instructor_id INT          NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT chk_workout_class_max_spots CHECK (max_spots > 0),
    CONSTRAINT chk_workout_class_weekday CHECK (weekday IN
        ('MONDAY', 'TUESDAY', 'WEDNESDAY', 'THURSDAY', 'FRIDAY', 'SATURDAY', 'SUNDAY')),
    CONSTRAINT fk_workout_class_instructor
        FOREIGN KEY (instructor_id) REFERENCES instructor (id)
);

-- ---------------------------------------------------------------------
-- Fördjupning: member och kopplingstabellen booking
-- ---------------------------------------------------------------------
CREATE TABLE `member` (  -- backticks: MEMBER är ett nyckelord i MySQL sedan version 8
    id    INT          NOT NULL AUTO_INCREMENT,
    name  VARCHAR(100) NOT NULL,
    email VARCHAR(150) NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uq_member_email UNIQUE (email)
);

CREATE TABLE booking (
    member_id        INT NOT NULL,
    workout_class_id INT NOT NULL,
    PRIMARY KEY (member_id, workout_class_id),   -- kompositnyckel av de två främmande nycklarna
    CONSTRAINT fk_booking_member
        FOREIGN KEY (member_id) REFERENCES `member` (id) ON DELETE CASCADE,
    CONSTRAINT fk_booking_workout_class
        FOREIGN KEY (workout_class_id) REFERENCES workout_class (id) ON DELETE CASCADE
);

-- ---------------------------------------------------------------------
-- Testdata
-- ---------------------------------------------------------------------
INSERT INTO instructor (name, phone) VALUES
    ('Anna Lind',     '070-111 22 33'),   -- id 1
    ('Erik Berg',     '070-444 55 66'),   -- id 2
    ('Sara Holm',     '070-777 88 99');   -- id 3, leder inga pass

INSERT INTO workout_class (name, weekday, start_time, max_spots, instructor_id) VALUES
    ('Spinning',      'MONDAY',    '18:00:00', 20, 1),   -- id 1
    ('Yoga',          'MONDAY',    '07:00:00', 15, 2),   -- id 2
    ('Cirkelträning', 'WEDNESDAY', '17:30:00', 12, 1),   -- id 3
    ('Pilates',       'FRIDAY',    '12:00:00', 10, 2),   -- id 4
    ('Box',           'MONDAY',    '19:30:00',  8, 1);   -- id 5

INSERT INTO `member` (name, email) VALUES
    ('Lisa Ek',       'lisa.ek@example.com'),        -- id 1
    ('Johan Strand',  'johan.strand@example.com'),   -- id 2
    ('Maria Nilsson', 'maria.nilsson@example.com');  -- id 3

INSERT INTO booking (member_id, workout_class_id) VALUES
    (1, 1),
    (1, 2),
    (2, 1),
    (2, 3),
    (3, 1),
    (3, 4),
    (3, 2);
```

## SQL-frågor och svar

Svaren är körda direkt efter `create.sql`.


### 1. Pass en viss veckodag (måndag), sorterade på starttid

```sql
SELECT id, name, weekday, start_time, max_spots
FROM workout_class
WHERE weekday = 'MONDAY'
ORDER BY start_time;
```

Svar:

```
+----+----------+---------+------------+-----------+
| id | name     | weekday | start_time | max_spots |
+----+----------+---------+------------+-----------+
|  2 | Yoga     | MONDAY  | 07:00:00   |        15 |
|  1 | Spinning | MONDAY  | 18:00:00   |        20 |
|  5 | Box      | MONDAY  | 19:30:00   |         8 |
+----+----------+---------+------------+-----------+
```

### 2. Pass med instruktörens namn (JOIN)

```sql
SELECT wc.name AS pass, wc.weekday, wc.start_time, i.name AS instruktor
FROM workout_class wc
JOIN instructor i ON i.id = wc.instructor_id
ORDER BY wc.id;
```

Svar:

```
+----------------+-----------+------------+------------+
| pass           | weekday   | start_time | instruktor |
+----------------+-----------+------------+------------+
| Spinning       | MONDAY    | 18:00:00   | Anna Lind  |
| Yoga           | MONDAY    | 07:00:00   | Erik Berg  |
| Cirkelträning  | WEDNESDAY | 17:30:00   | Anna Lind  |
| Pilates        | FRIDAY    | 12:00:00   | Erik Berg  |
| Box            | MONDAY    | 19:30:00   | Anna Lind  |
+----------------+-----------+------------+------------+
```

### 3. Antal pass per instruktör (GROUP BY)

```sql
SELECT i.name AS instruktor, COUNT(wc.id) AS antal_pass
FROM instructor i
LEFT JOIN workout_class wc ON wc.instructor_id = i.id
GROUP BY i.id, i.name
ORDER BY antal_pass DESC, i.name;
```

Svar:

```
+------------+------------+
| instruktor | antal_pass |
+------------+------------+
| Anna Lind  |          3 |
| Erik Berg  |          2 |
| Sara Holm  |          0 |
+------------+------------+
```

### 4. Instruktörer utan pass (LEFT JOIN)

```sql
SELECT i.id, i.name, i.phone
FROM instructor i
LEFT JOIN workout_class wc ON wc.instructor_id = i.id
WHERE wc.id IS NULL;
```

Svar:

```
+----+-----------+---------------+
| id | name      | phone         |
+----+-----------+---------------+
|  3 | Sara Holm | 070-777 88 99 |
+----+-----------+---------------+
```

### 5. Fördjupning: antal bokningar per pass

```sql
SELECT wc.name AS pass, wc.weekday, wc.start_time, wc.max_spots,
       COUNT(b.member_id) AS antal_bokningar
FROM workout_class wc
LEFT JOIN booking b ON b.workout_class_id = wc.id
GROUP BY wc.id, wc.name, wc.weekday, wc.start_time, wc.max_spots
ORDER BY antal_bokningar DESC, wc.name;
```

Svar:

```
+----------------+-----------+------------+-----------+-----------------+
| pass           | weekday   | start_time | max_spots | antal_bokningar |
+----------------+-----------+------------+-----------+-----------------+
| Spinning       | MONDAY    | 18:00:00   |        20 |               3 |
| Yoga           | MONDAY    | 07:00:00   |        15 |               2 |
| Cirkelträning  | WEDNESDAY | 17:30:00   |        12 |               1 |
| Pilates        | FRIDAY    | 12:00:00   |        10 |               1 |
| Box            | MONDAY    | 19:30:00   |         8 |               0 |
+----------------+-----------+------------+-----------+-----------------+
```

## Körresultat från `Main`

Körningen gjordes direkt efter `sql/create.sql`, med Java 27 och MySQL 26.10.

### Programmets utskrifter

```
=== findAll – alla pass ===
   WorkoutClass{id=1, name='Spinning', weekday=MONDAY, startTime=18:00, maxSpots=20, instructor='Anna Lind'}
   WorkoutClass{id=2, name='Yoga', weekday=MONDAY, startTime=07:00, maxSpots=15, instructor='Erik Berg'}
   WorkoutClass{id=3, name='Cirkelträning', weekday=WEDNESDAY, startTime=17:30, maxSpots=12, instructor='Anna Lind'}
   WorkoutClass{id=4, name='Pilates', weekday=FRIDAY, startTime=12:00, maxSpots=10, instructor='Erik Berg'}
   WorkoutClass{id=5, name='Box', weekday=MONDAY, startTime=19:30, maxSpots=8, instructor='Anna Lind'}

=== create – nytt pass (Zumba, torsdag 18:30, instruktör id 2) ===
Skapat: WorkoutClass{id=6, name='Zumba', weekday=THURSDAY, startTime=18:30, maxSpots=25, instructor='Erik Berg'}

=== findById – hämta det nya passet ===
Hittade: WorkoutClass{id=6, name='Zumba', weekday=THURSDAY, startTime=18:30, maxSpots=25, instructor='Erik Berg'}

=== findByWeekday – pass på måndagar, sorterade på starttid ===
   WorkoutClass{id=2, name='Yoga', weekday=MONDAY, startTime=07:00, maxSpots=15, instructor='Erik Berg'}
   WorkoutClass{id=1, name='Spinning', weekday=MONDAY, startTime=18:00, maxSpots=20, instructor='Anna Lind'}
   WorkoutClass{id=5, name='Box', weekday=MONDAY, startTime=19:30, maxSpots=8, instructor='Anna Lind'}

=== update – flytta Zumba till 19:00 och sätt 30 platser ===
Efter update: WorkoutClass{id=6, name='Zumba', weekday=THURSDAY, startTime=19:00, maxSpots=30, instructor='Erik Berg'}

=== create med fel – max_spots = 0 bryter mot CHECK, transaktionen rullas tillbaka ===
Fel fångat, rollback gjord: ConstraintViolationException
Antal pass efter misslyckad create: 6

=== delete – ta bort Zumba ===
Borttaget: true
findById efter delete: finns inte längre

=== Entity graph – instruktör (id 1) med alla pass, från @OneToMany-sidan ===
Anna Lind leder:
   MONDAY 18:00  Spinning
   WEDNESDAY 17:30  Cirkelträning
   MONDAY 19:30  Box

=== Fördjupning – alla medlemmar ===
   Member{id=1, name='Lisa Ek', email='lisa.ek@example.com'}
   Member{id=2, name='Johan Strand', email='johan.strand@example.com'}
   Member{id=3, name='Maria Nilsson', email='maria.nilsson@example.com'}

=== Fördjupning – bokningar per medlem ===
Lisa Ek:
   MONDAY 07:00  Yoga (Erik Berg)
   MONDAY 18:00  Spinning (Anna Lind)
Johan Strand:
   MONDAY 18:00  Spinning (Anna Lind)
   WEDNESDAY 17:30  Cirkelträning (Anna Lind)
Maria Nilsson:
   MONDAY 07:00  Yoga (Erik Berg)
   MONDAY 18:00  Spinning (Anna Lind)
   FRIDAY 12:00  Pilates (Erik Berg)

=== Fördjupning – boka Lisa Ek (id 1) på Box (id 5) ===
Bokning klar.
   MONDAY 07:00  Yoga
   MONDAY 18:00  Spinning
   MONDAY 19:30  Box

=== Fördjupning – försök boka samma pass igen ===
Bokningen gick inte: Lisa Ek är redan bokad på Box

=== Fördjupning – antal bokningar per pass ===
   Spinning        3 av 20 platser
   Yoga            2 av 15 platser
   Box             1 av 8 platser
   Cirkelträning   1 av 12 platser
   Pilates         1 av 10 platser

Process finished with exit code 0
```

Det här visar körningen:

- **CRUD:** `findAll`, `create` (Zumba får id 6), `findById`, `findByWeekday` (måndagar sorterade på starttid),
  `update` (ny tid och nytt antal platser) och `delete`.
- **Rollback:** ett pass med `max_spots = 0` stoppas av CHECK-villkoret i databasen. Transaktionen rullas
  tillbaka, så antalet pass är fortfarande 6 (5 från testdatan + Zumba) innan Zumba tas bort.
- **Entity graph:** Anna Lind läses med alla sina pass i en enda fråga.
- **Fördjupning:** medlemmar och deras bokningar läses, Lisa Ek bokas på Box, och en dubbelbokning stoppas.
- **Antal bokningar per pass** stämmer med SQL-fråga 5 ovan, plus Lisas nya bokning på Box.
- **`exit code 0`:** programmet avslutades normalt och `EntityManagerFactory` stängdes, och därmed alla
  anslutningar till databasen.

### Hela loggen med SQL från Hibernate

Med `hibernate.show_sql` syns exakt vilken SQL Hibernate skickar. Några saker att lägga märke till:

- `join fetch` blir en `select ... join instructor`, så pass och instruktör hämtas i **en** fråga.
- Entity graphen blir en `select ... left join workout_class`. `left join` gör att även en instruktör
  utan pass skulle komma med.
- `WARN: HHH10001002: Using built-in connection pool` är väntad: anslutningarna sköts av Hibernates
  inbyggda pool i stället för HikariCP.
- `WARN ... ErrorCode: 3819 ... chk_workout_class_max_spots` är databasens felmeddelande i rollback-testet.
- `book` läser båda sidor av N:M-relationen (för kontroll av dubbelbokning och fullbokat pass) innan
  `insert into booking`. Vid dubbelbokningen kommer ingen `insert` alls.

<details>
<summary>Visa hela loggen</summary>

```
Dec 11, 2026 7:42:59 PM org.hibernate.jpa.internal.util.LogHelper logPersistenceUnitInformation
INFO: HHH008540: Processing PersistenceUnitInfo [name: gymdb]
Dec 11, 2026 7:42:59 PM org.hibernate.Version logVersion
INFO: HHH000001: Hibernate ORM core version 7.4.17.Final
Dec 11, 2026 7:43:00 PM org.hibernate.engine.jdbc.connections.internal.DriverManagerConnectionProvider configure
WARN: HHH10001002: Using built-in connection pool (not intended for production use)
Dec 11, 2026 7:43:00 PM org.hibernate.engine.jdbc.env.internal.JdbcEnvironmentInitiator logConnectionInfo
INFO: HHH10001005: Database info:
	Database JDBC URL [jdbc:mysql://localhost:3309/gymdb]
	Database driver: MySQL Connector/J
	Database dialect: MySQLDialect
	Database version: 26.10
	Default catalog/schema: gymdb/undefined
	Autocommit mode: false
	Isolation level: REPEATABLE_READ
	JDBC fetch size: none
	Pool: DriverManagerConnectionProvider
	Minimum pool size: 1
	Maximum pool size: 20
Dec 11, 2026 7:43:01 PM org.hibernate.engine.transaction.jta.platform.internal.JtaPlatformInitiator initiateService
INFO: HHH000489: No JTA platform available (set 'hibernate.transaction.jta.platform' to enable JTA platform integration)

=== findAll – alla pass ===
[Hibernate]
    select
        wc1_0.id,
        wc1_0.instructor_id,
        i1_0.id,
        i1_0.name,
        i1_0.phone,
        wc1_0.max_spots,
        wc1_0.name,
        wc1_0.start_time,
        wc1_0.weekday
    from
        workout_class wc1_0
    join
        instructor i1_0
            on i1_0.id=wc1_0.instructor_id
    order by
        wc1_0.id
   WorkoutClass{id=1, name='Spinning', weekday=MONDAY, startTime=18:00, maxSpots=20, instructor='Anna Lind'}
   WorkoutClass{id=2, name='Yoga', weekday=MONDAY, startTime=07:00, maxSpots=15, instructor='Erik Berg'}
   WorkoutClass{id=3, name='Cirkelträning', weekday=WEDNESDAY, startTime=17:30, maxSpots=12, instructor='Anna Lind'}
   WorkoutClass{id=4, name='Pilates', weekday=FRIDAY, startTime=12:00, maxSpots=10, instructor='Erik Berg'}
   WorkoutClass{id=5, name='Box', weekday=MONDAY, startTime=19:30, maxSpots=8, instructor='Anna Lind'}

=== create – nytt pass (Zumba, torsdag 18:30, instruktör id 2) ===
[Hibernate]
    select
        i1_0.id,
        i1_0.name,
        i1_0.phone
    from
        instructor i1_0
    where
        i1_0.id=?
[Hibernate]
    insert
    into
        workout_class
        (instructor_id, max_spots, name, start_time, weekday)
    values
        (?, ?, ?, ?, ?)
Skapat: WorkoutClass{id=6, name='Zumba', weekday=THURSDAY, startTime=18:30, maxSpots=25, instructor='Erik Berg'}

=== findById – hämta det nya passet ===
[Hibernate]
    select
        wc1_0.id,
        wc1_0.instructor_id,
        i1_0.id,
        i1_0.name,
        i1_0.phone,
        wc1_0.max_spots,
        wc1_0.name,
        wc1_0.start_time,
        wc1_0.weekday
    from
        workout_class wc1_0
    join
        instructor i1_0
            on i1_0.id=wc1_0.instructor_id
    where
        wc1_0.id=?
Hittade: WorkoutClass{id=6, name='Zumba', weekday=THURSDAY, startTime=18:30, maxSpots=25, instructor='Erik Berg'}

=== findByWeekday – pass på måndagar, sorterade på starttid ===
[Hibernate]
    select
        wc1_0.id,
        wc1_0.instructor_id,
        i1_0.id,
        i1_0.name,
        i1_0.phone,
        wc1_0.max_spots,
        wc1_0.name,
        wc1_0.start_time,
        wc1_0.weekday
    from
        workout_class wc1_0
    join
        instructor i1_0
            on i1_0.id=wc1_0.instructor_id
    where
        wc1_0.weekday=?
    order by
        wc1_0.start_time
   WorkoutClass{id=2, name='Yoga', weekday=MONDAY, startTime=07:00, maxSpots=15, instructor='Erik Berg'}
   WorkoutClass{id=1, name='Spinning', weekday=MONDAY, startTime=18:00, maxSpots=20, instructor='Anna Lind'}
   WorkoutClass{id=5, name='Box', weekday=MONDAY, startTime=19:30, maxSpots=8, instructor='Anna Lind'}

=== update – flytta Zumba till 19:00 och sätt 30 platser ===
[Hibernate]
    select
        wc1_0.id,
        wc1_0.instructor_id,
        i1_0.id,
        i1_0.name,
        i1_0.phone,
        wc1_0.max_spots,
        wc1_0.name,
        wc1_0.start_time,
        wc1_0.weekday
    from
        workout_class wc1_0
    join
        instructor i1_0
            on i1_0.id=wc1_0.instructor_id
    where
        wc1_0.id=?
[Hibernate]
    select
        wc1_0.id,
        wc1_0.instructor_id,
        wc1_0.max_spots,
        wc1_0.name,
        wc1_0.start_time,
        wc1_0.weekday
    from
        workout_class wc1_0
    where
        wc1_0.id=?
[Hibernate]
    update
        workout_class
    set
        instructor_id=?,
        max_spots=?,
        name=?,
        start_time=?,
        weekday=?
    where
        id=?
[Hibernate]
    select
        wc1_0.id,
        wc1_0.instructor_id,
        i1_0.id,
        i1_0.name,
        i1_0.phone,
        wc1_0.max_spots,
        wc1_0.name,
        wc1_0.start_time,
        wc1_0.weekday
    from
        workout_class wc1_0
    join
        instructor i1_0
            on i1_0.id=wc1_0.instructor_id
    where
        wc1_0.id=?
Efter update: WorkoutClass{id=6, name='Zumba', weekday=THURSDAY, startTime=19:00, maxSpots=30, instructor='Erik Berg'}

=== create med fel – max_spots = 0 bryter mot CHECK, transaktionen rullas tillbaka ===
[Hibernate]
    select
        i1_0.id,
        i1_0.name,
        i1_0.phone
    from
        instructor i1_0
    where
        i1_0.id=?
[Hibernate]
    insert
    into
        workout_class
        (instructor_id, max_spots, name, start_time, weekday)
    values
        (?, ?, ?, ?, ?)
Dec 11, 2026 7:43:02 PM org.hibernate.engine.jdbc.spi.SqlExceptionHelper logExceptions
WARN: HHH000247: ErrorCode: 3819, SQLState: HY000
Dec 11, 2026 7:43:02 PM org.hibernate.engine.jdbc.spi.SqlExceptionHelper logExceptions
WARN: Check constraint 'chk_workout_class_max_spots' is violated.
Fel fångat, rollback gjord: ConstraintViolationException
[Hibernate]
    select
        wc1_0.id,
        wc1_0.instructor_id,
        i1_0.id,
        i1_0.name,
        i1_0.phone,
        wc1_0.max_spots,
        wc1_0.name,
        wc1_0.start_time,
        wc1_0.weekday
    from
        workout_class wc1_0
    join
        instructor i1_0
            on i1_0.id=wc1_0.instructor_id
    order by
        wc1_0.id
Antal pass efter misslyckad create: 6

=== delete – ta bort Zumba ===
[Hibernate]
    select
        wc1_0.id,
        wc1_0.instructor_id,
        wc1_0.max_spots,
        wc1_0.name,
        wc1_0.start_time,
        wc1_0.weekday
    from
        workout_class wc1_0
    where
        wc1_0.id=?
[Hibernate]
    delete
    from
        workout_class
    where
        id=?
Borttaget: true
[Hibernate]
    select
        wc1_0.id,
        wc1_0.instructor_id,
        i1_0.id,
        i1_0.name,
        i1_0.phone,
        wc1_0.max_spots,
        wc1_0.name,
        wc1_0.start_time,
        wc1_0.weekday
    from
        workout_class wc1_0
    join
        instructor i1_0
            on i1_0.id=wc1_0.instructor_id
    where
        wc1_0.id=?
findById efter delete: finns inte längre

=== Entity graph – instruktör (id 1) med alla pass, från @OneToMany-sidan ===
[Hibernate]
    select
        i1_0.id,
        i1_0.name,
        i1_0.phone,
        wc1_0.instructor_id,
        wc1_0.id,
        wc1_0.max_spots,
        wc1_0.name,
        wc1_0.start_time,
        wc1_0.weekday
    from
        instructor i1_0
    left join
        workout_class wc1_0
            on i1_0.id=wc1_0.instructor_id
    where
        i1_0.id=?
Anna Lind leder:
   MONDAY 18:00  Spinning
   WEDNESDAY 17:30  Cirkelträning
   MONDAY 19:30  Box

=== Fördjupning – alla medlemmar ===
[Hibernate]
    select
        m1_0.id,
        m1_0.email,
        m1_0.name
    from
        `member` m1_0
    order by
        m1_0.id
   Member{id=1, name='Lisa Ek', email='lisa.ek@example.com'}
   Member{id=2, name='Johan Strand', email='johan.strand@example.com'}
   Member{id=3, name='Maria Nilsson', email='maria.nilsson@example.com'}

=== Fördjupning – bokningar per medlem ===
Lisa Ek:
[Hibernate]
    select
        wc1_1.id,
        wc1_1.instructor_id,
        i1_0.id,
        i1_0.name,
        i1_0.phone,
        wc1_1.max_spots,
        wc1_1.name,
        wc1_1.start_time,
        wc1_1.weekday
    from
        `member` m1_0
    join
        booking wc1_0
            on m1_0.id=wc1_0.member_id
    join
        workout_class wc1_1
            on wc1_1.id=wc1_0.workout_class_id
    join
        instructor i1_0
            on i1_0.id=wc1_1.instructor_id
    where
        m1_0.id=?
   MONDAY 07:00  Yoga (Erik Berg)
   MONDAY 18:00  Spinning (Anna Lind)
Johan Strand:
[Hibernate]
    select
        wc1_1.id,
        wc1_1.instructor_id,
        i1_0.id,
        i1_0.name,
        i1_0.phone,
        wc1_1.max_spots,
        wc1_1.name,
        wc1_1.start_time,
        wc1_1.weekday
    from
        `member` m1_0
    join
        booking wc1_0
            on m1_0.id=wc1_0.member_id
    join
        workout_class wc1_1
            on wc1_1.id=wc1_0.workout_class_id
    join
        instructor i1_0
            on i1_0.id=wc1_1.instructor_id
    where
        m1_0.id=?
   MONDAY 18:00  Spinning (Anna Lind)
   WEDNESDAY 17:30  Cirkelträning (Anna Lind)
Maria Nilsson:
[Hibernate]
    select
        wc1_1.id,
        wc1_1.instructor_id,
        i1_0.id,
        i1_0.name,
        i1_0.phone,
        wc1_1.max_spots,
        wc1_1.name,
        wc1_1.start_time,
        wc1_1.weekday
    from
        `member` m1_0
    join
        booking wc1_0
            on m1_0.id=wc1_0.member_id
    join
        workout_class wc1_1
            on wc1_1.id=wc1_0.workout_class_id
    join
        instructor i1_0
            on i1_0.id=wc1_1.instructor_id
    where
        m1_0.id=?
   MONDAY 07:00  Yoga (Erik Berg)
   MONDAY 18:00  Spinning (Anna Lind)
   FRIDAY 12:00  Pilates (Erik Berg)

=== Fördjupning – boka Lisa Ek (id 1) på Box (id 5) ===
[Hibernate]
    select
        m1_0.id,
        m1_0.email,
        m1_0.name
    from
        `member` m1_0
    where
        m1_0.id=?
[Hibernate]
    select
        wc1_0.id,
        wc1_0.instructor_id,
        wc1_0.max_spots,
        wc1_0.name,
        wc1_0.start_time,
        wc1_0.weekday
    from
        workout_class wc1_0
    where
        wc1_0.id=?
[Hibernate]
    select
        wc1_0.member_id,
        wc1_1.id,
        wc1_1.instructor_id,
        wc1_1.max_spots,
        wc1_1.name,
        wc1_1.start_time,
        wc1_1.weekday
    from
        booking wc1_0
    join
        workout_class wc1_1
            on wc1_1.id=wc1_0.workout_class_id
    where
        wc1_0.member_id=?
[Hibernate]
    select
        m1_0.workout_class_id,
        m1_1.id,
        m1_1.email,
        m1_1.name
    from
        booking m1_0
    join
        `member` m1_1
            on m1_1.id=m1_0.member_id
    where
        m1_0.workout_class_id=?
[Hibernate]
    insert
    into
        booking
        (member_id, workout_class_id)
    values
        (?, ?)
Bokning klar.
[Hibernate]
    select
        wc1_1.id,
        wc1_1.instructor_id,
        i1_0.id,
        i1_0.name,
        i1_0.phone,
        wc1_1.max_spots,
        wc1_1.name,
        wc1_1.start_time,
        wc1_1.weekday
    from
        `member` m1_0
    join
        booking wc1_0
            on m1_0.id=wc1_0.member_id
    join
        workout_class wc1_1
            on wc1_1.id=wc1_0.workout_class_id
    join
        instructor i1_0
            on i1_0.id=wc1_1.instructor_id
    where
        m1_0.id=?
   MONDAY 07:00  Yoga
   MONDAY 18:00  Spinning
   MONDAY 19:30  Box

=== Fördjupning – försök boka samma pass igen ===
[Hibernate]
    select
        m1_0.id,
        m1_0.email,
        m1_0.name
    from
        `member` m1_0
    where
        m1_0.id=?
[Hibernate]
    select
        wc1_0.id,
        wc1_0.instructor_id,
        wc1_0.max_spots,
        wc1_0.name,
        wc1_0.start_time,
        wc1_0.weekday
    from
        workout_class wc1_0
    where
        wc1_0.id=?
[Hibernate]
    select
        wc1_0.member_id,
        wc1_1.id,
        wc1_1.instructor_id,
        wc1_1.max_spots,
        wc1_1.name,
        wc1_1.start_time,
        wc1_1.weekday
    from
        booking wc1_0
    join
        workout_class wc1_1
            on wc1_1.id=wc1_0.workout_class_id
    where
        wc1_0.member_id=?
Bokningen gick inte: Lisa Ek är redan bokad på Box

=== Fördjupning – antal bokningar per pass ===
[Hibernate]
    select
        wc1_0.name,
        wc1_0.max_spots,
        count(m1_0.member_id)
    from
        workout_class wc1_0
    left join
        booking m1_0
            on wc1_0.id=m1_0.workout_class_id
    group by
        wc1_0.id,
        wc1_0.name,
        wc1_0.max_spots
    order by
        count(m1_0.member_id) desc,
        wc1_0.name
   Spinning        3 av 20 platser
   Yoga            2 av 15 platser
   Box             1 av 8 platser
   Cirkelträning   1 av 12 platser
   Pilates         1 av 10 platser

Process finished with exit code 0
```

</details>

## Java-kod


### `pom.xml`

```xml
<?xml version="1.0" encoding="UTF-8"?>
<project xmlns="http://maven.apache.org/POM/4.0.0"
         xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance"
         xsi:schemaLocation="http://maven.apache.org/POM/4.0.0 https://maven.apache.org/xsd/maven-4.0.0.xsd">
    <modelVersion>4.0.0</modelVersion>

    <groupId>se.gym</groupId>
    <artifactId>inl3-gymdb</artifactId>
    <version>1.0-SNAPSHOT</version>
    <name>Inlämning 3 – JPA-CRUD gymdb</name>

    <properties>
        <maven.compiler.release>27</maven.compiler.release>
        <project.build.sourceEncoding>UTF-8</project.build.sourceEncoding>
        <hibernate.version>7.4.17.Final</hibernate.version>
    </properties>

    <dependencies>
        <!-- Hibernate 7 (drar med sig jakarta.persistence-api 3.2 med PersistenceConfiguration) -->
        <dependency>
            <groupId>org.hibernate.orm</groupId>
            <artifactId>hibernate-core</artifactId>
            <version>${hibernate.version}</version>
        </dependency>

        <!-- JDBC-drivrutin för MySQL -->
        <dependency>
            <groupId>com.mysql</groupId>
            <artifactId>mysql-connector-j</artifactId>
            <version>26.10.0</version>
            <scope>runtime</scope>
        </dependency>
    </dependencies>

    <build>
        <plugins>
            <!-- Gör det möjligt att köra: mvn compile exec:java -->
            <plugin>
                <groupId>org.codehaus.mojo</groupId>
                <artifactId>exec-maven-plugin</artifactId>
                <version>3.5.0</version>
                <configuration>
                    <mainClass>se.gym.Main</mainClass>
                </configuration>
            </plugin>
        </plugins>
    </build>
</project>
```

### `src/main/java/se/gym/config/DatabaseConfig.java`

```java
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
```

### `src/main/java/se/gym/entity/Instructor.java`

```java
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
```

### `src/main/java/se/gym/entity/WorkoutClass.java`

```java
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
```

### `src/main/java/se/gym/entity/Member.java`

```java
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
```

### `src/main/java/se/gym/repository/WorkoutClassRepository.java`

```java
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
```

### `src/main/java/se/gym/repository/InstructorRepository.java`

```java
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
```

### `src/main/java/se/gym/repository/MemberRepository.java`

```java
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
```

### `src/main/java/se/gym/Main.java`

```java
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
```

## Övriga filer


### `docker-compose.yml`

```yaml
# MySQL för inlämning 3, separat från andra inlämningar (eget projektnamn, egen port och egen volym).
# Lösenordet läses från filen .env, som inte checkas in i repot (se .env.example).
name: inl3
services:
  db:
    image: mysql:latest
    container_name: inl3-mysql
    environment:
      MYSQL_ROOT_PASSWORD: ${MYSQL_PASS}
    ports:
      - "3309:3306"
    volumes:
      - mysql-data:/var/lib/mysql

volumes:
  mysql-data:
    name: inl3_mysql-data
```

### `.env` – miljövariabler (checkas inte in)

Docker Compose och körkonfigurationen för `Main` i IntelliJ läser lösenord och anslutningsuppgifter från
filen `.env` i projektmappen. Den står i `.gitignore` och finns därför **inte** i repot, så att inget riktigt
lösenord blir synligt. I repot finns i stället mallen `.env.example` med samma variabler:

```properties
# Mall för .env. Kopiera till .env och välj ett eget lösenord.
# .env checkas INTE in i repot (står i .gitignore).
# Samma fil används av Docker Compose och av körkonfigurationen för Main i IntelliJ.
MYSQL_URL=jdbc:mysql://localhost:3309/gymdb
MYSQL_USER=root
MYSQL_PASS=byt-mig
```

Skapa din egen `.env` från mallen (Windows: `copy .env.example .env`) och byt `byt-mig` mot ett eget lösenord.

### `.gitignore`

```gitignore
# Byggfiler
target/

# IntelliJ
.idea/
*.iml

# Hemligheter
.env
```
