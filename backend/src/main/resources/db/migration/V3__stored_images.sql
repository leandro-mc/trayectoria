-- Profile pictures kept in the database when Cloudinary is not configured.
CREATE TABLE stored_image (
    id           UUID         PRIMARY KEY,
    owner_id     BIGINT       NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    kind         VARCHAR(20)  NOT NULL,  -- AVATAR, LOGO
    content_type VARCHAR(50)  NOT NULL,
    data         BYTEA        NOT NULL,
    created_at   TIMESTAMP    NOT NULL DEFAULT NOW(),
    CONSTRAINT uq_stored_image_owner_kind UNIQUE (owner_id, kind)
);
