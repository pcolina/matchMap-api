package com.matchmap.api.account;

import com.matchmap.api.moderation.UsernameModeration;
import jakarta.validation.Validator;
import java.time.Instant;
import java.util.Locale;
import java.util.UUID;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
class UserAdministrationService {

  private final UserAccountRepository accounts;
  private final PasswordEncoder passwordEncoder;
  private final Validator validator;
  private final UsernameGenerator usernames;
  private final UsernameModeration moderation;
  private final TemporaryPasswordGenerator temporaryPasswords;
  private final ApplicationEventPublisher events;

  UserAdministrationService(
      UserAccountRepository accounts,
      PasswordEncoder passwordEncoder,
      Validator validator,
      UsernameGenerator usernames,
      UsernameModeration moderation,
      TemporaryPasswordGenerator temporaryPasswords,
      ApplicationEventPublisher events) {
    this.accounts = accounts;
    this.passwordEncoder = passwordEncoder;
    this.validator = validator;
    this.usernames = usernames;
    this.moderation = moderation;
    this.temporaryPasswords = temporaryPasswords;
    this.events = events;
  }

  @Transactional
  CreatedUser create(CreateUserInput input) {
    var email = input.email() == null ? null : input.email().trim().toLowerCase(Locale.ROOT);
    validateEmail(email);
    if (accounts.existsByEmail(email)) {
      throw AccountException.emailTaken();
    }
    var username = assignUsername(email);
    var password = temporaryPasswords.generate();
    var account =
        new UserAccount(
            UUID.randomUUID(), email, username, passwordEncoder.encode(password), Instant.now());
    account.changeRole(input.role());
    account.changeStatus(UserStatus.NEW);
    try {
      return new CreatedUser(accounts.saveAndFlush(account), password);
    } catch (DataIntegrityViolationException e) {
      if (accounts.existsByUsername(username)) {
        throw AccountException.usernameTaken();
      }
      throw AccountException.emailTaken();
    }
  }

  @Transactional
  UserAccount update(String accountId, UpdateUserInput input) {
    if (input.role() == null && input.status() == null) {
      throw AccountException.validationFailed("input");
    }
    if (input.status() == UserStatus.NEW) {
      throw AccountException.validationFailed("status");
    }
    var account = accounts.findById(parseId(accountId)).orElseThrow(AccountException::notFound);
    if (input.role() != null) {
      account.changeRole(input.role());
    }
    if (input.status() != null) {
      account.changeStatus(input.status());
      if (input.status() == UserStatus.INACTIVE) {
        events.publishEvent(new AccountDeactivated(account.getId()));
      }
    }
    return account;
  }

  private static UUID parseId(String value) {
    try {
      return UUID.fromString(value);
    } catch (IllegalArgumentException e) {
      throw AccountException.notFound();
    }
  }

  private void validateEmail(String email) {
    if (!validator.validate(new CreateUserRequest(email)).isEmpty()) {
      throw AccountException.validationFailed("email");
    }
  }

  private String assignUsername(String email) {
    if (!moderation.isBlocked(usernames.baseFor(email))) {
      return usernames.generate(email, accounts::existsByUsername);
    }
    return usernames
        .fallbackUsername(accounts::existsByUsername)
        .orElseThrow(() -> new IllegalStateException("No free fallback username"));
  }
}
