package com.matchmap.api.account;

import java.security.SecureRandom;
import java.util.ArrayList;
import java.util.Collections;
import java.util.stream.Collectors;
import org.springframework.stereotype.Component;

@Component
class TemporaryPasswordGenerator {

  private static final String LOWER = "abcdefghijklmnopqrstuvwxyz";
  private static final String UPPER = "ABCDEFGHIJKLMNOPQRSTUVWXYZ";
  private static final String DIGITS = "0123456789";
  private static final String SPECIAL = "!\"#$%&'()*+,-./:;<=>?@[\\]^_`{|}~";
  private static final int LENGTH = 16;

  private final SecureRandom random = new SecureRandom();

  String generate() {
    var all = LOWER + UPPER + DIGITS + SPECIAL;
    var chars = new ArrayList<Character>();
    chars.add(pick(LOWER));
    chars.add(pick(UPPER));
    chars.add(pick(DIGITS));
    chars.add(pick(SPECIAL));
    while (chars.size() < LENGTH) {
      chars.add(pick(all));
    }
    Collections.shuffle(chars, random);
    return chars.stream().map(String::valueOf).collect(Collectors.joining());
  }

  private char pick(String alphabet) {
    return alphabet.charAt(random.nextInt(alphabet.length()));
  }
}
