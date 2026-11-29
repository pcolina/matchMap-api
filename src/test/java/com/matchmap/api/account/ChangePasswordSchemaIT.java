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
class ChangePasswordSchemaIT {

  @Autowired MockMvcTester mockMvc;

  @Test
  void mutationChangePasswordExists() {
    var response = graphql(body("{ __type(name: \"Mutation\") { fields { name } } }"));

    assertThat(response)
        .bodyJson()
        .extractingPath("$.data.__type.fields[*].name")
        .asInstanceOf(org.assertj.core.api.InstanceOfAssertFactories.LIST)
        .contains("changePassword");
  }

  @Test
  void changePasswordInputHasCurrentAndNewPassword() {
    var response =
        graphql(body("{ __type(name: \"ChangePasswordInput\") { inputFields { name } } }"));

    assertThat(response)
        .bodyJson()
        .extractingPath("$.data.__type.inputFields[*].name")
        .asInstanceOf(org.assertj.core.api.InstanceOfAssertFactories.LIST)
        .containsExactlyInAnyOrder("currentPassword", "newPassword");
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
