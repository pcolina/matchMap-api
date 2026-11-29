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
class SignInStatusIT {

  private static final String PASSWORD = "Correcthorse1!";
  private static final JsonMapper JSON = JsonMapper.builder().build();

  @Autowired MockMvcTester mockMvc;

  @Autowired JdbcTemplate jdbcTemplate;

  @Test
  void inactiveAccountCannotSignIn() throws Exception {
    var email = registeredEmail();
    deactivate(email);

    var response = login(email, PASSWORD, "mobile");

    assertThat(response.getResponse().getStatus()).isEqualTo(401);
    assertThat(body(response).get("error").asString()).isEqualTo("invalid_credentials");
  }

  @Test
  void administratorCannotSignInFromMobile() throws Exception {
    var email = registeredEmail();
    jdbcTemplate.update("UPDATE user_account SET role = 'ADMIN' WHERE email = ?", email);

    var response = login(email, PASSWORD, "mobile");

    assertThat(response.getResponse().getStatus()).isEqualTo(401);
    assertThat(body(response).get("error").asString()).isEqualTo("invalid_credentials");
  }

  @Test
  void administratorSignsInFromWeb() throws Exception {
    var email = registeredEmail();
    jdbcTemplate.update("UPDATE user_account SET role = 'ADMIN' WHERE email = ?", email);

    var response = login(email, PASSWORD, "web");

    assertThat(response.getResponse().getStatus()).isEqualTo(200);
    assertThat(body(response).get("accessToken").asString()).isNotEmpty();
  }

  @Test
  void newUserSignsInWithTheTemporaryPassword() throws Exception {
    var admin = adminToken();
    var email = "newuser" + uniqueSuffix() + "@example.com";
    var created =
        call(
            "mutation { createUser(input: { email: \""
                + email
                + "\", role: USER }) { temporaryPassword } }",
            admin);
    var temporary = created.at("/data/createUser/temporaryPassword").asString();

    var response = login(email, temporary, "mobile");

    assertThat(response.getResponse().getStatus()).isEqualTo(200);
    assertThat(body(response).get("accessToken").asString()).isNotEmpty();
  }

  @Test
  void refusedSignInHasTheSameBodyAsAWrongPassword() throws Exception {
    var email = registeredEmail();
    deactivate(email);
    var wrong = registeredEmail();

    var refusedBody = body(login(email, PASSWORD, "mobile")).toString();
    var wrongBody = body(login(wrong, "Wrongpassword1!", "mobile")).toString();

    assertThat(refusedBody).isEqualTo(wrongBody);
  }

  @Test
  void deactivatedAccountCannotRefresh() throws Exception {
    var email = registeredEmail();
    var refresh = body(login(email, PASSWORD, "mobile")).get("refreshToken").asString();
    deactivate(email);

    var response =
        mockMvc
            .post()
            .uri("/api/auth/refresh")
            .header("X-Client", "mobile")
            .contentType(MediaType.APPLICATION_JSON)
            .accept(MediaType.APPLICATION_JSON)
            .content(JSON.writeValueAsString(Map.of("refreshToken", refresh)))
            .exchange();

    assertThat(response.getResponse().getStatus()).isEqualTo(401);
    assertThat(body(response).get("error").asString()).isEqualTo("invalid_refresh_token");
  }

  private String registeredEmail() throws Exception {
    var email = "signin" + uniqueSuffix() + "@example.com";
    call(
        "mutation { register(input: { email: \""
            + email
            + "\", password: \""
            + PASSWORD
            + "\" }) { id } }",
        null);
    return email;
  }

  private void deactivate(String email) throws Exception {
    jdbcTemplate.update("UPDATE user_account SET status = 'INACTIVE' WHERE email = ?", email);
  }

  private String adminToken() throws Exception {
    var email = "signinadmin" + uniqueSuffix() + "@example.com";
    call(
        "mutation { register(input: { email: \""
            + email
            + "\", password: \""
            + PASSWORD
            + "\" }) { id } }",
        null);
    jdbcTemplate.update("UPDATE user_account SET role = 'ADMIN' WHERE email = ?", email);
    return body(login(email, PASSWORD, "web")).get("accessToken").asString();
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
