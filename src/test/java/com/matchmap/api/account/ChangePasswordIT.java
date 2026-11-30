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
class ChangePasswordIT {

  private static final String PASSWORD = "Correcthorse1!";
  private static final String NEW_PASSWORD = "Newhorsebattery2@";
  private static final JsonMapper JSON = JsonMapper.builder().build();

  @Autowired MockMvcTester mockMvc;

  @Autowired JdbcTemplate jdbcTemplate;

  @Test
  void correctChangeReplacesThePassword() throws Exception {
    var email = registeredEmail();
    var token = signIn(email, PASSWORD, "mobile");

    var response = change(token, PASSWORD, NEW_PASSWORD);

    assertThat(response.at("/errors").isMissingNode()).isTrue();
    assertThat(response.at("/data/changePassword/id").asString()).isNotEmpty();
    assertThat(signInStatus(email, NEW_PASSWORD, "mobile")).isEqualTo(200);
    assertThat(signInStatus(email, PASSWORD, "mobile")).isEqualTo(401);
  }

  @Test
  void anonymousClientCannotChangePassword() throws Exception {
    var response = change(null, PASSWORD, NEW_PASSWORD);

    assertThat(response.at("/errors/0/extensions/classification").asString())
        .isEqualTo("UNAUTHORIZED");
  }

  @Test
  void wrongCurrentPasswordIsRejected() throws Exception {
    var email = registeredEmail();
    var token = signIn(email, PASSWORD, "mobile");

    var response = change(token, "Wrongpassword1!", NEW_PASSWORD);

    assertThat(response.at("/errors/0/extensions/code").asString())
        .isEqualTo("INVALID_CREDENTIALS");
    assertThat(signInStatus(email, PASSWORD, "mobile")).isEqualTo(200);
  }

  @Test
  void newPasswordThatBreaksThePolicyIsRejected() throws Exception {
    var email = registeredEmail();
    var token = signIn(email, PASSWORD, "mobile");

    var response = change(token, PASSWORD, "short");

    assertThat(response.at("/errors/0/extensions/code").asString()).isEqualTo("PASSWORD_INVALID");
    assertThat(response.at("/errors/0/extensions/field").asString()).isEqualTo("newPassword");
  }

  @Test
  void newPasswordEqualToTheCurrentOneIsRejected() throws Exception {
    var email = registeredEmail();
    var token = signIn(email, PASSWORD, "mobile");

    var response = change(token, PASSWORD, PASSWORD);

    assertThat(response.at("/errors/0/extensions/code").asString()).isEqualTo("VALIDATION_FAILED");
    assertThat(response.at("/errors/0/extensions/field").asString()).isEqualTo("newPassword");
  }

  @Test
  void administratorCreatedAccountKeepsItsActiveStatusAfterTheChange() throws Exception {
    var admin = adminToken();
    var email = "newchange" + uniqueSuffix() + "@example.com";
    var temporary =
        call(
                "mutation { createUser(input: { email: \""
                    + email
                    + "\", role: USER }) { temporaryPassword } }",
                admin)
            .at("/data/createUser/temporaryPassword")
            .asString();
    var token = signIn(email, temporary, "mobile");

    change(token, temporary, NEW_PASSWORD);

    assertThat(statusOf(email)).isEqualTo("ACTIVE");
  }

  @Test
  void activeAccountKeepsItsStatus() throws Exception {
    var email = registeredEmail();
    var token = signIn(email, PASSWORD, "mobile");

    change(token, PASSWORD, NEW_PASSWORD);

    assertThat(statusOf(email)).isEqualTo("ACTIVE");
  }

  @Test
  void changeEndsTheOtherSessions() throws Exception {
    var email = registeredEmail();
    var token = signIn(email, PASSWORD, "mobile");
    var refresh = refreshTokenOf(email, PASSWORD);

    change(token, PASSWORD, NEW_PASSWORD);

    assertThat(refresh(refresh)).isEqualTo(401);
  }

  @Test
  void failedChangeKeepsTheSessions() throws Exception {
    var email = registeredEmail();
    var token = signIn(email, PASSWORD, "mobile");
    var refresh = refreshTokenOf(email, PASSWORD);

    change(token, "Wrongpassword1!", NEW_PASSWORD);

    assertThat(refresh(refresh)).isEqualTo(200);
  }

  private String registeredEmail() throws Exception {
    var email = "changepw" + uniqueSuffix() + "@example.com";
    call(
        "mutation { register(input: { email: \""
            + email
            + "\", password: \""
            + PASSWORD
            + "\" }) { id } }",
        null);
    return email;
  }

  private String statusOf(String email) {
    return jdbcTemplate.queryForObject(
        "SELECT status FROM user_account WHERE email = ?", String.class, email);
  }

  private String adminToken() throws Exception {
    var email = "changepwadmin" + uniqueSuffix() + "@example.com";
    call(
        "mutation { register(input: { email: \""
            + email
            + "\", password: \""
            + PASSWORD
            + "\" }) { id } }",
        null);
    jdbcTemplate.update("UPDATE user_account SET role = 'ADMIN' WHERE email = ?", email);
    return signIn(email, PASSWORD, "web");
  }

  private String signIn(String email, String password, String client) throws Exception {
    return body(login(email, password, client)).get("accessToken").asString();
  }

  private String refreshTokenOf(String email, String password) throws Exception {
    return body(login(email, password, "mobile")).get("refreshToken").asString();
  }

  private int signInStatus(String email, String password, String client) throws Exception {
    return login(email, password, client).getResponse().getStatus();
  }

  private int refresh(String refreshToken) throws Exception {
    return mockMvc
        .post()
        .uri("/api/auth/refresh")
        .header("X-Client", "mobile")
        .contentType(MediaType.APPLICATION_JSON)
        .accept(MediaType.APPLICATION_JSON)
        .content(JSON.writeValueAsString(Map.of("refreshToken", refreshToken)))
        .exchange()
        .getResponse()
        .getStatus();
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

  private JsonNode change(String token, String current, String next) throws Exception {
    var query =
        "mutation { changePassword(input: { currentPassword: \""
            + current
            + "\", newPassword: \""
            + next
            + "\" }) { id } }";
    return call(query, token);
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
