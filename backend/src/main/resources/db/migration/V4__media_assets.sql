CREATE TABLE media_assets (
    id uuid PRIMARY KEY,
    path text UNIQUE NOT NULL,
    content_type text NOT NULL CHECK (content_type IN ('image/jpeg','image/png','image/webp')),
    decoded_bytes bigint NOT NULL CHECK (decoded_bytes > 0),
    etag text NOT NULL
);
