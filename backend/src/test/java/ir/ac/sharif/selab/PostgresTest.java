package ir.ac.sharif.selab;

import ir.ac.sharif.selab.domain.AppUser;
import ir.ac.sharif.selab.domain.Role;
import ir.ac.sharif.selab.repository.AppUserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;

import static org.assertj.core.api.Assertions.assertThat;

@EnabledIfEnvironmentVariable(named = "IT_URL", matches = "jdbc:postgresql:.*")
@SpringBootTest(properties = {"spring.datasource.url=${IT_URL}",
        "spring.datasource.username=${POSTGRES_USER}", "spring.datasource.password=${POSTGRES_PASSWORD}"})
class PostgresTest {
    @Autowired AppUserRepository users;
    @Autowired JdbcTemplate jdbc;

    @Test
    void roundTrip() {
        assertThat(jdbc.queryForObject("select version()", String.class)).startsWith("PostgreSQL");
        AppUser row = users.saveAndFlush(new AppUser("دانشجوی تست", Role.STUDENT));
        try {
            assertThat(jdbc.queryForObject("select full_name from app_users where id = ?",
                    String.class, row.getId())).isEqualTo("دانشجوی تست");
        } finally {
            users.deleteById(row.getId());
        }
    }
}
