package com.matchmap.api.account;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class PasswordPolicyTest {

  @Test
  void acceptsPasswordsThatMeetEveryRule() {
    assertThat(PasswordPolicy.isSatisfiedBy("Abcdef1!")).isTrue();
    assertThat(PasswordPolicy.isSatisfiedBy("Correcthorse1!")).isTrue();
    assertThat(PasswordPolicy.isSatisfiedBy("Abcdef1é!")).isTrue();
  }

  @Test
  void rejectsLengthOutsideSixToTwenty() {
    assertThat(PasswordPolicy.isSatisfiedBy("Abc1!")).isFalse();
    assertThat(PasswordPolicy.isSatisfiedBy("Abcdefghijklmnopqrst1!")).isFalse();
  }

  @Test
  void rejectsMissingLowercaseUppercaseOrSpecial() {
    assertThat(PasswordPolicy.isSatisfiedBy("ABCDEF!1")).isFalse();
    assertThat(PasswordPolicy.isSatisfiedBy("abcdef!1")).isFalse();
    assertThat(PasswordPolicy.isSatisfiedBy("Abcdef12")).isFalse();
  }

  @Test
  void rejectsWhitespace() {
    assertThat(PasswordPolicy.isSatisfiedBy("Abc def1!")).isFalse();
  }

  @Test
  void rejectsNull() {
    assertThat(PasswordPolicy.isSatisfiedBy(null)).isFalse();
  }
}
