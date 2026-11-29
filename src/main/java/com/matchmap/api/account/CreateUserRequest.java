package com.matchmap.api.account;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

record CreateUserRequest(@NotBlank @Email @Size(max = 254) String email) {}
