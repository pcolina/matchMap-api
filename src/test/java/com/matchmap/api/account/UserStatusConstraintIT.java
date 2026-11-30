package com.matchmap.api.account;

import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.matchmap.api.TestcontainersConfiguration;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;

@Import(TestcontainersConfiguration.class)
@SpringBootTest
class UserStatusConstraintIT {

  @Autowired JdbcTemplate jdbcTemplate;

  @Test
  void databaseRejectsStatusNew() {
    var id = UUID.randomUUID();
    jdbcTemplate.update(
        "INSERT INTO user_account (id, email, username, created_at, first_visit, subscription,"
            + " role) VALUES (?, ?, ?, now(), true, 'FREE', 'USER')",
        id,
        "constraint-" + id + "@example.com",
        "c" + id.toString().replace("-", "").substring(0, 20));

    assertThatThrownBy(
            () ->
                jdbcTemplate.update(
                    "UPDATE user_account SET status = 'NEW' WHERE id = ?", id))
        .isInstanceOf(DataAccessException.class);
  }
}
