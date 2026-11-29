package com.matchmap.api.account;

import com.matchmap.api.moderation.UsernameModeration;
import org.springframework.stereotype.Component;

@Component
class UsernameAssigner {

  private final UserAccountRepository accounts;
  private final UsernameGenerator usernames;
  private final UsernameModeration moderation;

  UsernameAssigner(
      UserAccountRepository accounts, UsernameGenerator usernames, UsernameModeration moderation) {
    this.accounts = accounts;
    this.usernames = usernames;
    this.moderation = moderation;
  }

  String assign(String email) {
    if (!moderation.isBlocked(usernames.baseFor(email))) {
      return usernames.generate(email, accounts::existsByUsername);
    }
    return usernames
        .fallbackUsername(accounts::existsByUsername)
        .orElseThrow(() -> new IllegalStateException("No free fallback username"));
  }
}
