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
class CompletePasswordResetIT {

  private static final String PASSWORD = "Correcthorse1!";
  private static final String NEW_PASSWORD = "Newhorsebattery2@";
  private static final JsonMapper JSON = JsonMapper.builder().build();

  @Autowired MockMvcTester mockMvc;

  @Autowired JdbcTemplate jdbcTemplate;

  @Test
  void validTokenReplacesThePassword() throws Exception {
    var admin = signedInAccount("ADMIN", "web");
    var email = registeredEmail();
    var token = resetWithToken(idOf(email), admin);

    var response = complete(token, NEW_PASSWORD);

    assertThat(response.at("/errors").isMissingNode()).isTrue();
    assertThat(response.at("/data/completePasswordReset").asBoolean()).isTrue();
    assertThat(signInStatus(email, NEW_PASSWORD, "mobile")).isEqualTo(200);
    assertThat(signInStatus(email, PASSWORD, "mobile")).isEqualTo(401);
  }

  @Test
  void validTokenEndsTheOtherSessions() throws Exception {
    var admin = signedInAccount("ADMIN", "web");
    var email = registeredEmail();
    var reset = resetFully(idOf(email), admin);
    var temporary = reset.at("/data/resetUserPassword/temporaryPassword").asString();
    var token = reset.at("/data/resetUserPassword/resetToken").asString();
    var refreshToken = body(login(email, temporary, "mobile")).get("refreshToken").asString();

    complete(token, NEW_PASSWORD);

    assertThat(refresh(refreshToken).getResponse().getStatus()).isEqualTo(401);
  }

  @Test
  void tokenUsedTwiceIsRejected() throws Exception {
    var admin = signedInAccount("ADMIN", "web");
    var email = registeredEmail();
    var token = resetWithToken(idOf(email), admin);
    complete(token, NEW_PASSWORD);

    var response = complete(token, "Otherhorse3#abc");

    assertThat(response.at("/errors/0/extensions/code").asString())
        .isEqualTo("INVALID_RESET_TOKEN");
    assertThat(signInStatus(email, NEW_PASSWORD, "mobile")).isEqualTo(200);
  }

  @Test
  void expiredTokenIsRejected() throws Exception {
    var admin = signedInAccount("ADMIN", "web");
    var email = registeredEmail();
    var reset = resetFully(idOf(email), admin);
    var temporary = reset.at("/data/resetUserPassword/temporaryPassword").asString();
    var token = reset.at("/data/resetUserPassword/resetToken").asString();
    jdbcTemplate.update(
        "UPDATE password_reset_token SET expires_at = now() - interval '1 second'"
            + " WHERE token_hash = ?",
        sha256Hex(token));

    var response = complete(token, NEW_PASSWORD);

    assertThat(response.at("/errors/0/extensions/code").asString())
        .isEqualTo("INVALID_RESET_TOKEN");
    assertThat(signInStatus(email, temporary, "mobile")).isEqualTo(200);
  }

  @Test
  void unknownTokenIsRejected() throws Exception {
    var response = complete("not-a-real-token", NEW_PASSWORD);

    assertThat(response.at("/errors/0/extensions/code").asString())
        .isEqualTo("INVALID_RESET_TOKEN");
  }

  @Test
  void policyBreakKeepsTheTokenUnused() throws Exception {
    var admin = signedInAccount("ADMIN", "web");
    var email = registeredEmail();
    var reset = resetFully(idOf(email), admin);
    var temporary = reset.at("/data/resetUserPassword/temporaryPassword").asString();
    var token = reset.at("/data/resetUserPassword/resetToken").asString();

    var response = complete(token, "short");

    assertThat(response.at("/errors/0/extensions/code").asString()).isEqualTo("PASSWORD_INVALID");
    assertThat(response.at("/errors/0/extensions/field").asString()).isEqualTo("newPassword");
    assertThat(
            jdbcTemplate.queryForObject(
                "SELECT count(*) FROM password_reset_token"
                    + " WHERE token_hash = ? AND used_at IS NULL",
                Integer.class,
                sha256Hex(token)))
        .isEqualTo(1);
    assertThat(signInStatus(email, temporary, "mobile")).isEqualTo(200);
  }

  private String resetWithToken(String id, String adminToken) throws Exception {
    return call("mutation { resetUserPassword(id: \"" + id + "\") { resetToken } }", adminToken)
        .at("/data/resetUserPassword/resetToken")
        .asString();
  }

  private JsonNode resetFully(String id, String adminToken) throws Exception {
    return call(
        "mutation { resetUserPassword(id: \"" + id + "\") { temporaryPassword resetToken } }",
        adminToken);
  }

  private JsonNode complete(String token, String newPassword) throws Exception {
    return call(
        "mutation { completePasswordReset(input: { token: \""
            + token
            + "\", newPassword: \""
            + newPassword
            + "\" }) }",
        null);
  }

  private static String sha256Hex(String value) throws Exception {
    return HexFormat.of()
        .formatHex(
            MessageDigest.getInstance("SHA-256").digest(value.getBytes(StandardCharsets.UTF_8)));
  }

  private String registeredEmail() throws Exception {
    var email = "completereset" + uniqueSuffix() + "@example.com";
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
    var email = "completeadmin" + uniqueSuffix() + "@example.com";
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
