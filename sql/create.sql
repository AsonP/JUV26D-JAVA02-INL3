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
