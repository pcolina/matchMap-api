ALTER TABLE city ADD COLUMN position_key varchar(40)
    GENERATED ALWAYS AS (round(latitude, 4)::text || ',' || round(longitude, 4)::text) STORED;

ALTER TABLE city ADD CONSTRAINT uk_city_position_key UNIQUE (position_key);
