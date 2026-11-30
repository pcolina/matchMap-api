package com.matchmap.api.account;

record CompletePasswordResetInput(String token, String newPassword) {}
