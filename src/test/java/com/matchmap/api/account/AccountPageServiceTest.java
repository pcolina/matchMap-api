package com.matchmap.api.account;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class AccountPageServiceTest {

  private final UserAccountRepository accounts = mock(UserAccountRepository.class);
  private final AccountPageService service = new AccountPageService(accounts);

  @Test
  @DisplayName("Page below 1 is rejected")
  void pageBelowOneIsRejected() {
    assertThatThrownBy(() -> service.list(0, 20))
        .isInstanceOfSatisfying(
            AccountException.class,
            e -> {
              assertThat(e.code()).isEqualTo("VALIDATION_FAILED");
              assertThat(e.field()).isEqualTo("page");
            });
    verify(accounts, never()).findAll(any(org.springframework.data.domain.Pageable.class));
  }

  @Test
  @DisplayName("Page size above 100 is rejected")
  void pageSizeAboveOneHundredIsRejected() {
    assertThatThrownBy(() -> service.list(1, 101))
        .isInstanceOfSatisfying(
            AccountException.class,
            e -> {
              assertThat(e.code()).isEqualTo("VALIDATION_FAILED");
              assertThat(e.field()).isEqualTo("pageSize");
            });
    verify(accounts, never()).findAll(any(org.springframework.data.domain.Pageable.class));
  }

  @Test
  @DisplayName("Page is built from the repository page")
  void pageIsBuiltFromTheRepositoryPage() {
    var first = mock(UserAccount.class);
    var second = mock(UserAccount.class);
    var repositoryPage =
        new org.springframework.data.domain.PageImpl<>(
            java.util.List.of(first, second),
            org.springframework.data.domain.PageRequest.of(1, 2),
            5);
    when(accounts.findAll(any(org.springframework.data.domain.Pageable.class)))
        .thenReturn(repositoryPage);

    var result = service.list(2, 2);

    assertThat(result.items()).containsExactly(first, second);
    assertThat(result.page()).isEqualTo(2);
    assertThat(result.pageSize()).isEqualTo(2);
    assertThat(result.totalItems()).isEqualTo(5);
    assertThat(result.totalPages()).isEqualTo(3);
  }

  @Test
  @DisplayName("Page size below 1 is rejected")
  void pageSizeBelowOneIsRejected() {
    assertThatThrownBy(() -> service.list(1, 0))
        .isInstanceOfSatisfying(
            AccountException.class,
            e -> {
              assertThat(e.code()).isEqualTo("VALIDATION_FAILED");
              assertThat(e.field()).isEqualTo("pageSize");
            });
    verify(accounts, never()).findAll(any(org.springframework.data.domain.Pageable.class));
  }
}
