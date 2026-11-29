package com.matchmap.api.account;

import java.util.List;

record AccountPage(
    List<UserAccount> items, int page, int pageSize, int totalItems, int totalPages) {}
