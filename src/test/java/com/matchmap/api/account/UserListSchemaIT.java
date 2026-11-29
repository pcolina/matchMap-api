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
class UserListSchemaIT {

  @Autowired MockMvcTester mockMvc;

  @Test
  void usersQueryTakesPageAndPageSize() {
    var response =
        graphql(
            body(
                "{ __type(name: \"Query\") { fields { name args { name } } } }"));

    assertThat(response)
        .bodyJson()
        .extractingPath("$.data.__type.fields[?(@.name == 'users')].args[*].name")
        .asInstanceOf(org.assertj.core.api.InstanceOfAssertFactories.LIST)
        .containsExactlyInAnyOrder("page", "pageSize");
  }

  @Test
  void userSummaryHasNoSecretOrProfileFields() {
    var response =
        graphql(body("{ __type(name: \"UserSummary\") { fields { name } } }"));

    assertThat(response)
        .bodyJson()
        .extractingPath("$.data.__type.fields[*].name")
        .asInstanceOf(org.assertj.core.api.InstanceOfAssertFactories.LIST)
        .containsExactlyInAnyOrder("id", "email", "username", "role", "createdAt")
        .doesNotContain("passwordHash", "googleSubject", "firstName", "lastName");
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
