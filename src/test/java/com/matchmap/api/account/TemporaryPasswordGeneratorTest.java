package com.matchmap.api.account;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class TemporaryPasswordGeneratorTest {

  private static final String POLICY =
      "(?U)(?=.*[a-z])(?=.*[A-Z])(?=.*[!\\\"#$%&'()*+,\\-./:;<=>?@\\[\\\\\\]^_`{|}~])\\S*";

  @Test
  void generatedPasswordsFollowThePasswordPolicy() {
    var generator = new TemporaryPasswordGenerator();

    for (int i = 0; i < 50; i++) {
      var password = generator.generate();

      assertThat(password).hasSize(16).matches(POLICY);
    }
  }
}
