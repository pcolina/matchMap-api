package com.matchmap.api.account;

import java.time.Instant;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
class PasswordResetService {

  private final PasswordResetTokenRepository resetTokens;
  private final UserAccountRepository accounts;
  private final PasswordEncoder passwordEncoder;
  private final ApplicationEventPublisher events;

  PasswordResetService(
      PasswordResetTokenRepository resetTokens,
      UserAccountRepository accounts,
      PasswordEncoder passwordEncoder,
      ApplicationEventPublisher events) {
    this.resetTokens = resetTokens;
    this.accounts = accounts;
    this.passwordEncoder = passwordEncoder;
    this.events = events;
  }

  @Transactional
  boolean complete(CompletePasswordResetInput input) {
    var now = Instant.now();
    var reset =
        resetTokens
            .findByTokenHash(PasswordResetTokens.hash(input.token()))
            .filter(token -> token.isUsableAt(now))
            .orElseThrow(AccountException::invalidResetToken);
    if (!PasswordPolicy.isSatisfiedBy(input.newPassword())) {
      throw AccountException.passwordInvalid("newPassword");
    }
    var account =
        accounts.findById(reset.getAccountId()).orElseThrow(AccountException::invalidResetToken);
    account.changePassword(passwordEncoder.encode(input.newPassword()));
    reset.markUsed(now);
    events.publishEvent(new PasswordChanged(account.getId()));
    return true;
  }
}
