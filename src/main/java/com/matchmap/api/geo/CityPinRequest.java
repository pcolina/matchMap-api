package com.matchmap.api.geo;

record CityPinRequest(String cityId, PinStatus status, String startDate, String endDate) {}
