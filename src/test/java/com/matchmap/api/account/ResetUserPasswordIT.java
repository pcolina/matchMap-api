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
class ResetUserPasswordIT {

  private static final String PASSWORD = "Correcthorse1!";
  private static final JsonMapper JSON = JsonMapper.builder().build();

  @Autowired MockMvcTester mockMvc;

  @Autowired JdbcTemplate jdbcTemplate;

  @Test
  void administratorResetsAPasswordAndGetsATemporaryPassword() throws Exception {
    var admin = signedInAccount("ADMIN", "web");
    var email = registeredEmail();
    var id = idOf(email);

    var response = reset(id, admin);

    assertThat(response.at("/errors").isMissingNode()).isTrue();
    assertThat(response.at("/data/resetUserPassword/user/id").asString()).isEqualTo(id);
    assertThat(response.at("/data/resetUserPassword/user/status").asString()).isEqualTo("NEW");
    assertThat(response.at("/data/resetUserPassword/temporaryPassword").asString())
        .hasSize(16)
        .satisfies(temporary -> assertThat(PasswordPolicy.isSatisfiedBy(temporary)).isTrue());
  }

  @Test
  void resetPasswordWorksForSignIn() throws Exception {
    var admin = signedInAccount("ADMIN", "web");
    var email = registeredEmail();
    var id = idOf(email);
    var temporary = reset(id, admin).at("/data/resetUserPassword/temporaryPassword").asString();

    assertThat(signInStatus(email, temporary, "mobile")).isEqualTo(200);
    assertThat(signInStatus(email, PASSWORD, "mobile")).isEqualTo(401);
  }

  private String registeredEmail() throws Exception {
    var email = "resetpw" + uniqueSuffix() + "@example.com";
    call(
        "mutation { register(input: { email: \""
            + email
            + "\", password: \""
            + PASSWORD
            + "\" }) { id } }",
        null);
    return email;
  }

  private String idOf(String email) {
    return jdbcTemplate.queryForObject(
        "SELECT id::text FROM user_account WHERE email = ?", String.class, email);
  }

  private String signedInAccount(String role, String client) throws Exception {
    var email = (role.equals("ADMIN") ? "resetadmin" : "resetuser") + uniqueSuffix() + "@example.com";
    call(
        "mutation { register(input: { email: \""
            + email
            + "\", password: \""
            + PASSWORD
            + "\" }) { id } }",
        null);
    jdbcTemplate.update("UPDATE user_account SET role = ? WHERE email = ?", role, email);
    return body(login(email, PASSWORD, client)).get("accessToken").asString();
  }

  private JsonNode reset(String id, String token) throws Exception {
    return call(
        "mutation { resetUserPassword(id: \""
            + id
            + "\") { user { id status } temporaryPassword } }",
        token);
  }

  private int signInStatus(String email, String password, String client) throws Exception {
    return login(email, password, client).getResponse().getStatus();
  }

  private MvcTestResult login(String email, String password, String client) throws Exception {
    return mockMvc
        .post()
        .uri("/api/auth/login")
        .header("X-Client", client)
        .contentType(MediaType.APPLICATION_JSON)
        .accept(MediaType.APPLICATION_JSON)
        .content(JSON.writeValueAsString(Map.of("email", email, "password", password)))
        .exchange();
  }

  private JsonNode body(MvcTestResult response) throws Exception {
    return JSON.readTree(response.getResponse().getContentAsString());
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
