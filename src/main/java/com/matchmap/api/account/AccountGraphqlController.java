package com.matchmap.api.account;

import java.security.Principal;
import java.util.UUID;
import org.springframework.graphql.data.method.annotation.Argument;
import org.springframework.graphql.data.method.annotation.MutationMapping;
import org.springframework.graphql.data.method.annotation.QueryMapping;
import org.springframework.graphql.data.method.annotation.SchemaMapping;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;

@Controller
class AccountGraphqlController {

  private final RegistrationService registrationService;
  private final UserAccountRepository accounts;
  private final FirstVisitService firstVisitService;
  private final AccountPageService accountPageService;
  private final UserAdministrationService userAdministration;
  private final PasswordChangeService passwordChange;
  private final PasswordResetService passwordReset;

  AccountGraphqlController(
      RegistrationService registrationService,
      UserAccountRepository accounts,
      FirstVisitService firstVisitService,
      AccountPageService accountPageService,
      UserAdministrationService userAdministration,
      PasswordChangeService passwordChange,
      PasswordResetService passwordReset) {
    this.registrationService = registrationService;
    this.accounts = accounts;
    this.firstVisitService = firstVisitService;
    this.accountPageService = accountPageService;
    this.userAdministration = userAdministration;
    this.passwordChange = passwordChange;
    this.passwordReset = passwordReset;
  }

  @QueryMapping
  @RequiresUserAdministration
  AccountPage users(@Argument int page, @Argument int pageSize) {
    return accountPageService.list(page, pageSize);
  }

  @MutationMapping
  @RequiresUserAdministration
  CreatedUser createUser(@Argument CreateUserInput input) {
    return userAdministration.create(input);
  }

  @MutationMapping
  @RequiresUserAdministration
  UserAccount updateUser(
      @Argument String id, @Argument UpdateUserInput input, Principal principal) {
    return userAdministration.update(id, input, UUID.fromString(principal.getName()));
  }

  @MutationMapping
  @RequiresUserAdministration
  PasswordReset resetUserPassword(@Argument String id, Principal principal) {
    return userAdministration.resetPassword(id, UUID.fromString(principal.getName()));
  }

  @MutationMapping
  @PreAuthorize("@accessRules.signedIn(authentication)")
  UserAccount changePassword(@Argument ChangePasswordInput input, Principal principal) {
    return passwordChange.change(UUID.fromString(principal.getName()), input);
  }

  @MutationMapping
  @PreAuthorize("permitAll()")
  boolean completePasswordReset(@Argument CompletePasswordResetInput input) {
    return passwordReset.complete(input);
  }

  @MutationMapping
  @PreAuthorize("permitAll()")
  UserAccount register(@Argument RegisterInput input) {
    return registrationService.register(input);
  }

  @QueryMapping
  @PreAuthorize("@accessRules.signedIn(authentication)")
  public UserAccount me(Principal principal) {
    return accounts.findById(UUID.fromString(principal.getName())).orElseThrow();
  }

  @MutationMapping
  @PreAuthorize("@accessRules.user(authentication)")
  UserAccount completeFirstVisit(Principal principal) {
    return firstVisitService.complete(UUID.fromString(principal.getName()));
  }

  @SchemaMapping(typeName = "User", field = "isFirstVisit")
  boolean isFirstVisit(UserAccount account) {
    return account.isFirstVisit();
  }
}
