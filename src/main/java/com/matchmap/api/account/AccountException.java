package com.matchmap.api.account;

class AccountException extends RuntimeException {

  private static final long serialVersionUID = 1L;

  private final String code;
  private final String field;

  AccountException(String code, String field, String message) {
    super(message, null, false, false);
    this.code = code;
    this.field = field;
  }

  static AccountException invalidCredentials() {
    return new AccountException("INVALID_CREDENTIALS", null, "Current password is incorrect");
  }

  static AccountException selfChangeNotAllowed() {
    return new AccountException(
        "SELF_CHANGE_NOT_ALLOWED", null, "An administrator cannot change their own status or role");
  }

  static AccountException selfPasswordResetNotAllowed() {
    return new AccountException(
        "SELF_CHANGE_NOT_ALLOWED", null, "An administrator cannot reset their own password");
  }

  static AccountException invalidResetToken() {
    return new AccountException("INVALID_RESET_TOKEN", null, "Reset token is invalid or expired");
  }

  static AccountException passwordInvalid(String field) {
    return new AccountException("PASSWORD_INVALID", field, "Invalid password");
  }

  static AccountException notFound() {
    return new AccountException("NOT_FOUND", null, "Account not found");
  }

  static AccountException emailTaken() {
    return new AccountException("EMAIL_TAKEN", null, "Email is already in use");
  }

  static AccountException usernameTaken() {
    return new AccountException("USERNAME_TAKEN", null, "Username is already in use");
  }

  static AccountException passwordInvalid() {
    return new AccountException("PASSWORD_INVALID", "password", "Invalid password");
  }

  static AccountException validationFailed(String field) {
    return new AccountException("VALIDATION_FAILED", field, "Invalid " + field);
  }

  String code() {
    return code;
  }

  String field() {
    return field;
  }
}
