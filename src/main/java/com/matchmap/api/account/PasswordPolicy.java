package com.matchmap.api.account;

import java.util.regex.Pattern;

final class PasswordPolicy {

  static final String REGEX =
      "(?U)(?=.*[a-z])(?=.*[A-Z])(?=.*[!\\\"#$%&'()*+,\\-./:;<=>?@\\[\\\\\\]^_`{|}~])\\S*";

  private static final Pattern PATTERN = Pattern.compile(REGEX);

  private PasswordPolicy() {}

  static boolean isSatisfiedBy(String password) {
    return password != null
        && password.length() >= 6
        && password.length() <= 20
        && PATTERN.matcher(password).matches();
  }
}
