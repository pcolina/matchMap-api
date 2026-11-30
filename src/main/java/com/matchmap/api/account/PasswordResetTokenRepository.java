package com.matchmap.api.account;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

interface PasswordResetTokenRepository extends JpaRepository<PasswordResetToken, UUID> {

  List<PasswordResetToken> findByAccountIdAndUsedAtIsNull(UUID accountId);

  Optional<PasswordResetToken> findByTokenHash(String tokenHash);
}
