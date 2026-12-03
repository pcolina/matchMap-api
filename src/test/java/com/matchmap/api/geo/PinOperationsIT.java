package com.matchmap.api.geo;

import static com.matchmap.api.support.GraphqlRequests.uniqueSuffix;
import static org.assertj.core.api.Assertions.assertThat;

import com.matchmap.api.TestcontainersConfiguration;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.test.web.servlet.assertj.MvcTestResult;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

@Import(TestcontainersConfiguration.class)
@SpringBootTest
@AutoConfigureMockMvc
class PinOperationsIT {

  private static final String PASSWORD = "Correcthorse1!";
  private static final JsonMapper JSON = JsonMapper.builder().build();
  private static final String MADRID = "00000000-0000-0000-0000-000000000801";
  private static final String GRANADA = "00000000-0000-0000-0000-000000000802";
  private static final String RETIRED = "00000000-0000-0000-0000-000000000803";
  private static final String UNKNOWN = "00000000-0000-0000-0000-000000000999";
  private static final String SET_PIN =
      "mutation($cityId: ID!, $status: PinStatus!) { setCityPin(cityId: $cityId, status: $status)"
          + " { status city { name } } }";
  private static final String SEVILLA = "00000000-0000-0000-0000-000000000804";
  private static final String SET_PINS =
      "mutation($pins: [CityPinInput!]!) { setCityPins(pins: $pins) { status startDate endDate"
          + " city { name } } }";
  private static final String REMOVE_PIN =
      "mutation($cityId: ID!) { removeCityPin(cityId: $cityId) }";
  private static final String CITY_PINS = "{ cityPins { status city { name } } }";
  private static final String CITY_PINS_WITH_DATES =
      "{ cityPins { status startDate endDate city { name } } }";

  @Autowired MockMvcTester mockMvc;

  @Autowired JdbcTemplate jdbcTemplate;

  @BeforeEach
  void loadCatalog() {
    jdbcTemplate.update("DELETE FROM user_city_pin");
    jdbcTemplate.update("DELETE FROM city");
    jdbcTemplate.update("DELETE FROM country_name");
    jdbcTemplate.update("DELETE FROM country");
    jdbcTemplate.update(
        "INSERT INTO country (id, code, name) VALUES"
            + " ('00000000-0000-0000-0000-000000000800', 'ES', 'Spain')");
    jdbcTemplate.update(
        "INSERT INTO city (id, city_key, country_id, name, latitude, longitude) VALUES"
            + " ('"
            + MADRID
            + "', 'es-madrid', '00000000-0000-0000-0000-000000000800',"
            + " 'Madrid', 40.416800, -3.703800),"
            + " ('"
            + GRANADA
            + "', 'es-granada', '00000000-0000-0000-0000-000000000800',"
            + " 'Granada', 37.176400, -3.598600),"
            + " ('"
            + SEVILLA
            + "', 'es-sevilla', '00000000-0000-0000-0000-000000000800',"
            + " 'Sevilla', 37.389100, -5.984500)");
    jdbcTemplate.update(
        "INSERT INTO city (id, city_key, country_id, name, latitude, longitude, active) VALUES"
            + " ('"
            + RETIRED
            + "', 'es-old', '00000000-0000-0000-0000-000000000800',"
            + " 'Old Town', 40.000000, -3.000000, false)");
  }

  @Test
  @DisplayName("Pin a city as visited")
  void pinningACityAsVisitedStoresOneVisitedPin() throws Exception {
    String token = newUser();

    var response = graphql(SET_PIN, Map.of("cityId", MADRID, "status", "VISITED"), token);

    assertThat(response).bodyJson().doesNotHavePath("$.errors");
    assertThat(data(response).at("/setCityPin/status").asString()).isEqualTo("VISITED");
    assertThat(pinCount(MADRID)).isEqualTo(1);
    assertThat(pinStatus(MADRID)).isEqualTo("VISITED");
  }

  @Test
  @DisplayName("Pinning again replaces the status")
  void pinningAgainReplacesTheStatusAndKeepsOneRow() throws Exception {
    String token = newUser();
    graphql(SET_PIN, Map.of("cityId", MADRID, "status", "WANT_TO_GO"), token);

    graphql(SET_PIN, Map.of("cityId", MADRID, "status", "LIVED"), token);

    assertThat(pinCount(MADRID)).isEqualTo(1);
    assertThat(pinStatus(MADRID)).isEqualTo("LIVED");
  }

  @Test
  @DisplayName("Pins are not shared between users")
  void pinsAreNotSharedBetweenUsers() throws Exception {
    String ana = newUser();
    String bob = newUser();
    graphql(SET_PIN, Map.of("cityId", MADRID, "status", "VISITED"), ana);

    var response = graphql(CITY_PINS, null, bob);

    assertThat(data(response).at("/cityPins").size()).isZero();
  }

  @Test
  @DisplayName("Pin without a token is rejected")
  void pinWithoutATokenIsRejectedAsUnauthorized() throws Exception {
    var response = graphql(SET_PIN, Map.of("cityId", MADRID, "status", "VISITED"), null);

    assertThat(response)
        .bodyJson()
        .extractingPath("$.errors[0].extensions.classification")
        .isEqualTo("UNAUTHORIZED");
    assertThat(pinCount(MADRID)).isZero();
  }

  @Test
  @DisplayName("Pin of a city that does not exist is rejected")
  void pinOfACityThatDoesNotExistIsRejected() throws Exception {
    String token = newUser();

    var response = graphql(SET_PIN, Map.of("cityId", UNKNOWN, "status", "VISITED"), token);

    assertThat(response)
        .bodyJson()
        .extractingPath("$.errors[0].extensions.code")
        .isEqualTo("VALIDATION_FAILED");
    assertThat(response)
        .bodyJson()
        .extractingPath("$.errors[0].extensions.field")
        .isEqualTo("cityId");
    assertThat(pinCount(UNKNOWN)).isZero();
  }

  @Test
  @DisplayName("Unknown status is rejected")
  void unknownStatusIsRejectedAndNothingIsStored() throws Exception {
    String token = newUser();

    var response =
        graphql(
            "mutation { setCityPin(cityId: \"" + MADRID + "\", status: PREMIUM) { status } }",
            null,
            token);

    assertThat(response).bodyJson().hasPath("$.errors");
    assertThat(pinCount(MADRID)).isZero();
  }

  @Test
  @DisplayName("Remove an existing pin")
  void removingAnExistingPinDeletesIt() throws Exception {
    String token = newUser();
    graphql(SET_PIN, Map.of("cityId", MADRID, "status", "VISITED"), token);

    var response = graphql(REMOVE_PIN, Map.of("cityId", MADRID), token);

    assertThat(data(response).at("/removeCityPin").asBoolean()).isTrue();
    assertThat(pinCount(MADRID)).isZero();
  }

  @Test
  @DisplayName("Remove a city without a pin")
  void removingACityWithoutAPinLeavesThePinsUnchanged() throws Exception {
    String token = newUser();
    graphql(SET_PIN, Map.of("cityId", MADRID, "status", "VISITED"), token);

    graphql(REMOVE_PIN, Map.of("cityId", GRANADA), token);

    assertThat(pinCount(MADRID)).isEqualTo(1);
    assertThat(pinCount(GRANADA)).isZero();
  }

  @Test
  @DisplayName("Retired city rejects new pins")
  void pinOfARetiredCityIsRejectedAndWritesNothing() throws Exception {
    String token = newUser();

    var response = graphql(SET_PIN, Map.of("cityId", RETIRED, "status", "VISITED"), token);

    assertThat(response).bodyJson().hasPath("$.errors");
    assertThat(pinCount(RETIRED)).isZero();
  }

  @Test
  @DisplayName("Read own pins")
  void cityPinsReturnsOwnPinsWithTheirStatuses() throws Exception {
    String token = newUser();
    graphql(SET_PIN, Map.of("cityId", MADRID, "status", "VISITED"), token);
    graphql(SET_PIN, Map.of("cityId", GRANADA, "status", "WANT_TO_GO"), token);

    var response = graphql(CITY_PINS, null, token);

    assertThat(data(response).at("/cityPins").size()).isEqualTo(2);
  }

  @Test
  @DisplayName("No pins for a new user")
  void newUserReadsAnEmptyList() throws Exception {
    String token = newUser();

    var response = graphql(CITY_PINS, null, token);

    assertThat(data(response).at("/cityPins").size()).isZero();
  }

  @Test
  @DisplayName("Pins are not readable without a token")
  void cityPinsWithoutATokenIsRejectedAsUnauthorized() throws Exception {
    var response = graphql(CITY_PINS, null, null);

    assertThat(response)
        .bodyJson()
        .extractingPath("$.errors[0].extensions.classification")
        .isEqualTo("UNAUTHORIZED");
  }

  @Test
  @DisplayName("Several cities in one call keep their own status")
  void severalCitiesInOneCallKeepTheirOwnStatus() throws Exception {
    String token = newUser();

    var response =
        graphql(
            SET_PINS,
            Map.of(
                "pins",
                List.of(
                    pin(MADRID, "VISITED"), pin(GRANADA, "LIVED"), pin(SEVILLA, "WANT_TO_GO"))),
            token);

    assertThat(response).bodyJson().doesNotHavePath("$.errors");
    assertThat(pinStatus(MADRID)).isEqualTo("VISITED");
    assertThat(pinStatus(GRANADA)).isEqualTo("LIVED");
    assertThat(pinStatus(SEVILLA)).isEqualTo("WANT_TO_GO");
  }

  @Test
  @DisplayName("One invalid item rejects the whole list")
  void oneInvalidItemRejectsTheWholeList() throws Exception {
    String token = newUser();

    var response =
        graphql(
            SET_PINS,
            Map.of(
                "pins",
                List.of(
                    pin(MADRID, "VISITED"), pin(GRANADA, "VISITED"), pin(RETIRED, "VISITED"))),
            token);

    assertThat(response)
        .bodyJson()
        .extractingPath("$.errors[0].extensions.field")
        .isEqualTo("pins[2].cityId");
    assertThat(totalPinCount()).isZero();
  }

  @Test
  @DisplayName("Empty list is rejected")
  void emptyListIsRejected() throws Exception {
    String token = newUser();

    var response = graphql(SET_PINS, Map.of("pins", List.of()), token);

    assertThat(response)
        .bodyJson()
        .extractingPath("$.errors[0].extensions.field")
        .isEqualTo("pins");
    assertThat(totalPinCount()).isZero();
  }

  @Test
  @DisplayName("Repeated city in one list is rejected")
  void repeatedCityInOneListIsRejected() throws Exception {
    String token = newUser();

    var response =
        graphql(
            SET_PINS,
            Map.of(
                "pins",
                List.of(
                    pin(MADRID, "VISITED"), pin(GRANADA, "VISITED"), pin(MADRID, "LIVED"))),
            token);

    assertThat(response)
        .bodyJson()
        .extractingPath("$.errors[0].extensions.field")
        .isEqualTo("pins[2].cityId");
    assertThat(totalPinCount()).isZero();
  }

  @Test
  @DisplayName("Pin of a city that does not exist in a list is rejected")
  void pinOfACityThatDoesNotExistInAListIsRejected() throws Exception {
    String token = newUser();

    var response =
        graphql(
            SET_PINS,
            Map.of("pins", List.of(pin(MADRID, "VISITED"), pin(UNKNOWN, "VISITED"))),
            token);

    assertThat(response)
        .bodyJson()
        .extractingPath("$.errors[0].extensions.field")
        .isEqualTo("pins[1].cityId");
    assertThat(totalPinCount()).isZero();
  }

  @Test
  @DisplayName("Large list is accepted")
  void largeListOfDistinctCitiesIsAccepted() throws Exception {
    jdbcTemplate.update(
        "INSERT INTO city (id, city_key, country_id, name, latitude, longitude)"
            + " SELECT gen_random_uuid(), 'bulk-' || g, '00000000-0000-0000-0000-000000000800',"
            + " 'Bulk ' || g, 20 + g * 0.01, 20 + g * 0.01 FROM generate_series(1, 500) g");
    List<String> cityIds =
        jdbcTemplate.queryForList(
            "SELECT id::text FROM city WHERE city_key LIKE 'bulk-%'", String.class);
    String token = newUser();

    var response =
        graphql(
            SET_PINS,
            Map.of("pins", cityIds.stream().map(id -> pin(id, "VISITED")).toList()),
            token);

    assertThat(response).bodyJson().doesNotHavePath("$.errors");
    assertThat(totalPinCount()).isEqualTo(500);
  }

  @Test
  @DisplayName("Visited city with a start and an end date")
  void visitedCityWithStartAndEndDateStoresAndReturnsBoth() throws Exception {
    String token = newUser();

    var response =
        graphql(
            SET_PINS,
            Map.of(
                "pins",
                List.of(datedPin(MADRID, "VISITED", "2026-05-01", "2026-05-10"))),
            token);

    assertThat(response).bodyJson().doesNotHavePath("$.errors");
    assertThat(data(response).at("/setCityPins/0/startDate").asString()).isEqualTo("2026-05-01");
    assertThat(data(response).at("/setCityPins/0/endDate").asString()).isEqualTo("2026-05-10");
    assertThat(jdbcTemplate.queryForObject(
            "SELECT start_date::text FROM user_city_pin WHERE city_id = ?::uuid",
            String.class,
            MADRID))
        .isEqualTo("2026-05-01");
  }

  @Test
  @DisplayName("Lived city with only a start date")
  void livedCityWithOnlyAStartDateHasNoEndDate() throws Exception {
    String token = newUser();

    var response =
        graphql(
            SET_PINS,
            Map.of("pins", List.of(datedPin(GRANADA, "LIVED", "2024-09-01", null))),
            token);

    assertThat(response).bodyJson().doesNotHavePath("$.errors");
    assertThat(data(response).at("/setCityPins/0/startDate").asString()).isEqualTo("2024-09-01");
    assertThat(data(response).at("/setCityPins/0/endDate").isNull()).isTrue();
  }

  @Test
  @DisplayName("Pin without dates returns null dates")
  void pinWithoutDatesReturnsNullDates() throws Exception {
    String token = newUser();

    var response =
        graphql(
            SET_PINS, Map.of("pins", List.of(datedPin(MADRID, "VISITED", null, null))), token);

    assertThat(response).bodyJson().doesNotHavePath("$.errors");
    assertThat(data(response).at("/setCityPins/0/startDate").isNull()).isTrue();
    assertThat(data(response).at("/setCityPins/0/endDate").isNull()).isTrue();
  }

  @Test
  @DisplayName("Wanted city with a date is rejected")
  void wantedCityWithADateIsRejected() throws Exception {
    String token = newUser();

    var response =
        graphql(
            SET_PINS,
            Map.of("pins", List.of(datedPin(MADRID, "WANT_TO_GO", "2026-06-01", null))),
            token);

    assertThat(response)
        .bodyJson()
        .extractingPath("$.errors[0].extensions.field")
        .isEqualTo("pins[0].startDate");
    assertThat(totalPinCount()).isZero();
  }

  @Test
  @DisplayName("End date before start date is rejected")
  void endDateBeforeStartDateIsRejected() throws Exception {
    String token = newUser();

    var response =
        graphql(
            SET_PINS,
            Map.of("pins", List.of(datedPin(MADRID, "VISITED", "2026-05-10", "2026-05-01"))),
            token);

    assertThat(response)
        .bodyJson()
        .extractingPath("$.errors[0].extensions.field")
        .isEqualTo("pins[0].endDate");
    assertThat(totalPinCount()).isZero();
  }

  @Test
  @DisplayName("Date that does not exist is rejected")
  void dateThatDoesNotExistIsRejected() throws Exception {
    String token = newUser();

    var response =
        graphql(
            SET_PINS,
            Map.of("pins", List.of(datedPin(MADRID, "VISITED", "2026-02-30", null))),
            token);

    assertThat(response)
        .bodyJson()
        .extractingPath("$.errors[0].extensions.field")
        .isEqualTo("pins[0].startDate");
    assertThat(totalPinCount()).isZero();
  }

  @Test
  @DisplayName("Date in another format is rejected")
  void dateInAnotherFormatIsRejected() throws Exception {
    String token = newUser();

    var response =
        graphql(
            SET_PINS,
            Map.of("pins", List.of(datedPin(MADRID, "VISITED", "01/05/2026", null))),
            token);

    assertThat(response)
        .bodyJson()
        .extractingPath("$.errors[0].extensions.field")
        .isEqualTo("pins[0].startDate");
    assertThat(totalPinCount()).isZero();
  }

  @Test
  @DisplayName("Pinning again replaces the visit period")
  void pinningAgainReplacesTheVisitPeriod() throws Exception {
    String token = newUser();
    graphql(
        SET_PINS, Map.of("pins", List.of(datedPin(MADRID, "VISITED", "2026-05-01", null))), token);

    var response = graphql(SET_PINS, Map.of("pins", List.of(pin(MADRID, "LIVED"))), token);

    assertThat(response).bodyJson().doesNotHavePath("$.errors");
    assertThat(pinCount(MADRID)).isEqualTo(1);
    assertThat(pinStatus(MADRID)).isEqualTo("LIVED");
    assertThat(
            jdbcTemplate.queryForObject(
                "SELECT count(*) FROM user_city_pin WHERE city_id = ?::uuid"
                    + " AND start_date IS NULL AND end_date IS NULL",
                Integer.class,
                MADRID))
        .isEqualTo(1);
  }

  @Test
  @DisplayName("cityPins returns the stored dates")
  void cityPinsReturnsTheStoredDates() throws Exception {
    String token = newUser();
    graphql(
        SET_PINS,
        Map.of("pins", List.of(datedPin(MADRID, "VISITED", "2026-05-01", "2026-05-10"))),
        token);

    var response = graphql(CITY_PINS_WITH_DATES, null, token);

    assertThat(data(response).at("/cityPins/0/startDate").asString()).isEqualTo("2026-05-01");
    assertThat(data(response).at("/cityPins/0/endDate").asString()).isEqualTo("2026-05-10");
  }

  @Test
  @DisplayName("cityPins returns null dates for a pin stored before the visit period")
  void cityPinsReturnsNullDatesForAPinStoredBeforeTheVisitPeriod() throws Exception {
    String token = newUser();
    String userId =
        jdbcTemplate.queryForObject(
            "SELECT id::text FROM user_account ORDER BY created_at DESC LIMIT 1", String.class);
    jdbcTemplate.update(
        "INSERT INTO user_city_pin (user_id, city_id, status, created_at, updated_at)"
            + " VALUES (?::uuid, ?::uuid, 'VISITED', now(), now())",
        userId,
        MADRID);

    var response = graphql(CITY_PINS_WITH_DATES, null, token);

    assertThat(data(response).at("/cityPins/0/startDate").isNull()).isTrue();
    assertThat(data(response).at("/cityPins/0/endDate").isNull()).isTrue();
  }

  private static Map<String, Object> pin(String cityId, String status) {
    return Map.of("cityId", cityId, "status", status);
  }

  private static Map<String, Object> datedPin(
      String cityId, String status, String startDate, String endDate) {
    Map<String, Object> pin = new HashMap<>();
    pin.put("cityId", cityId);
    pin.put("status", status);
    pin.put("startDate", startDate);
    pin.put("endDate", endDate);
    return pin;
  }

  private int totalPinCount() {
    return jdbcTemplate.queryForObject("SELECT count(*) FROM user_city_pin", Integer.class);
  }

  private String newUser() throws Exception {
    String email = "pin" + uniqueSuffix() + "@example.com";
    graphql(
        "mutation { register(input: { email: \""
            + email
            + "\", password: \""
            + PASSWORD
            + "\" }) { id } }",
        null,
        null);
    var login =
        mockMvc
            .post()
            .uri("/api/auth/login")
            .header("X-Client", "mobile")
            .contentType(MediaType.APPLICATION_JSON)
            .accept(MediaType.APPLICATION_JSON)
            .content(JSON.writeValueAsString(Map.of("email", email, "password", PASSWORD)))
            .exchange();
    return JSON.readTree(login.getResponse().getContentAsString()).get("accessToken").asString();
  }

  private MvcTestResult graphql(String query, Map<String, Object> variables, String token)
      throws Exception {
    Map<String, Object> body =
        variables == null ? Map.of("query", query) : Map.of("query", query, "variables", variables);
    var request =
        mockMvc
            .post()
            .uri("/graphql")
            .contentType(MediaType.APPLICATION_JSON)
            .accept(MediaType.APPLICATION_JSON);
    if (token != null) {
      request = request.header(HttpHeaders.AUTHORIZATION, "Bearer " + token);
    }
    return request.content(JSON.writeValueAsString(body)).exchange();
  }

  private JsonNode data(MvcTestResult response) throws Exception {
    return JSON.readTree(response.getResponse().getContentAsString()).at("/data");
  }

  private int pinCount(String cityId) {
    return jdbcTemplate.queryForObject(
        "SELECT count(*) FROM user_city_pin WHERE city_id = ?::uuid", Integer.class, cityId);
  }

  private String pinStatus(String cityId) {
    return jdbcTemplate.queryForObject(
        "SELECT status FROM user_city_pin WHERE city_id = ?::uuid", String.class, cityId);
  }
}
