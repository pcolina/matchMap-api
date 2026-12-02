# Spec Delta

## MODIFIED Requirements

### Requirement: Country and city catalog is stored in the database

The system SHALL store countries and cities in the database. Each country SHALL have an identifier, an ISO 3166-1 alpha-2 code that is unique, and a name in the source language. Each city SHALL have an identifier, a name in the source language, exactly one country it belongs to, and a latitude and a longitude in decimal degrees (WGS 84). The position of a city, its latitude and longitude each rounded to 4 decimal places, SHALL be unique in the catalog.

#### Scenario: Catalog data is read from the database
- **WHEN** a client asks for a country that is stored in the database
- **THEN** the response is built from the stored row, with no call to any external service

#### Scenario: Every city belongs to a country
- **WHEN** a row is inserted into the city table with no country identifier
- **THEN** the database rejects the row

#### Scenario: Country codes are unique
- **WHEN** a country is inserted with a code that already exists
- **THEN** the database rejects the row

#### Scenario: Country codes are two uppercase letters
- **WHEN** a country is inserted with the code `es` or `SPAIN`
- **THEN** the database rejects the row

#### Scenario: City key is unique
- **WHEN** a city is inserted with a city key that another city already has
- **THEN** the database rejects the row

#### Scenario: City position is unique at 4 decimal places
- **WHEN** a city is inserted with a latitude and longitude that, rounded to 4 decimal places, equal those of a city already stored
- **THEN** the database rejects the row

#### Scenario: Positions that differ at the 5th decimal are the same position
- **WHEN** a city is inserted with latitude `40.41684` and longitude `-3.70384` and a city already stored has latitude `40.4168` and longitude `-3.7038`
- **THEN** the database rejects the row

#### Scenario: City without latitude is rejected
- **WHEN** a row is inserted into the city table with no latitude
- **THEN** the database rejects the row

#### Scenario: Latitude outside the range is rejected
- **WHEN** a city is inserted with latitude `91`
- **THEN** the database rejects the row

#### Scenario: Longitude outside the range is rejected
- **WHEN** a city is inserted with longitude `181`
- **THEN** the database rejects the row

### Requirement: Catalog is loaded once, not at request time

The system SHALL load the catalog through a one-time import or a migration, not on each request. The import SHALL be repeatable without creating duplicate countries or cities. Each city SHALL be matched across imports by its position: a row whose latitude and longitude, each rounded to 4 decimal places, equal those of a stored city updates that city, and a row with any other position creates a new city. The import SHALL NOT use the city key to match cities. The administrator decides which cities the data set includes.

#### Scenario: Invalid row rejects the whole file
- **WHEN** an import file contains a row that breaks a stored rule, such as a country code in lowercase
- **THEN** the import writes nothing from that file
- **AND** the import reports the line number and the reason of each invalid row

#### Scenario: Row with a known position updates the stored city
- **WHEN** an import row has latitude `40.41683` and longitude `-3.70379` and the stored city Madrid has latitude `40.4168` and longitude `-3.7038`
- **THEN** the import updates Madrid and creates no new city

#### Scenario: Row with a new position creates a city
- **WHEN** an import row has a position that matches no stored city
- **THEN** the import creates one new city with that row's data

#### Scenario: Two rows with the same position in one file reject the file
- **WHEN** an import file contains two rows whose positions round to the same 4-decimal position
- **THEN** the import writes nothing from that file
- **AND** the import reports the line number of the second row and the reason

#### Scenario: Re-running the import creates no duplicates
- **WHEN** the catalog import runs twice on the same database
- **THEN** the number of countries and cities is the same after the second run as after the first

#### Scenario: Requests do not read the data set
- **WHEN** a client sends a GraphQL query for countries after the import has run
- **THEN** the response contains the catalog data stored in the database
