package com.matchmap.api.geo;

import static org.assertj.core.api.Assertions.assertThat;

import java.lang.reflect.Method;
import java.util.Arrays;
import org.junit.jupiter.api.Test;

class GeoGraphqlControllerTest {

  @Test
  void singleCityPinMutationIsNotOnTheController() {
    assertThat(Arrays.stream(GeoGraphqlController.class.getDeclaredMethods()).map(Method::getName))
        .doesNotContain("setCityPin");
  }
}
