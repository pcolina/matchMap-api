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
class UsernameRuleIT {

  private static final String PASSWORD = "Correcthorse1!";
  private static final JsonMapper JSON = JsonMapper.builder().build();

  @Autowired MockMvcTester mockMvc;

  @Autowired JdbcTemplate jdbcTemplate;

  @Test
  void administratorCreatedUsernameIsTakenFromTheEmail() throws Exception {
    var admin = signedInAdministrator();
    var prefix = "ana" + uniqueSuffix();

    var response = call(createUser(prefix + "@example.com"), admin);

    assertThat(response.at("/data/createUser/user/username").asString()).isEqualTo(prefix);
  }

  @Test
  void administratorCreatedUsernameIsUniqueLikeRegistration() throws Exception {
    var admin = signedInAdministrator();
    var prefix = "shared" + uniqueSuffix();
    call(
        "mutation { register(input: { email: \""
            + prefix
            + "@one.example\", password: \""
            + PASSWORD
            + "\" }) { username } }",
        null);

    var response = call(createUser(prefix + "@two.example"), admin);

    assertThat(response.at("/data/createUser/user/username").asString()).isEqualTo(prefix + "_2");
  }

  @Test
  void administratorCreatedBlockedUsernameGetsTheFallback() throws Exception {
    var admin = signedInAdministrator();

    var response = call(createUser("support@" + uniqueSuffix() + ".example"), admin);

    assertThat(response.at("/data/createUser/user/username").asString()).startsWith("user_");
    assertThat(response.at("/data/createUser/user/username").asString()).hasSize(13);
  }

  private static String createUser(String email) {
    return "mutation { createUser(input: { email: \""
        + email
        + "\", role: USER }) { user { username } } }";
  }

  private String signedInAdministrator() throws Exception {
    var email = "usernameadmin" + uniqueSuffix() + "@example.com";
    call(
        "mutation { register(input: { email: \""
            + email
            + "\", password: \""
            + PASSWORD
            + "\" }) { id } }",
        null);
    jdbcTemplate.update("UPDATE user_account SET role = 'ADMIN' WHERE email = ?", email);
    var login =
        mockMvc
            .post()
            .uri("/api/auth/login")
            .header("X-Client", "web")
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
