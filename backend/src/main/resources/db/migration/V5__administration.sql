CREATE TABLE roles (
    id uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    code varchar(50) NOT NULL UNIQUE,
    name varchar(100) NOT NULL,
    description varchar(500),
    created_at timestamptz NOT NULL DEFAULT now(),
    updated_at timestamptz NOT NULL DEFAULT now()
);

INSERT INTO roles(code, name, description) VALUES
    ('ADMIN', 'Administrator', 'Full access'),
    ('EDITOR', 'Editor', 'Manage the movie catalog and advertisements');

CREATE TABLE permissions (code varchar(60) PRIMARY KEY);
INSERT INTO permissions SELECT domain || '_' || action
FROM unnest(ARRAY['MOVIE','GENRE','MEDIA','VIDEO_PROVIDER','VIDEO_SOURCE','ADVERTISEMENT']) AS domain
CROSS JOIN unnest(ARRAY['VIEW','CREATE','UPDATE','DELETE']) AS action;
INSERT INTO permissions VALUES ('USER_MANAGE'), ('ROLE_MANAGE'), ('PERMISSION_MANAGE'), ('SETTINGS_MANAGE'), ('AUDIT_LOG_VIEW');

CREATE TABLE role_permissions (
    role_code varchar(50) REFERENCES roles(code) ON DELETE CASCADE,
    permission_code varchar(60) REFERENCES permissions(code),
    PRIMARY KEY (role_code, permission_code)
);
INSERT INTO role_permissions SELECT 'ADMIN', code FROM permissions;
INSERT INTO role_permissions SELECT 'EDITOR', code FROM permissions
WHERE split_part(code, '_', 1) IN ('MOVIE','GENRE','MEDIA','ADVERTISEMENT')
    OR code LIKE 'VIDEO_SOURCE_%' OR code = 'VIDEO_PROVIDER_VIEW';

ALTER TABLE users DROP CONSTRAINT users_role_check;
ALTER TABLE users ALTER COLUMN role TYPE varchar(50);
ALTER TABLE users ADD FOREIGN KEY (role) REFERENCES roles(code);
ALTER TABLE users ADD COLUMN display_name varchar(120),
    ADD COLUMN profile jsonb NOT NULL DEFAULT '{}',
    ADD COLUMN created_at timestamptz NOT NULL DEFAULT now(),
    ADD COLUMN updated_at timestamptz NOT NULL DEFAULT now(),
    ADD COLUMN last_login_at timestamptz;
CREATE INDEX users_role_idx ON users(role);

CREATE TABLE auth_sessions (
    id uuid PRIMARY KEY,
    user_id bigint NOT NULL REFERENCES users ON DELETE CASCADE,
    expires_at timestamptz NOT NULL,
    revoked_at timestamptz
);
CREATE INDEX auth_sessions_user_idx ON auth_sessions(user_id);
CREATE INDEX auth_sessions_expiry_idx ON auth_sessions(expires_at);
CREATE TABLE refresh_tokens (
    token_hash varchar(64) PRIMARY KEY,
    session_id uuid NOT NULL REFERENCES auth_sessions ON DELETE CASCADE,
    consumed_at timestamptz
);
CREATE INDEX refresh_tokens_session_idx ON refresh_tokens(session_id);

CREATE TABLE audit_logs (
    id bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    actor_id bigint,
    action varchar(50) NOT NULL,
    entity_type varchar(50) NOT NULL,
    entity_id varchar(100),
    created_at timestamptz NOT NULL DEFAULT now()
);
CREATE INDEX audit_created_at_idx ON audit_logs(created_at DESC, id DESC);
