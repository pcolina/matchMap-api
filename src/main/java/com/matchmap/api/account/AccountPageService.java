package com.matchmap.api.account;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;

@Service
class AccountPageService {

  private static final int MAX_PAGE_SIZE = 100;

  private final UserAccountRepository accounts;

  AccountPageService(UserAccountRepository accounts) {
    this.accounts = accounts;
  }

  @RequiresUserAdministration
  AccountPage list(int page, int pageSize) {
    if (page < 1) {
      throw AccountException.validationFailed("page");
    }
    if (pageSize < 1 || pageSize > MAX_PAGE_SIZE) {
      throw AccountException.validationFailed("pageSize");
    }
    Page<UserAccount> result =
        accounts.findAll(
            PageRequest.of(
                page - 1,
                pageSize,
                Sort.by("createdAt").ascending().and(Sort.by("id").ascending())));
    return new AccountPage(
        result.getContent(),
        page,
        pageSize,
        (int) result.getTotalElements(),
        result.getTotalPages());
  }
}
