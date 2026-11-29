package com.matchmap.api.account;

import java.util.UUID;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.authentication.InsufficientAuthenticationException;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Component;

@Component("accessRules")
public class AccessRules {

  private final UserAccountRepository accounts;

  AccessRules(UserAccountRepository accounts) {
    this.accounts = accounts;
  }

  public boolean signedIn(Authentication authentication) {
    active(authentication);
    return true;
  }

  public boolean user(Authentication authentication) {
    return active(authentication).getRole() == UserRole.USER;
  }

  public boolean administration(Authentication authentication) {
    return active(authentication).getRole() != UserRole.USER;
  }

  public boolean userAdministration(Authentication authentication) {
    return active(authentication).getRole() == UserRole.ADMIN;
  }

  private UserAccount active(Authentication authentication) {
    if (authentication == null
        || !authentication.isAuthenticated()
        || authentication instanceof AnonymousAuthenticationToken) {
      throw new InsufficientAuthenticationException("Sign in is required");
    }
    UUID id;
    try {
      id = UUID.fromString(authentication.getName());
    } catch (IllegalArgumentException e) {
      throw new InsufficientAuthenticationException("Invalid account");
    }
    var account =
        accounts
            .findById(id)
            .orElseThrow(() -> new InsufficientAuthenticationException("Unknown account"));
    if (account.getStatus() == UserStatus.INACTIVE) {
      throw new InsufficientAuthenticationException("Account is inactive");
    }
    return account;
  }
}
