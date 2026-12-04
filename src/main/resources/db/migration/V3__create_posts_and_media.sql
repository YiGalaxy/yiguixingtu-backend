CREATE TABLE media_asset (
    id BIGINT NOT NULL AUTO_INCREMENT,
    storage_key VARCHAR(255) NOT NULL,
    file_name VARCHAR(255) NOT NULL,
    mime_type VARCHAR(120) NOT NULL,
    size_bytes BIGINT NOT NULL,
    width INT NULL,
    height INT NULL,
    alt VARCHAR(300) NOT NULL DEFAULT '',
    created_at TIMESTAMP(6) NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_media_storage_key UNIQUE (storage_key)
);

CREATE TABLE post (
    id BIGINT NOT NULL AUTO_INCREMENT,
    title VARCHAR(240) NOT NULL,
    slug VARCHAR(180) NOT NULL,
    excerpt VARCHAR(600) NOT NULL DEFAULT '',
    body_markdown LONGTEXT NOT NULL,
    quote VARCHAR(500) NULL,
    cover_media_id BIGINT NULL,
    category_id BIGINT NULL,
    author_name VARCHAR(120) NOT NULL DEFAULT '林屿',
    status VARCHAR(20) NOT NULL,
    visibility VARCHAR(20) NOT NULL,
    published_at TIMESTAMP(6) NULL,
    featured_order INT NULL,
    seo_title VARCHAR(240) NULL,
    seo_description VARCHAR(500) NULL,
    created_at TIMESTAMP(6) NOT NULL,
    updated_at TIMESTAMP(6) NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_post_slug UNIQUE (slug),
    CONSTRAINT fk_post_category FOREIGN KEY (category_id) REFERENCES category (id),
    CONSTRAINT fk_post_cover_media FOREIGN KEY (cover_media_id) REFERENCES media_asset (id),
    INDEX idx_post_public (status, visibility, published_at),
    INDEX idx_post_category (category_id, status, published_at),
    INDEX idx_post_featured (featured_order, status)
);

CREATE TABLE post_tag (
    post_id BIGINT NOT NULL,
    tag_id BIGINT NOT NULL,
    PRIMARY KEY (post_id, tag_id),
    CONSTRAINT fk_post_tag_post FOREIGN KEY (post_id) REFERENCES post (id) ON DELETE CASCADE,
    CONSTRAINT fk_post_tag_tag FOREIGN KEY (tag_id) REFERENCES tag (id) ON DELETE RESTRICT,
    INDEX idx_post_tag_tag (tag_id)
);
