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
class RoleRuleIT {

  private static final String PASSWORD = "Correcthorse1!";
  private static final JsonMapper JSON = JsonMapper.builder().build();
  private static final String MATCHMAP_OPERATION = "{ cityPins { status } }";
  private static final String ADMIN_OPERATION = "{ prohibitedWords { id word } }";

  @Autowired MockMvcTester mockMvc;

  @Autowired JdbcTemplate jdbcTemplate;

  @Test
  void userCallsAMatchmapOperation() throws Exception {
    var token = signedInAccount("USER", "mobile");

    assertThat(call(MATCHMAP_OPERATION, token).at("/errors").isMissingNode()).isTrue();
  }

  @Test
  void administratorCallsAMatchmapOperationAndIsForbidden() throws Exception {
    var token = signedInAccount("ADMIN", "web");

    assertThat(call(MATCHMAP_OPERATION, token).at("/errors/0/extensions/classification").asString())
        .isEqualTo("FORBIDDEN");
  }

  @Test
  void administratorCallsAnAdministrationOperation() throws Exception {
    var token = signedInAccount("ADMIN", "web");

    assertThat(call(ADMIN_OPERATION, token).at("/errors").isMissingNode()).isTrue();
  }

  @Test
  void userCallsAnAdministrationOperationAndIsForbidden() throws Exception {
    var token = signedInAccount("USER", "mobile");

    assertThat(call(ADMIN_OPERATION, token).at("/errors/0/extensions/classification").asString())
        .isEqualTo("FORBIDDEN");
  }

  @Test
  void anyRoleReadsMe() throws Exception {
    var admin = signedInAccount("ADMIN", "web");

    assertThat(call("{ me { id role } }", admin).at("/data/me/role").asString()).isEqualTo("ADMIN");
  }

  @Test
  void roleChangeAppliesWithoutANewSignIn() throws Exception {
    var token = signedInAccount("USER", "mobile");
    var email = accountEmail(token);
    assertThat(call(ADMIN_OPERATION, token).at("/errors/0/extensions/classification").asString())
        .isEqualTo("FORBIDDEN");

    jdbcTemplate.update("UPDATE user_account SET role = 'ADMIN' WHERE email = ?", email);

    assertThat(call(ADMIN_OPERATION, token).at("/errors").isMissingNode()).isTrue();
  }

  @Test
  void inactiveAccountWithAValidTokenIsUnauthorized() throws Exception {
    var token = signedInAccount("USER", "mobile");
    var email = accountEmail(token);

    jdbcTemplate.update("UPDATE user_account SET status = 'INACTIVE' WHERE email = ?", email);

    assertThat(call("{ me { id } }", token).at("/errors/0/extensions/classification").asString())
        .isEqualTo("UNAUTHORIZED");
  }

  private String signedInAccount(String role, String client) throws Exception {
    var email = (role.equals("ADMIN") ? "roleadmin" : "roleuser") + uniqueSuffix() + "@example.com";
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

  private String accountEmail(String token) throws Exception {
    return call("{ me { email } }", token).at("/data/me/email").asString();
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
