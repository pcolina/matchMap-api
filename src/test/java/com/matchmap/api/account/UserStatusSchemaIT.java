package com.matchmap.api.account;

import static com.matchmap.api.support.GraphqlRequests.body;
import static org.assertj.core.api.Assertions.assertThat;

import com.matchmap.api.TestcontainersConfiguration;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.test.web.servlet.assertj.MvcTestResult;

@Import(TestcontainersConfiguration.class)
@SpringBootTest
@AutoConfigureMockMvc
class UserStatusSchemaIT {

  @Autowired MockMvcTester mockMvc;

  @Test
  void userStatusHasTheThreeValues() {
    var response = graphql(body("{ __type(name: \"UserStatus\") { enumValues { name } } }"));

    assertThat(response)
        .bodyJson()
        .extractingPath("$.data.__type.enumValues[*].name")
        .asInstanceOf(org.assertj.core.api.InstanceOfAssertFactories.LIST)
        .containsExactlyInAnyOrder("NEW", "ACTIVE", "INACTIVE");
  }

  @Test
  void userSummaryHasStatus() {
    var response = graphql(body("{ __type(name: \"UserSummary\") { fields { name } } }"));

    assertThat(response)
        .bodyJson()
        .extractingPath("$.data.__type.fields[*].name")
        .asInstanceOf(org.assertj.core.api.InstanceOfAssertFactories.LIST)
        .contains("status");
  }

  @Test
  void mutationsCreateAndUpdateUsersExist() {
    var response = graphql(body("{ __type(name: \"Mutation\") { fields { name } } }"));

    assertThat(response)
        .bodyJson()
        .extractingPath("$.data.__type.fields[*].name")
        .asInstanceOf(org.assertj.core.api.InstanceOfAssertFactories.LIST)
        .contains("createUser", "updateUser");
  }

  @Test
  void createUserReturnsTheUserAndTheTemporaryPassword() {
    var response = graphql(body("{ __type(name: \"CreatedUser\") { fields { name } } }"));

    assertThat(response)
        .bodyJson()
        .extractingPath("$.data.__type.fields[*].name")
        .asInstanceOf(org.assertj.core.api.InstanceOfAssertFactories.LIST)
        .containsExactlyInAnyOrder("user", "temporaryPassword");
  }

  @Test
  void updateUserInputHasOnlyRoleAndStatus() {
    var response = graphql(body("{ __type(name: \"UpdateUserInput\") { inputFields { name } } }"));

    assertThat(response)
        .bodyJson()
        .extractingPath("$.data.__type.inputFields[*].name")
        .asInstanceOf(org.assertj.core.api.InstanceOfAssertFactories.LIST)
        .containsExactlyInAnyOrder("role", "status");
  }

  @Test
  void createUserInputHasEmailAndRole() {
    var response = graphql(body("{ __type(name: \"CreateUserInput\") { inputFields { name } } }"));

    assertThat(response)
        .bodyJson()
        .extractingPath("$.data.__type.inputFields[*].name")
        .asInstanceOf(org.assertj.core.api.InstanceOfAssertFactories.LIST)
        .containsExactlyInAnyOrder("email", "role");
  }

  @Test
  void schemaHasNoDeleteOperation() {
    var response = graphql(body("{ __type(name: \"Mutation\") { fields { name } } }"));

    assertThat(response)
        .bodyJson()
        .extractingPath("$.data.__type.fields[*].name")
        .asInstanceOf(org.assertj.core.api.InstanceOfAssertFactories.LIST)
        .noneMatch(
            name ->
                name.toString().toLowerCase().contains("user")
                    && name.toString().toLowerCase().contains("delete"));
  }

  private MvcTestResult graphql(String requestBody) {
    return mockMvc
        .post()
        .uri("/graphql")
        .contentType(MediaType.APPLICATION_JSON)
        .accept(MediaType.APPLICATION_JSON)
        .content(requestBody)
        .exchange();
  }
}
