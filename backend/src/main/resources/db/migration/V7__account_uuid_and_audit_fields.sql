ALTER TABLE users ADD COLUMN public_id uuid NOT NULL DEFAULT gen_random_uuid(),
    ADD COLUMN version bigint NOT NULL DEFAULT 0,
    ADD COLUMN created_by varchar(80),
    ADD COLUMN updated_by varchar(80),
    ADD COLUMN is_deleted boolean NOT NULL DEFAULT false,
    ADD COLUMN deleted_at timestamptz,
    ADD COLUMN deleted_by varchar(80);
ALTER TABLE users ADD CONSTRAINT users_public_id_key UNIQUE (public_id);
ALTER TABLE users DROP CONSTRAINT users_email_key;
CREATE UNIQUE INDEX users_active_email_key ON users(email) WHERE NOT is_deleted;

ALTER TABLE roles ADD COLUMN version bigint NOT NULL DEFAULT 0,
    ADD COLUMN created_by varchar(80),
    ADD COLUMN updated_by varchar(80),
    ADD COLUMN is_deleted boolean NOT NULL DEFAULT false,
    ADD COLUMN deleted_at timestamptz,
    ADD COLUMN deleted_by varchar(80);
