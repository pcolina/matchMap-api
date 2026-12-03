package com.matchmap.api.geo;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.format.ResolverStyle;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
class CityPinService {

  private static final DateTimeFormatter ISO_DATE =
      DateTimeFormatter.ofPattern("uuuu-MM-dd").withResolverStyle(ResolverStyle.STRICT);

  private final CityPinRepository pins;

  CityPinService(CityPinRepository pins) {
    this.pins = pins;
  }

  CityPin setPin(UUID userId, UUID cityId, PinStatus status) {
    Boolean active = pins.cityActive(cityId);
    if (active == null) {
      throw GeoException.cityNotFound();
    }
    if (!active) {
      throw GeoException.cityRetired();
    }
    pins.upsert(userId, cityId, status, null, null);
    return new CityPin(pins.findCity(cityId), status, null, null);
  }

  @Transactional
  List<CityPin> setPins(UUID userId, List<CityPinRequest> items) {
    if (items.isEmpty()) {
      throw GeoException.invalid("pins", "Pin list is empty");
    }
    List<UUID> cityIds = checkCityIds(items);
    for (int index = 0; index < items.size(); index++) {
      Boolean active = pins.cityActive(cityIds.get(index));
      if (active == null) {
        throw GeoException.cityNotFound(index);
      }
      if (!active) {
        throw GeoException.cityRetired(index);
      }
    }
    List<ValidPin> valid = new ArrayList<>();
    for (int index = 0; index < items.size(); index++) {
      valid.add(checkDates(index, items.get(index), cityIds.get(index)));
    }
    List<CityPin> stored = new ArrayList<>();
    for (ValidPin pin : valid) {
      pins.upsert(userId, pin.cityId(), pin.status(), pin.startDate(), pin.endDate());
      stored.add(
          new CityPin(
              pins.findCity(pin.cityId()),
              pin.status(),
              CityPinRepository.dateOrNull(pin.startDate()),
              CityPinRepository.dateOrNull(pin.endDate())));
    }
    return stored;
  }

  private static List<UUID> checkCityIds(List<CityPinRequest> items) {
    List<UUID> cityIds = new ArrayList<>();
    Set<UUID> seen = new HashSet<>();
    for (int index = 0; index < items.size(); index++) {
      UUID cityId = parseCityId(index, items.get(index).cityId());
      if (!seen.add(cityId)) {
        throw GeoException.duplicateCity(index);
      }
      cityIds.add(cityId);
    }
    return cityIds;
  }

  private static UUID parseCityId(int index, String value) {
    try {
      return UUID.fromString(value);
    } catch (IllegalArgumentException e) {
      throw GeoException.invalidCityId(index);
    }
  }

  private static ValidPin checkDates(int index, CityPinRequest item, UUID cityId) {
    LocalDate startDate = parseDate(index, "startDate", item.startDate());
    LocalDate endDate = parseDate(index, "endDate", item.endDate());
    if (item.status() == PinStatus.WANT_TO_GO) {
      if (startDate != null) {
        throw GeoException.invalidItem(index, "startDate", "A wanted city has no dates");
      }
      if (endDate != null) {
        throw GeoException.invalidItem(index, "endDate", "A wanted city has no dates");
      }
    }
    if (startDate != null && endDate != null && endDate.isBefore(startDate)) {
      throw GeoException.invalidItem(index, "endDate", "End date is before start date");
    }
    return new ValidPin(cityId, item.status(), startDate, endDate);
  }

  private static LocalDate parseDate(int index, String field, String value) {
    if (value == null) {
      return null;
    }
    try {
      return LocalDate.parse(value, ISO_DATE);
    } catch (DateTimeParseException e) {
      throw GeoException.invalidItem(index, field, "Invalid date, use YYYY-MM-DD");
    }
  }

  private record ValidPin(UUID cityId, PinStatus status, LocalDate startDate, LocalDate endDate) {}

  boolean removePin(UUID userId, UUID cityId) {
    pins.delete(userId, cityId);
    return true;
  }

  List<CityPin> pinsOf(UUID userId) {
    return pins.findByUser(userId);
  }

  PinStatus statusInCountry(UUID userId, String countryCode) {
    return pins.statusInCountry(userId, countryCode);
  }

  List<City> visitedCitiesIn(UUID userId, String countryCode) {
    return pins.visitedCitiesIn(userId, countryCode);
  }
}
