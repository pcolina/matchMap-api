package com.matchmap.api.account;

import static com.matchmap.api.support.GraphqlRequests.uniqueSuffix;
import static org.assertj.core.api.Assertions.assertThat;

import com.matchmap.api.TestcontainersConfiguration;
import java.util.Map;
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
class AdministratorGuardsIT {

  private static final String PASSWORD = "Correcthorse1!";
  private static final JsonMapper JSON = JsonMapper.builder().build();

  @Autowired MockMvcTester mockMvc;

  @Autowired JdbcTemplate jdbcTemplate;

  @Test
  void administratorCannotDeactivateThemselves() throws Exception {
    var admin = signedInAdministrator();
    var id = myId(admin);

    var response = call(update(id, "status: INACTIVE"), admin);

    assertThat(response.at("/errors/0/extensions/code").asString())
        .isEqualTo("SELF_CHANGE_NOT_ALLOWED");
    assertThat(statusOf(id)).isEqualTo("ACTIVE");
  }

  @Test
  void administratorCannotDemoteThemselves() throws Exception {
    var admin = signedInAdministrator();
    var id = myId(admin);

    var response = call(update(id, "role: USER"), admin);

    assertThat(response.at("/errors/0/extensions/code").asString())
        .isEqualTo("SELF_CHANGE_NOT_ALLOWED");
    assertThat(roleOf(id)).isEqualTo("ADMIN");
  }

  @Test
  void administratorCanReactivateThemselves() throws Exception {
    var admin = signedInAdministrator();
    var id = myId(admin);

    var response = call(update(id, "status: ACTIVE"), admin);

    assertThat(response.at("/errors").isMissingNode()).isTrue();
  }

  @Test
  void forbiddenOperationCarriesTheForbiddenCode() throws Exception {
    var user = signedInUser();

    var response =
        call(
            "mutation { createUser(input: { email: \"x"
                + uniqueSuffix()
                + "@example.com\", role: USER }) { temporaryPassword } }",
            user);

    assertThat(response.at("/errors/0/extensions/classification").asString())
        .isEqualTo("FORBIDDEN");
    assertThat(response.at("/errors/0/extensions/code").asString()).isEqualTo("FORBIDDEN");
  }

  @Test
  void createUserUsesASuffixWhenTheUsernameIsTaken() throws Exception {
    var admin = signedInAdministrator();
    var prefix = "taken" + uniqueSuffix();
    jdbcTemplate.update(
        "INSERT INTO user_account (id, email, username, created_at, first_visit, subscription,"
            + " role) VALUES (?, ?, ?, now(), true, 'FREE', 'USER')",
        java.util.UUID.randomUUID(),
        prefix + "-other@example.com",
        prefix);

    var response =
        call(
            "mutation { createUser(input: { email: \""
                + prefix
                + "@example.com\", role: USER }) { user { id username } } }",
            admin);

    assertThat(response.at("/data/createUser/user/username").asString()).isEqualTo(prefix + "_2");
  }

  private String update(String id, String input) {
    return "mutation { updateUser(id: \""
        + id
        + "\", input: { "
        + input
        + " }) { id role status } }";
  }

  private String myId(String token) throws Exception {
    return call("{ me { id } }", token).at("/data/me/id").asString();
  }

  private String statusOf(String id) {
    return jdbcTemplate.queryForObject(
        "SELECT status FROM user_account WHERE id = ?::uuid", String.class, id);
  }

  private String roleOf(String id) {
    return jdbcTemplate.queryForObject(
        "SELECT role FROM user_account WHERE id = ?::uuid", String.class, id);
  }

  private String signedInAdministrator() throws Exception {
    return signedIn("guardadmin", "ADMIN", "web");
  }

  private String signedInUser() throws Exception {
    return signedIn("guarduser", "USER", "mobile");
  }

  private String signedIn(String prefix, String role, String client) throws Exception {
    var email = prefix + uniqueSuffix() + "@example.com";
    call(
        "mutation { register(input: { email: \""
            + email
            + "\", password: \""
            + PASSWORD
            + "\" }) { id } }",
        null);
    jdbcTemplate.update("UPDATE user_account SET role = ? WHERE email = ?", role, email);
    var login =
        mockMvc
            .post()
            .uri("/api/auth/login")
            .header("X-Client", client)
            .contentType(MediaType.APPLICATION_JSON)
            .accept(MediaType.APPLICATION_JSON)
            .content(JSON.writeValueAsString(Map.of("email", email, "password", PASSWORD)))
            .exchange();
    return JSON.readTree(login.getResponse().getContentAsString()).get("accessToken").asString();
  }

  private JsonNode call(String query, String token) throws Exception {
    var request =
        mockMvc
            .post()
            .uri("/graphql")
            .contentType(MediaType.APPLICATION_JSON)
            .accept(MediaType.APPLICATION_JSON);
    if (token != null) {
      request = request.header(HttpHeaders.AUTHORIZATION, "Bearer " + token);
    }
    MvcTestResult response =
        request.content(JSON.writeValueAsString(Map.of("query", query))).exchange();
    return JSON.readTree(response.getResponse().getContentAsString());
  }
}
