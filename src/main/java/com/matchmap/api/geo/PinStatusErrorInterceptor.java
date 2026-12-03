package com.matchmap.api.geo;

import graphql.GraphQLError;
import graphql.GraphqlErrorBuilder;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.springframework.graphql.server.WebGraphQlInterceptor;
import org.springframework.graphql.server.WebGraphQlRequest;
import org.springframework.graphql.server.WebGraphQlResponse;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;

@Component
class PinStatusErrorInterceptor implements WebGraphQlInterceptor {

  private static final Pattern INVALID_STATUS =
      Pattern.compile("argument 'pins\\[(\\d+)]\\.status'");

  @Override
  public Mono<WebGraphQlResponse> intercept(WebGraphQlRequest request, Chain chain) {
    return chain
        .next(request)
        .map(
            response ->
                response.transform(
                    builder ->
                        builder.errors(
                            withStatusField(response.getExecutionResult().getErrors()))));
  }

  private static List<GraphQLError> withStatusField(List<GraphQLError> errors) {
    return errors.stream().map(PinStatusErrorInterceptor::withStatusField).toList();
  }

  private static GraphQLError withStatusField(GraphQLError error) {
    if (error.getMessage() == null) {
      return error;
    }
    Matcher matcher = INVALID_STATUS.matcher(error.getMessage());
    if (!matcher.find()) {
      return error;
    }
    Map<String, Object> extensions = new LinkedHashMap<>();
    extensions.put("code", "VALIDATION_FAILED");
    extensions.put("field", "pins[" + matcher.group(1) + "].status");
    return GraphqlErrorBuilder.newError()
        .message(error.getMessage())
        .locations(error.getLocations())
        .errorType(error.getErrorType())
        .extensions(extensions)
        .build();
  }
}
