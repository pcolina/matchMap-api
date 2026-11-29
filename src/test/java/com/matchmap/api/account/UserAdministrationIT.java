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
class UserAdministrationIT {

  private static final String PASSWORD = "Correcthorse1!";
  private static final JsonMapper JSON = JsonMapper.builder().build();

  @Autowired MockMvcTester mockMvc;

  @Autowired JdbcTemplate jdbcTemplate;

  @Test
  void administratorCreatesAUserWithStatusNewAndATemporaryPassword() throws Exception {
    var admin = signedInAccount("ADMIN", "web");
    var email = "created" + uniqueSuffix() + "@example.com";

    var response = call(createUser(email, "USER"), admin);

    assertThat(response.at("/errors").isMissingNode()).isTrue();
    assertThat(response.at("/data/createUser/user/status").asString()).isEqualTo("NEW");
    assertThat(response.at("/data/createUser/user/role").asString()).isEqualTo("USER");
    assertThat(response.at("/data/createUser/user/email").asString()).isEqualTo(email);
    assertThat(response.at("/data/createUser/temporaryPassword").asString()).hasSize(16);
  }

  @Test
  void administratorCreatedAccountHasTheRoleItWasGiven() throws Exception {
    var admin = signedInAccount("ADMIN", "web");
    var email = "giventrole" + uniqueSuffix() + "@example.com";

    var response = call(createUser(email, "ADMIN"), admin);

    assertThat(response.at("/data/createUser/user/role").asString()).isEqualTo("ADMIN");
  }

  @Test
  void emailAlreadyInUseIsRejected() throws Exception {
    var admin = signedInAccount("ADMIN", "web");
    var email = "taken" + uniqueSuffix() + "@example.com";
    call(createUser(email, "USER"), admin);

    var response = call(createUser(email.toUpperCase(), "USER"), admin);

    assertThat(response.at("/errors/0/extensions/code").asString()).isEqualTo("EMAIL_TAKEN");
  }

  @Test
  void invalidEmailIsRejected() throws Exception {
    var admin = signedInAccount("ADMIN", "web");

    var response = call(createUser("not-an-email", "USER"), admin);

    assertThat(response.at("/errors/0/extensions/code").asString()).isEqualTo("VALIDATION_FAILED");
    assertThat(response.at("/errors/0/extensions/field").asString()).isEqualTo("email");
  }

  @Test
  void userCannotCreateAnAccount() throws Exception {
    var user = signedInAccount("USER", "mobile");

    var response = call(createUser("nope" + uniqueSuffix() + "@example.com", "USER"), user);

    assertThat(response.at("/errors/0/extensions/classification").asString())
        .isEqualTo("FORBIDDEN");
  }

  @Test
  void administratorChangesTheRole() throws Exception {
    var admin = signedInAccount("ADMIN", "web");
    var id = createdId(admin);

    var response = call(updateUser(id, "role: ADMIN"), admin);

    assertThat(response.at("/data/updateUser/role").asString()).isEqualTo("ADMIN");
  }

  @Test
  void administratorDeactivatesAndReactivatesAnAccount() throws Exception {
    var admin = signedInAccount("ADMIN", "web");
    var id = createdId(admin);

    assertThat(
            call(updateUser(id, "status: INACTIVE"), admin)
                .at("/data/updateUser/status")
                .asString())
        .isEqualTo("INACTIVE");
    assertThat(
            call(updateUser(id, "status: ACTIVE"), admin).at("/data/updateUser/status").asString())
        .isEqualTo("ACTIVE");
  }

  @Test
  void statusNewCannotBeAssigned() throws Exception {
    var admin = signedInAccount("ADMIN", "web");
    var id = createdId(admin);

    var response = call(updateUser(id, "status: NEW"), admin);

    assertThat(response.at("/errors/0/extensions/code").asString()).isEqualTo("VALIDATION_FAILED");
    assertThat(response.at("/errors/0/extensions/field").asString()).isEqualTo("status");
  }

  @Test
  void emptyUpdateIsRejected() throws Exception {
    var admin = signedInAccount("ADMIN", "web");
    var id = createdId(admin);

    var response = call(updateUser(id, ""), admin);

    assertThat(response.at("/errors/0/extensions/code").asString()).isEqualTo("VALIDATION_FAILED");
    assertThat(response.at("/errors/0/extensions/field").asString()).isEqualTo("input");
  }

  @Test
  void unknownAccountIsNotFound() throws Exception {
    var admin = signedInAccount("ADMIN", "web");

    var response = call(updateUser("00000000-0000-0000-0000-000000000000", "role: USER"), admin);

    assertThat(response.at("/errors/0/extensions/code").asString()).isEqualTo("NOT_FOUND");
  }

  @Test
  void personalDataIsNotEditable() throws Exception {
    var admin = signedInAccount("ADMIN", "web");
    var id = createdId(admin);

    var response = call(updateUser(id, "role: USER, firstName: \"Ana\""), admin);

    assertThat(response.at("/errors").isMissingNode()).isFalse();
    assertThat(response.at("/data").isMissingNode() || response.at("/data").isNull()).isTrue();
  }

  @Test
  void userCannotUpdateAnAccount() throws Exception {
    var admin = signedInAccount("ADMIN", "web");
    var id = createdId(admin);
    var user = signedInAccount("USER", "mobile");

    var response = call(updateUser(id, "status: INACTIVE"), user);

    assertThat(response.at("/errors/0/extensions/classification").asString())
        .isEqualTo("FORBIDDEN");
  }

  private String createdId(String admin) throws Exception {
    var email = "managed" + uniqueSuffix() + "@example.com";
    return call(createUser(email, "USER"), admin).at("/data/createUser/user/id").asString();
  }

  private static String createUser(String email, String role) {
    return "mutation { createUser(input: { email: \""
        + email
        + "\", role: "
        + role
        + " }) { user { id email role status username } temporaryPassword } }";
  }

  private static String updateUser(String id, String input) {
    return "mutation { updateUser(id: \""
        + id
        + "\", input: { "
        + input
        + " }) { id role status } }";
  }

  private String signedInAccount(String role, String client) throws Exception {
    var email = (role.equals("ADMIN") ? "admintest" : "usertest") + uniqueSuffix() + "@example.com";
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
