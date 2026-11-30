package com.matchmap.api.account;

import static com.matchmap.api.support.GraphqlRequests.uniqueSuffix;
import static org.assertj.core.api.Assertions.assertThat;

import com.matchmap.api.TestcontainersConfiguration;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.HexFormat;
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
    assertThat(response.at("/data/resetUserPassword/user/status").asString()).isEqualTo("ACTIVE");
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

  @Test
  void resetOfAnInactiveAccountKeepsItInactive() throws Exception {
    var admin = signedInAccount("ADMIN", "web");
    var email = registeredEmail();
    var id = idOf(email);
    call(updateUser(id, "status: INACTIVE"), admin);

    var response = reset(id, admin);
    var temporary = response.at("/data/resetUserPassword/temporaryPassword").asString();

    assertThat(response.at("/data/resetUserPassword/user/status").asString()).isEqualTo("INACTIVE");
    assertThat(signInStatus(email, temporary, "mobile")).isEqualTo(401);
    call(updateUser(id, "status: ACTIVE"), admin);
    assertThat(signInStatus(email, temporary, "mobile")).isEqualTo(200);
  }

  private static String updateUser(String id, String input) {
    return "mutation { updateUser(id: \"" + id + "\", input: { " + input + " }) { id status } }";
  }

  @Test
  void unknownAccountIsNotFound() throws Exception {
    var admin = signedInAccount("ADMIN", "web");

    var response = reset("00000000-0000-0000-0000-000000000000", admin);

    assertThat(response.at("/errors/0/extensions/code").asString()).isEqualTo("NOT_FOUND");
  }

  @Test
  void administratorCannotResetTheirOwnPassword() throws Exception {
    var admin = signedInAccount("ADMIN", "web");
    var ownId = call("{ me { id } }", admin).at("/data/me/id").asString();
    var email = call("{ me { email } }", admin).at("/data/me/email").asString();

    var response = reset(ownId, admin);

    assertThat(response.at("/errors/0/extensions/code").asString())
        .isEqualTo("SELF_CHANGE_NOT_ALLOWED");
    assertThat(signInStatus(email, PASSWORD, "web")).isEqualTo(200);
  }

  @Test
  void userCannotResetAPassword() throws Exception {
    var user = signedInAccount("USER", "mobile");
    var email = registeredEmail();
    var id = idOf(email);

    var response = reset(id, user);

    assertThat(response.at("/errors/0/extensions/classification").asString())
        .isEqualTo("FORBIDDEN");
    assertThat(response.at("/errors/0/extensions/code").asString()).isEqualTo("FORBIDDEN");
    assertThat(signInStatus(email, PASSWORD, "mobile")).isEqualTo(200);
  }

  @Test
  void refreshTokenStopsWorkingAfterAReset() throws Exception {
    var admin = signedInAccount("ADMIN", "web");
    var email = registeredEmail();
    var refreshToken = body(login(email, PASSWORD, "mobile")).get("refreshToken").asString();

    reset(idOf(email), admin);

    var response = refresh(refreshToken);
    assertThat(response.getResponse().getStatus()).isEqualTo(401);
    assertThat(body(response).get("error").asString()).isEqualTo("invalid_refresh_token");
  }

  private MvcTestResult refresh(String refreshToken) throws Exception {
    return mockMvc
        .post()
        .uri("/api/auth/refresh")
        .header("X-Client", "mobile")
        .contentType(MediaType.APPLICATION_JSON)
        .accept(MediaType.APPLICATION_JSON)
        .content(JSON.writeValueAsString(Map.of("refreshToken", refreshToken)))
        .exchange();
  }

  @Test
  void resetReturnsARandomResetToken() throws Exception {
    var admin = signedInAccount("ADMIN", "web");
    var id = idOf(registeredEmail());

    var response = resetWithToken(id, admin);

    assertThat(response.at("/errors").isMissingNode()).isTrue();
    assertThat(response.at("/data/resetUserPassword/resetToken").asString())
        .matches("[A-Za-z0-9_-]{43}");
  }

  @Test
  void resetTokenIsStoredOnlyAsAHash() throws Exception {
    var admin = signedInAccount("ADMIN", "web");
    var id = idOf(registeredEmail());
    var token = resetWithToken(id, admin).at("/data/resetUserPassword/resetToken").asString();

    var byHash =
        jdbcTemplate.queryForObject(
            "SELECT count(*) FROM password_reset_token WHERE token_hash = ?",
            Integer.class,
            sha256Hex(token));
    var byPlainToken =
        jdbcTemplate.queryForObject(
            "SELECT count(*) FROM password_reset_token WHERE token_hash = ?", Integer.class, token);

    assertThat(byHash).isEqualTo(1);
    assertThat(byPlainToken).isZero();
  }

  @Test
  void newResetRevokesThePreviousUnusedTokens() throws Exception {
    var admin = signedInAccount("ADMIN", "web");
    var id = idOf(registeredEmail());
    resetWithToken(id, admin);
    resetWithToken(id, admin);

    var unused =
        jdbcTemplate.queryForObject(
            "SELECT count(*) FROM password_reset_token"
                + " WHERE account_id = CAST(? AS uuid) AND used_at IS NULL",
            Integer.class,
            id);

    assertThat(unused).isEqualTo(1);
  }

  private JsonNode resetWithToken(String id, String adminToken) throws Exception {
    return call(
        "mutation { resetUserPassword(id: \""
            + id
            + "\") { user { id } temporaryPassword resetToken } }",
        adminToken);
  }

  private static String sha256Hex(String value) throws Exception {
    return HexFormat.of()
        .formatHex(
            MessageDigest.getInstance("SHA-256").digest(value.getBytes(StandardCharsets.UTF_8)));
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
    var email =
        (role.equals("ADMIN") ? "resetadmin" : "resetuser") + uniqueSuffix() + "@example.com";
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
