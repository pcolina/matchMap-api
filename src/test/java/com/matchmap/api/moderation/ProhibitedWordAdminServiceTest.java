package com.matchmap.api.moderation;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DuplicateKeyException;

class ProhibitedWordAdminServiceTest {

  @Test
  @DisplayName("A unique violation during an edit is reported as a duplicate word")
  void uniqueViolationOnUpdateIsReportedAsDuplicateWord() {
    var words = mock(ProhibitedWordRepository.class);
    var cache = mock(WordCache.class);
    var id = UUID.randomUUID();
    when(words.exists(id)).thenReturn(true);
    when(words.existsOther(anyString(), anyString(), any())).thenReturn(false);
    doThrow(new DuplicateKeyException("uk_prohibited_word_normalized_category"))
        .when(words)
        .update(any(), anyString(), anyString(), anyString(), anyString(), anyBoolean());
    var service = new ProhibitedWordAdminService(words, cache);

    assertThatThrownBy(() -> service.update(id, "Example", "HATE", "en", true))
        .isInstanceOfSatisfying(
            ModerationException.class,
            e -> {
              assertThat(e.code()).isEqualTo("DUPLICATE_WORD");
              assertThat(e.getMessage()).doesNotContain("Example");
            });
    verify(cache, never()).reload();
  }
}
