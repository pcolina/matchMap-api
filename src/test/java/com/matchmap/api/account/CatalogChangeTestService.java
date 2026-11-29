package com.matchmap.api.account;

import org.springframework.stereotype.Service;

@Service
class CatalogChangeTestService {

  @RequiresAdministration
  String change() {
    return "ok";
  }
}
