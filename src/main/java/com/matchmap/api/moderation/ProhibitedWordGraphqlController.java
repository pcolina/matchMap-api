package com.matchmap.api.moderation;

import com.matchmap.api.account.RequiresAdministration;
import java.util.List;
import java.util.UUID;
import org.springframework.graphql.data.method.annotation.Argument;
import org.springframework.graphql.data.method.annotation.MutationMapping;
import org.springframework.graphql.data.method.annotation.QueryMapping;
import org.springframework.stereotype.Controller;

@Controller
class ProhibitedWordGraphqlController {

  private final ProhibitedWordAdminService admin;

  ProhibitedWordGraphqlController(ProhibitedWordAdminService admin) {
    this.admin = admin;
  }

  @QueryMapping
  @RequiresAdministration
  List<ProhibitedWord> prohibitedWords() {
    return admin.list();
  }

  @MutationMapping
  @RequiresAdministration
  ProhibitedWord createProhibitedWord(
      @Argument String word, @Argument String category, @Argument String language) {
    return admin.create(word, category, language);
  }

  @MutationMapping
  @RequiresAdministration
  ProhibitedWord updateProhibitedWord(
      @Argument String id,
      @Argument String word,
      @Argument String category,
      @Argument String language,
      @Argument boolean active) {
    return admin.update(parseId(id), word, category, language, active);
  }

  @MutationMapping
  @RequiresAdministration
  boolean deleteProhibitedWord(@Argument String id) {
    return admin.delete(parseId(id));
  }

  private static UUID parseId(String value) {
    try {
      return UUID.fromString(value);
    } catch (IllegalArgumentException e) {
      throw ModerationException.invalid("id", "Invalid id");
    }
  }
}
