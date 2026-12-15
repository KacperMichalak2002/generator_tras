CREATE TABLE users (
    id            BIGSERIAL PRIMARY KEY,
    email         VARCHAR(254) NOT NULL UNIQUE,
    name          VARCHAR(100) NOT NULL,
    password_hash VARCHAR(100) NOT NULL,
    created_at    TIMESTAMPTZ  NOT NULL DEFAULT now()
);

CREATE TABLE saved_routes (
    id          BIGSERIAL PRIMARY KEY,
    user_id     BIGINT           NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    name        VARCHAR(120)     NOT NULL,
    subprofile  VARCHAR(32)      NOT NULL,
    distance_km DOUBLE PRECISION NOT NULL,
    start_lat   DOUBLE PRECISION NOT NULL,
    start_lon   DOUBLE PRECISION NOT NULL,
    seed        BIGINT,
    geometry    JSONB            NOT NULL,
    created_at  TIMESTAMPTZ      NOT NULL DEFAULT now()
);

CREATE INDEX idx_saved_routes_user_created ON saved_routes (user_id, created_at DESC);
