package com.matchmap.api.account;

record PasswordReset(UserAccount user, String temporaryPassword, String resetToken) {}
