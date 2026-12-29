CREATE TABLE country (
    id BIGINT NOT NULL AUTO_INCREMENT,
    country_code VARCHAR(3) NOT NULL,
    country_name VARCHAR(120) NOT NULL,
    created_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6)
        ON UPDATE CURRENT_TIMESTAMP(6),
    PRIMARY KEY (id),
    CONSTRAINT uk_country_country_code UNIQUE (country_code)
) ENGINE=InnoDB;

CREATE TABLE airport (
    id BIGINT NOT NULL AUTO_INCREMENT,
    airport_code VARCHAR(10) NOT NULL,
    iata_airport_name VARCHAR(160) NOT NULL,
    airport_type_code VARCHAR(30) NULL,
    country_id BIGINT NOT NULL,
    state_province_code VARCHAR(20) NULL,
    city_code VARCHAR(20) NULL,
    active_indicator BOOLEAN NOT NULL,
    icao_airport_code VARCHAR(4) NULL,
    latitude DECIMAL(9, 6) NULL,
    longitude DECIMAL(9, 6) NULL,
    timezone VARCHAR(64) NULL,
    created_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6)
        ON UPDATE CURRENT_TIMESTAMP(6),
    PRIMARY KEY (id),
    CONSTRAINT uk_airport_airport_code UNIQUE (airport_code),
    CONSTRAINT fk_airport_country FOREIGN KEY (country_id)
        REFERENCES country (id)
        ON UPDATE RESTRICT
        ON DELETE RESTRICT,
    INDEX idx_airport_country_id (country_id),
    CONSTRAINT chk_airport_latitude CHECK (latitude IS NULL OR latitude BETWEEN -90 AND 90),
    CONSTRAINT chk_airport_longitude CHECK (longitude IS NULL OR longitude BETWEEN -180 AND 180)
) ENGINE=InnoDB;
