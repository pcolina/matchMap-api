package com.matchmap.api.account;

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
  private final UsernameAssigner usernames;
  private final TemporaryPasswordGenerator temporaryPasswords;
  private final ApplicationEventPublisher events;

  UserAdministrationService(
      UserAccountRepository accounts,
      PasswordEncoder passwordEncoder,
      Validator validator,
      UsernameAssigner usernames,
      TemporaryPasswordGenerator temporaryPasswords,
      ApplicationEventPublisher events) {
    this.accounts = accounts;
    this.passwordEncoder = passwordEncoder;
    this.validator = validator;
    this.usernames = usernames;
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
    var username = usernames.assign(email);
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
  UserAccount update(String accountId, UpdateUserInput input, UUID actorId) {
    if (input.role() == null && input.status() == null) {
      throw AccountException.validationFailed("input");
    }
    if (input.status() == UserStatus.NEW) {
      throw AccountException.validationFailed("status");
    }
    var targetId = parseId(accountId);
    var account = accounts.findById(targetId).orElseThrow(AccountException::notFound);
    if (targetId.equals(actorId)
        && (input.status() == UserStatus.INACTIVE || input.role() == UserRole.USER)) {
      throw AccountException.selfChangeNotAllowed();
    }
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

  @Transactional
  CreatedUser resetPassword(String accountId, UUID actorId) {
    var targetId = parseId(accountId);
    var account = accounts.findById(targetId).orElseThrow(AccountException::notFound);
    if (targetId.equals(actorId)) {
      throw AccountException.selfPasswordResetNotAllowed();
    }
    var password = temporaryPasswords.generate();
    account.changePassword(passwordEncoder.encode(password));
    account.changeStatus(UserStatus.NEW);
    events.publishEvent(new PasswordChanged(targetId));
    return new CreatedUser(account, password);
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
}
