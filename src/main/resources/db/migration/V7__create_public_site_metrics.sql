CREATE TABLE site_metric (
    id BIGINT NOT NULL AUTO_INCREMENT,
    metric_key VARCHAR(100) NOT NULL,
    metric_value BIGINT NOT NULL DEFAULT 0,
    updated_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    PRIMARY KEY (id),
    UNIQUE KEY uk_site_metric_key (metric_key)
);

INSERT INTO site_metric (metric_key, metric_value) VALUES ('site_views', 0);
