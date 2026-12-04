CREATE TABLE post_comment (
    id BIGINT NOT NULL AUTO_INCREMENT,
    post_id BIGINT NOT NULL,
    author_name VARCHAR(40) NOT NULL,
    email VARCHAR(200) NULL,
    body VARCHAR(1200) NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'pending',
    created_at TIMESTAMP(6) NOT NULL,
    updated_at TIMESTAMP(6) NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT fk_comment_post FOREIGN KEY (post_id) REFERENCES post (id) ON DELETE CASCADE,
    INDEX idx_comment_post_status (post_id, status, created_at),
    INDEX idx_comment_status_created (status, created_at)
);

CREATE TABLE visitor_message (
    id BIGINT NOT NULL AUTO_INCREMENT,
    source VARCHAR(20) NOT NULL,
    name VARCHAR(60) NOT NULL,
    email VARCHAR(200) NULL,
    subject VARCHAR(120) NOT NULL,
    body VARCHAR(2000) NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'new',
    admin_note VARCHAR(2000) NULL,
    created_at TIMESTAMP(6) NOT NULL,
    updated_at TIMESTAMP(6) NOT NULL,
    PRIMARY KEY (id),
    INDEX idx_message_source_status (source, status, created_at),
    INDEX idx_message_status_created (status, created_at)
);
