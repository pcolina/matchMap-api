package com.matchmap.api.account;

import java.util.UUID;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
class PasswordChangeService {

  private final UserAccountRepository accounts;
  private final PasswordEncoder passwordEncoder;
  private final ApplicationEventPublisher events;

  PasswordChangeService(
      UserAccountRepository accounts,
      PasswordEncoder passwordEncoder,
      ApplicationEventPublisher events) {
    this.accounts = accounts;
    this.passwordEncoder = passwordEncoder;
    this.events = events;
  }

  @Transactional
  UserAccount change(UUID accountId, ChangePasswordInput input) {
    var account = accounts.findById(accountId).orElseThrow(AccountException::notFound);
    var hash = account.getPasswordHash();
    if (hash == null || !passwordEncoder.matches(input.currentPassword(), hash)) {
      throw AccountException.invalidCredentials();
    }
    if (!PasswordPolicy.isSatisfiedBy(input.newPassword())) {
      throw AccountException.passwordInvalid("newPassword");
    }
    if (input.newPassword().equals(input.currentPassword())) {
      throw AccountException.validationFailed("newPassword");
    }
    account.changePassword(passwordEncoder.encode(input.newPassword()));
    if (account.getStatus() == UserStatus.NEW) {
      account.changeStatus(UserStatus.ACTIVE);
    }
    events.publishEvent(new PasswordChanged(accountId));
    return account;
  }
}
