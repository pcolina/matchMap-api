ALTER TABLE user_city_pin ADD COLUMN start_date date NULL;

ALTER TABLE user_city_pin ADD COLUMN end_date date NULL;

ALTER TABLE user_city_pin ADD CONSTRAINT ck_user_city_pin_wanted_no_dates
    CHECK (status <> 'WANT_TO_GO' OR (start_date IS NULL AND end_date IS NULL));

ALTER TABLE user_city_pin ADD CONSTRAINT ck_user_city_pin_dates_order
    CHECK (start_date IS NULL OR end_date IS NULL OR end_date >= start_date);
