package com.matchmap.api.account;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class AccountRolesTest {

  private final UserAccountRepository accounts = mock(UserAccountRepository.class);
  private final AccountRoles roles = new AccountRoles(accounts);

  @Test
  @DisplayName("Anonymous user is not an administrator")
  void returnsFalseForAnonymousUser() {
    assertThat(roles.isAdmin("anonymousUser")).isFalse();
  }

  @Test
  @DisplayName("Any name that is not an account id is not an administrator")
  void returnsFalseForAnyNonUuidName() {
    assertThat(roles.isAdmin("alice")).isFalse();
    assertThat(roles.isAdmin("")).isFalse();
    assertThat(roles.isAdmin("123")).isFalse();
  }

  @Test
  @DisplayName("Only an account with role ADMIN is an administrator")
  void returnsTrueOnlyForAdminAccount() {
    UUID adminId = UUID.randomUUID();
    UUID userId = UUID.randomUUID();
    UserAccount admin = mock(UserAccount.class);
    UserAccount user = mock(UserAccount.class);
    when(admin.getRole()).thenReturn(UserRole.ADMIN);
    when(user.getRole()).thenReturn(UserRole.USER);
    when(accounts.findById(adminId)).thenReturn(Optional.of(admin));
    when(accounts.findById(userId)).thenReturn(Optional.of(user));

    assertThat(roles.isAdmin(adminId.toString())).isTrue();
    assertThat(roles.isAdmin(userId.toString())).isFalse();
  }
}
