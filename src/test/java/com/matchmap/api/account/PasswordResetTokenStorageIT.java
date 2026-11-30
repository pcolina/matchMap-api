package com.matchmap.api.account;

import static org.assertj.core.api.Assertions.assertThat;

import com.matchmap.api.TestcontainersConfiguration;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;

@Import(TestcontainersConfiguration.class)
@SpringBootTest
class PasswordResetTokenStorageIT {

  @Autowired JdbcTemplate jdbcTemplate;

  @Test
  void tableStoresOnlyTheHashOfTheToken() {
    var columns =
        jdbcTemplate.queryForList(
            "SELECT column_name FROM information_schema.columns"
                + " WHERE table_name = 'password_reset_token'",
            String.class);

    assertThat(columns)
        .contains("token_hash", "account_id", "created_at", "expires_at", "used_at")
        .doesNotContain("token");
  }
}
