package com.matchmap.api.auth;

import com.matchmap.api.account.AccountDeactivated;
import com.matchmap.api.account.PasswordChanged;
import com.matchmap.api.account.UserAccount;
import com.matchmap.api.account.UserStatus;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.HexFormat;
import java.util.UUID;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
class RefreshTokenService {

  private static final SecureRandom RANDOM = new SecureRandom();

  private final RefreshTokenRepository refreshTokens;
  private final Duration ttl;

  RefreshTokenService(RefreshTokenRepository refreshTokens, AuthProperties properties) {
    this.refreshTokens = refreshTokens;
    this.ttl = properties.refreshTokenTtl();
  }

  @EventListener
  @Transactional
  void revokeAccountTokens(AccountDeactivated event) {
    var now = Instant.now();
    refreshTokens.findByAccountId(event.accountId()).forEach(token -> token.revoke(now));
  }

  @EventListener
  @Transactional
  void revokeAllOnPasswordChange(PasswordChanged event) {
    var now = Instant.now();
    refreshTokens.findByAccountId(event.accountId()).forEach(token -> token.revoke(now));
  }

  @Transactional
  String issue(UserAccount account, UUID sessionId) {
    var bytes = new byte[32];
    RANDOM.nextBytes(bytes);
    var token = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    var now = Instant.now();
    refreshTokens.save(
        new RefreshToken(UUID.randomUUID(), account, sessionId, hash(token), now, now.plus(ttl)));
    return token;
  }

  @Transactional(noRollbackFor = AuthException.class)
  Rotation rotate(String presented) {
    var now = Instant.now();
    var current =
        refreshTokens
            .findByTokenHash(hash(presented))
            .orElseThrow(AuthException::invalidRefreshToken);
    if (current.isUsedOrRevoked()) {
      refreshTokens.findBySessionId(current.getSessionId()).forEach(token -> token.revoke(now));
      throw AuthException.invalidRefreshToken();
    }
    if (!current.getExpiresAt().isAfter(now)) {
      throw AuthException.invalidRefreshToken();
    }
    if (current.getAccount().getStatus() == UserStatus.INACTIVE) {
      throw AuthException.invalidRefreshToken();
    }
    current.markUsed(now);
    var account = current.getAccount();
    return new Rotation(account, issue(account, current.getSessionId()));
  }

  @Transactional
  void logout(String presented) {
    var now = Instant.now();
    refreshTokens
        .findByTokenHash(hash(presented))
        .ifPresent(
            token ->
                refreshTokens.findBySessionId(token.getSessionId()).forEach(t -> t.revoke(now)));
  }

  private static String hash(String token) {
    try {
      return HexFormat.of()
          .formatHex(MessageDigest.getInstance("SHA-256").digest(token.getBytes()));
    } catch (NoSuchAlgorithmException e) {
      throw new IllegalStateException(e);
    }
  }

  record Rotation(UserAccount account, String refreshToken) {}
}
