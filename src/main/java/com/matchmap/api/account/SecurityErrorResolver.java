package com.matchmap.api.account;

import graphql.GraphQLError;
import graphql.GraphqlErrorBuilder;
import graphql.schema.DataFetchingEnvironment;
import java.util.Map;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.graphql.execution.DataFetcherExceptionResolverAdapter;
import org.springframework.graphql.execution.ErrorType;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Component;

@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
class SecurityErrorResolver extends DataFetcherExceptionResolverAdapter {

  @Override
  protected GraphQLError resolveToSingleError(Throwable ex, DataFetchingEnvironment env) {
    if (!(ex instanceof AccessDeniedException)) {
      return null;
    }
    return GraphqlErrorBuilder.newError(env)
        .errorType(ErrorType.FORBIDDEN)
        .message("Forbidden")
        .extensions(Map.of("code", "FORBIDDEN"))
        .build();
  }
}
