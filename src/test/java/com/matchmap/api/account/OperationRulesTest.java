package com.matchmap.api.account;

import static org.assertj.core.api.Assertions.assertThat;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.ClassPathScanningCandidateComponentProvider;
import org.springframework.core.annotation.AnnotatedElementUtils;
import org.springframework.core.type.filter.AnnotationTypeFilter;
import org.springframework.graphql.data.method.annotation.MutationMapping;
import org.springframework.graphql.data.method.annotation.QueryMapping;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;

class OperationRulesTest {

  @Test
  void everyGraphqlOperationDeclaresARoleRule() throws ClassNotFoundException {
    List<String> withoutRule = new ArrayList<>();
    var operations = 0;
    for (var controller : controllers()) {
      for (Method method : controller.getDeclaredMethods()) {
        if (!method.isAnnotationPresent(QueryMapping.class)
            && !method.isAnnotationPresent(MutationMapping.class)) {
          continue;
        }
        operations++;
        if (!AnnotatedElementUtils.hasAnnotation(method, PreAuthorize.class)) {
          withoutRule.add(controller.getSimpleName() + "." + method.getName());
        }
      }
    }

    assertThat(operations).isGreaterThan(10);
    assertThat(withoutRule).isEmpty();
  }

  private static List<Class<?>> controllers() throws ClassNotFoundException {
    var scanner = new ClassPathScanningCandidateComponentProvider(false);
    scanner.addIncludeFilter(new AnnotationTypeFilter(Controller.class));
    List<Class<?>> classes = new ArrayList<>();
    for (var candidate : scanner.findCandidateComponents("com.matchmap.api")) {
      classes.add(Class.forName(candidate.getBeanClassName()));
    }
    return classes;
  }
}
