package com.matchmap.api.geo;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
class CityPinRepository {

  private final JdbcTemplate jdbcTemplate;

  CityPinRepository(JdbcTemplate jdbcTemplate) {
    this.jdbcTemplate = jdbcTemplate;
  }

  Boolean cityActive(UUID cityId) {
    List<Boolean> rows =
        jdbcTemplate.query(
            "SELECT active FROM city WHERE id = ?",
            (rs, rowNum) -> rs.getBoolean("active"),
            cityId);
    return rows.isEmpty() ? null : rows.get(0);
  }

  City findCity(UUID cityId) {
    return jdbcTemplate.queryForObject(
        "SELECT c.id, c.name, c.latitude, c.longitude, co.code FROM city c"
            + " JOIN country co ON co.id = c.country_id WHERE c.id = ?",
        (rs, rowNum) ->
            new City(
                rs.getObject("id", UUID.class),
                rs.getString("name"),
                rs.getBigDecimal("latitude"),
                rs.getBigDecimal("longitude"),
                rs.getString("code")),
        cityId);
  }

  void upsert(
      UUID userId, UUID cityId, PinStatus status, LocalDate startDate, LocalDate endDate) {
    jdbcTemplate.update(
        "INSERT INTO user_city_pin (user_id, city_id, status, start_date, end_date,"
            + " created_at, updated_at) VALUES (?, ?, ?, ?, ?, now(), now())"
            + " ON CONFLICT (user_id, city_id) DO UPDATE SET status = EXCLUDED.status,"
            + " start_date = EXCLUDED.start_date, end_date = EXCLUDED.end_date,"
            + " updated_at = now()",
        userId,
        cityId,
        status.name(),
        startDate,
        endDate);
  }

  void delete(UUID userId, UUID cityId) {
    jdbcTemplate.update(
        "DELETE FROM user_city_pin WHERE user_id = ? AND city_id = ?", userId, cityId);
  }

  PinStatus statusInCountry(UUID userId, String countryCode) {
    List<String> rows =
        jdbcTemplate.query(
            "SELECT p.status FROM user_city_pin p"
                + " JOIN city c ON c.id = p.city_id JOIN country co ON co.id = c.country_id"
                + " WHERE p.user_id = ? AND co.code = ?"
                + " ORDER BY CASE p.status WHEN 'LIVED' THEN 1 WHEN 'VISITED' THEN 2 ELSE 3 END"
                + " LIMIT 1",
            (rs, rowNum) -> rs.getString("status"),
            userId,
            countryCode);
    return rows.isEmpty() ? null : PinStatus.valueOf(rows.get(0));
  }

  List<City> visitedCitiesIn(UUID userId, String countryCode) {
    return jdbcTemplate.query(
        "SELECT c.id, c.name, c.latitude, c.longitude, co.code FROM user_city_pin p"
            + " JOIN city c ON c.id = p.city_id JOIN country co ON co.id = c.country_id"
            + " WHERE p.user_id = ? AND co.code = ? AND p.status IN ('VISITED', 'LIVED')"
            + " ORDER BY c.name",
        (rs, rowNum) ->
            new City(
                rs.getObject("id", UUID.class),
                rs.getString("name"),
                rs.getBigDecimal("latitude"),
                rs.getBigDecimal("longitude"),
                rs.getString("code")),
        userId,
        countryCode);
  }

  List<CityPin> findByUser(UUID userId) {
    return jdbcTemplate.query(
        "SELECT p.status, p.start_date, p.end_date, c.id, c.name, c.latitude, c.longitude, co.code"
            + " FROM user_city_pin p JOIN city c ON c.id = p.city_id"
            + " JOIN country co ON co.id = c.country_id"
            + " WHERE p.user_id = ? ORDER BY c.name",
        (rs, rowNum) ->
            new CityPin(
                new City(
                    rs.getObject("id", UUID.class),
                    rs.getString("name"),
                    rs.getBigDecimal("latitude"),
                    rs.getBigDecimal("longitude"),
                    rs.getString("code")),
                PinStatus.valueOf(rs.getString("status")),
                dateOrNull(rs.getObject("start_date", LocalDate.class)),
                dateOrNull(rs.getObject("end_date", LocalDate.class))),
        userId);
  }

  static String dateOrNull(LocalDate date) {
    return date == null ? null : date.toString();
  }
}
