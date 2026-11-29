package com.matchmap.api.account;

import static org.assertj.core.api.Assertions.assertThat;

import com.matchmap.api.TestcontainersConfiguration;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;

@Import(TestcontainersConfiguration.class)
@SpringBootTest
class UserStatusIT {

  @Autowired JdbcTemplate jdbcTemplate;

  @Autowired UserAccountRepository accounts;

  @Test
  void existingAccountReadsStatusActive() {
    var id = UUID.randomUUID();
    jdbcTemplate.update(
        "INSERT INTO user_account (id, email, username, created_at, first_visit, subscription,"
            + " role) VALUES (?, ?, ?, now(), true, 'FREE', 'USER')",
        id,
        "status-" + id + "@example.com",
        "s" + id.toString().replace("-", "").substring(0, 20));

    assertThat(accounts.findById(id).orElseThrow().getStatus()).isEqualTo(UserStatus.ACTIVE);
  }
}
