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
class UserStatusBehaviourIT {

  private static final String PASSWORD = "Correcthorse1!";
  private static final JsonMapper JSON = JsonMapper.builder().build();

  @Autowired MockMvcTester mockMvc;

  @Autowired JdbcTemplate jdbcTemplate;

  @Test
  void registeredAccountIsActive() throws Exception {
    var email = "registered" + uniqueSuffix() + "@example.com";
    call(
        "mutation { register(input: { email: \""
            + email
            + "\", password: \""
            + PASSWORD
            + "\" }) { id } }",
        null);

    var status =
        jdbcTemplate.queryForObject(
            "SELECT status FROM user_account WHERE email = ?", String.class, email);

    assertThat(status).isEqualTo("ACTIVE");
  }

  @Test
  void usersListExposesStatus() throws Exception {
    var admin = signedInAdministrator();

    var response = call("{ users { items { status } } }", admin);

    assertThat(response.at("/errors").isMissingNode()).isTrue();
    assertThat(response.at("/data/users/items/0/status").asString()).isNotEmpty();
  }

  private String signedInAdministrator() throws Exception {
    var email = "statusadmin" + uniqueSuffix() + "@example.com";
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
