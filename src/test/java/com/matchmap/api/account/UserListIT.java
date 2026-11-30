package com.matchmap.api.account;

import static com.matchmap.api.support.GraphqlRequests.uniqueSuffix;
import static org.assertj.core.api.Assertions.assertThat;

import com.matchmap.api.TestcontainersConfiguration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.test.web.servlet.assertj.MvcTestResult;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

@Import(TestcontainersConfiguration.class)
@SpringBootTest
@AutoConfigureMockMvc
class UserListIT {

  private static final String PASSWORD = "Correcthorse1!";
  private static final JsonMapper JSON = JsonMapper.builder().build();
  private static final String USERS =
      "query($page: Int, $pageSize: Int) { users(page: $page, pageSize: $pageSize)"
          + " { items { id email username role createdAt } page pageSize totalItems totalPages } }";

  @Autowired MockMvcTester mockMvc;

  @Autowired JdbcTemplate jdbcTemplate;

  private String admin;

  @BeforeEach
  void emptyAccountsAndSignInAdministrator() throws Exception {
    jdbcTemplate.update("DELETE FROM user_city_pin");
    jdbcTemplate.update("DELETE FROM refresh_token");
    jdbcTemplate.update("DELETE FROM password_reset_token");
    jdbcTemplate.update("DELETE FROM user_account");
    admin = signedInAccount(true);
    jdbcTemplate.update(
        "UPDATE user_account SET created_at = '2020-01-01T00:00:00Z' WHERE role = 'ADMIN'");
  }

  @Test
  @DisplayName("Administrator lists the first page with the defaults")
  void administratorListsTheFirstPageWithTheDefaults() throws Exception {
    insertAccounts(25);

    JsonNode response = call(USERS, Map.of(), admin);

    assertThat(response.at("/errors").isMissingNode()).isTrue();
    assertThat(response.at("/data/users/items").size()).isEqualTo(20);
    assertThat(response.at("/data/users/page").asInt()).isEqualTo(1);
    assertThat(response.at("/data/users/pageSize").asInt()).isEqualTo(20);
    assertThat(response.at("/data/users/totalItems").asInt()).isEqualTo(26);
    assertThat(response.at("/data/users/totalPages").asInt()).isEqualTo(2);
  }

  @Test
  @DisplayName("Administrator requests a page of a given size")
  void administratorRequestsAPageOfAGivenSize() throws Exception {
    List<String> emails = insertAccounts(5);

    JsonNode response = call(USERS, Map.of("page", 2, "pageSize", 2), admin);

    assertThat(response.at("/errors").isMissingNode()).isTrue();
    assertThat(response.at("/data/users/items/0/email").asString()).isEqualTo(emails.get(1));
    assertThat(response.at("/data/users/items/1/email").asString()).isEqualTo(emails.get(2));
    assertThat(response.at("/data/users/totalPages").asInt()).isEqualTo(3);
  }

  @Test
  @DisplayName("Page past the last one is empty")
  void pagePastTheLastOneIsEmpty() throws Exception {
    insertAccounts(5);

    JsonNode response = call(USERS, Map.of("page", 9, "pageSize", 20), admin);

    assertThat(response.at("/errors").isMissingNode()).isTrue();
    assertThat(response.at("/data/users/items").size()).isZero();
    assertThat(response.at("/data/users/totalItems").asInt()).isEqualTo(6);
  }

  @Test
  @DisplayName("Pages do not repeat or skip accounts")
  void pagesDoNotRepeatOrSkipAccounts() throws Exception {
    insertAccounts(5);
    List<String> seen = new ArrayList<>();

    for (int page = 1; page <= 2; page++) {
      JsonNode response = call(USERS, Map.of("page", page, "pageSize", 3), admin);
      for (JsonNode item : response.at("/data/users/items")) {
        seen.add(item.at("/id").asString());
      }
    }

    assertThat(seen).hasSize(6).doesNotHaveDuplicates();
  }

  @Test
  @DisplayName("Listed account has no secret or profile fields")
  void listedAccountHasNoSecretOrProfileFields() throws Exception {
    insertAccounts(1);

    JsonNode response =
        call("{ users { items { id passwordHash firstName googleSubject } } }", Map.of(), admin);

    assertThat(response.at("/errors/0/extensions/classification").asString())
        .isEqualTo("ValidationError");
  }

  @Test
  @DisplayName("Anonymous client lists the accounts")
  void anonymousClientListsTheAccounts() throws Exception {
    JsonNode response = call(USERS, Map.of(), null);

    assertThat(response.at("/errors/0/extensions/classification").asString())
        .isEqualTo("UNAUTHORIZED");
    assertThat(response.at("/data/users").isMissingNode() || response.at("/data/users").isNull())
        .isTrue();
  }

  @Test
  @DisplayName("Signed-in non-administrator lists the accounts")
  void signedInNonAdministratorListsTheAccounts() throws Exception {
    String user = signedInAccount(false);

    JsonNode response = call(USERS, Map.of(), user);

    assertThat(response.at("/errors/0/extensions/classification").asString())
        .isEqualTo("FORBIDDEN");
    assertThat(response.at("/data/users").isMissingNode() || response.at("/data/users").isNull())
        .isTrue();
  }

  private List<String> insertAccounts(int count) {
    List<String> emails = new ArrayList<>();
    for (int i = 1; i <= count; i++) {
      String email = "u" + i + "-" + uniqueSuffix() + "@example.com";
      emails.add(email);
      jdbcTemplate.update(
          "INSERT INTO user_account (id, email, username, created_at) VALUES (?, ?, ?,"
              + " TIMESTAMPTZ '2026-01-01T00:00:00Z' + make_interval(mins => ?))",
          UUID.randomUUID(),
          email,
          "user" + i + uniqueSuffix().substring(0, 6),
          i);
    }
    return emails;
  }

  private String signedInAccount(boolean admin) throws Exception {
    String email = (admin ? "listadmin" : "listuser") + uniqueSuffix() + "@example.com";
    call(
        "mutation { register(input: { email: \""
            + email
            + "\", password: \""
            + PASSWORD
            + "\" }) { id } }",
        Map.of(),
        null);
    if (admin) {
      jdbcTemplate.update("UPDATE user_account SET role = 'ADMIN' WHERE email = ?", email);
    }
    var login =
        mockMvc
            .post()
            .uri("/api/auth/login")
            .header("X-Client", admin ? "web" : "mobile")
            .contentType(MediaType.APPLICATION_JSON)
            .accept(MediaType.APPLICATION_JSON)
            .content(JSON.writeValueAsString(Map.of("email", email, "password", PASSWORD)))
            .exchange();
    return JSON.readTree(login.getResponse().getContentAsString()).get("accessToken").asString();
  }

  private JsonNode call(String query, Map<String, Object> variables, String token)
      throws Exception {
    Map<String, Object> body =
        variables.isEmpty()
            ? Map.of("query", query)
            : Map.of("query", query, "variables", variables);
    var request =
        mockMvc
            .post()
            .uri("/graphql")
            .contentType(MediaType.APPLICATION_JSON)
            .accept(MediaType.APPLICATION_JSON);
    if (token != null) {
      request = request.header(HttpHeaders.AUTHORIZATION, "Bearer " + token);
    }
    MvcTestResult response = request.content(JSON.writeValueAsString(body)).exchange();
    return JSON.readTree(response.getResponse().getContentAsString());
  }
}
