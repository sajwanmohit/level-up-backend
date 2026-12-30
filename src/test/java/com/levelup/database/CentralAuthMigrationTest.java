package com.levelup.database;

import static org.junit.jupiter.api.Assertions.*;

import java.util.UUID;
import org.flywaydb.core.Flyway;
import org.h2.jdbcx.JdbcDataSource;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;

class CentralAuthMigrationTest {
    @Test
    void addsOptionalUniqueCentralMappingWithoutChangingLocalIdsOrRelationships() {
        JdbcDataSource dataSource = new JdbcDataSource();
        dataSource.setURL("jdbc:h2:mem:central-migration;MODE=PostgreSQL;DB_CLOSE_DELAY=-1");
        dataSource.setUser("sa");
        JdbcTemplate jdbc = new JdbcTemplate(dataSource);
        jdbc.execute("CREATE TABLE app_user (id UUID PRIMARY KEY, name VARCHAR(120) NOT NULL, "
                + "email VARCHAR(254) NOT NULL, password_hash VARCHAR(100))");
        jdbc.execute("CREATE TABLE workout (id UUID PRIMARY KEY, user_id UUID NOT NULL "
                + "REFERENCES app_user(id))");
        jdbc.execute("CREATE TABLE exercise_session (id UUID PRIMARY KEY, workout_id UUID NOT NULL "
                + "REFERENCES workout(id))");
        UUID localId = UUID.fromString("995bd21b-5df4-4091-b0bf-d0bc52bc8dcb");
        UUID secondLocalId = UUID.fromString("f5d640af-240c-4f36-a860-ad267834f947");
        UUID workoutId = UUID.fromString("6e7ef9d5-7a74-40df-9e6b-e80b1a065fa5");
        UUID sessionId = UUID.fromString("d0d0fc30-b241-4687-81da-609555461e82");
        jdbc.update("INSERT INTO app_user VALUES (?, 'Existing', 'existing@example.test', 'legacy-hash')", localId);
        jdbc.update("INSERT INTO app_user VALUES (?, 'Unmapped', 'unmapped@example.test', NULL)", secondLocalId);
        jdbc.update("INSERT INTO workout VALUES (?, ?)", workoutId, localId);
        jdbc.update("INSERT INTO exercise_session VALUES (?, ?)", sessionId, workoutId);

        Flyway.configure().dataSource(dataSource)
                .locations("classpath:db/migration")
                .baselineOnMigrate(true).baselineVersion("8")
                .load().migrate();

        assertEquals(localId, jdbc.queryForObject(
                "SELECT id FROM app_user WHERE email='existing@example.test'", UUID.class));
        assertEquals(workoutId, jdbc.queryForObject("SELECT id FROM workout", UUID.class));
        assertEquals(localId, jdbc.queryForObject(
                "SELECT user_id FROM workout WHERE id=?", UUID.class, workoutId));
        assertEquals(sessionId, jdbc.queryForObject(
                "SELECT id FROM exercise_session WHERE workout_id=?", UUID.class, workoutId));
        assertNull(jdbc.queryForObject(
                "SELECT central_subject FROM app_user WHERE id=?", UUID.class, localId));
        assertTrue(jdbc.queryForObject(
                "SELECT enabled FROM app_user WHERE id=?", Boolean.class, localId));

        UUID subject = UUID.fromString("f7c68387-c275-4cf7-9767-e547d11132a5");
        jdbc.update("UPDATE app_user SET central_subject=? WHERE id=?", subject, localId);
        assertThrows(DataIntegrityViolationException.class,
                () -> jdbc.update("UPDATE app_user SET central_subject=? WHERE id=?", subject, secondLocalId));
        assertNull(jdbc.queryForObject(
                "SELECT central_subject FROM app_user WHERE id=?", UUID.class, secondLocalId));
        assertEquals(2, jdbc.queryForObject("SELECT COUNT(*) FROM app_user", Integer.class));
    }
}
