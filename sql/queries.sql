USE gymdb;

-- 1. Pass en viss veckodag (måndag), sorterade på starttid
SELECT id, name, weekday, start_time, max_spots
FROM workout_class
WHERE weekday = 'MONDAY'
ORDER BY start_time;

-- 2. Pass med instruktörens namn (JOIN)
SELECT wc.name AS pass, wc.weekday, wc.start_time, i.name AS instruktor
FROM workout_class wc
JOIN instructor i ON i.id = wc.instructor_id
ORDER BY wc.id;

-- 3. Antal pass per instruktör (GROUP BY)
SELECT i.name AS instruktor, COUNT(wc.id) AS antal_pass
FROM instructor i
LEFT JOIN workout_class wc ON wc.instructor_id = i.id
GROUP BY i.id, i.name
ORDER BY antal_pass DESC, i.name;

-- 4. Instruktörer utan pass (LEFT JOIN)
SELECT i.id, i.name, i.phone
FROM instructor i
LEFT JOIN workout_class wc ON wc.instructor_id = i.id
WHERE wc.id IS NULL;

-- 5. Fördjupning: antal bokningar per pass
SELECT wc.name AS pass, wc.weekday, wc.start_time, wc.max_spots,
       COUNT(b.member_id) AS antal_bokningar
FROM workout_class wc
LEFT JOIN booking b ON b.workout_class_id = wc.id
GROUP BY wc.id, wc.name, wc.weekday, wc.start_time, wc.max_spots
ORDER BY antal_bokningar DESC, wc.name;
