package com.matchmap.api.account;

import java.util.UUID;
import org.springframework.stereotype.Component;

@Component
public class AccountRoles {

  private final UserAccountRepository accounts;

  AccountRoles(UserAccountRepository accounts) {
    this.accounts = accounts;
  }

  public boolean isAdmin(String accountId) {
    UUID id;
    try {
      id = UUID.fromString(accountId);
    } catch (IllegalArgumentException e) {
      return false;
    }
    return accounts
        .findById(id)
        .map(account -> account.getRole() == UserRole.ADMIN)
        .orElse(false);
  }
}
