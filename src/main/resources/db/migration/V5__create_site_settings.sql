CREATE TABLE site_settings (
    id TINYINT NOT NULL,
    payload LONGTEXT NOT NULL,
    updated_at TIMESTAMP(6) NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT chk_site_settings_singleton CHECK (id = 1)
);

INSERT INTO site_settings (id, payload, updated_at)
VALUES (1, '{}', CURRENT_TIMESTAMP(6));
