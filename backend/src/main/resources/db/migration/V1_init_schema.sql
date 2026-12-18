CREATE TABLE users (
    id            BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    email         VARCHAR(255) NOT NULL UNIQUE,
    password_hash VARCHAR(100) NOT NULL,
    role          VARCHAR(20)  NOT NULL CHECK (role IN ('ROLE_USER', 'ROLE_ADMIN')),
    created_at    TIMESTAMPTZ  NOT NULL DEFAULT now()
);

CREATE TABLE resources (
    id          BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    name        VARCHAR(100)  NOT NULL,
    type        VARCHAR(20)   NOT NULL CHECK (type IN ('COWORKING', 'ROOM', 'COURT')),
    capacity    INT           NOT NULL CHECK (capacity > 0),
    hourly_rate NUMERIC(10,2) NOT NULL CHECK (hourly_rate >= 0),
    active      BOOLEAN       NOT NULL DEFAULT TRUE,
    version     BIGINT        NOT NULL DEFAULT 0,
    created_at  TIMESTAMPTZ   NOT NULL DEFAULT now()
);

CREATE TABLE schedule_blocks (
    id          BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    resource_id BIGINT       NOT NULL REFERENCES resources(id),
    start_at    TIMESTAMPTZ  NOT NULL,
    end_at      TIMESTAMPTZ  NOT NULL,
    reason      VARCHAR(255) NOT NULL,
    created_by  BIGINT       NOT NULL REFERENCES users(id),
    created_at  TIMESTAMPTZ  NOT NULL DEFAULT now(),
    CONSTRAINT chk_block_range CHECK (start_at < end_at)
);

CREATE TABLE bookings (
    id            BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    resource_id   BIGINT        NOT NULL REFERENCES resources(id),
    user_id       BIGINT        NOT NULL REFERENCES users(id),
    start_at      TIMESTAMPTZ   NOT NULL,
    end_at        TIMESTAMPTZ   NOT NULL,
    status        VARCHAR(20)   NOT NULL
                  CHECK (status IN ('PENDING', 'CONFIRMED', 'CANCELLED', 'EXPIRED')),
    total_price   NUMERIC(10,2) NOT NULL CHECK (total_price >= 0),
    expires_at    TIMESTAMPTZ,
    reminder_sent BOOLEAN       NOT NULL DEFAULT FALSE,
    cancel_reason VARCHAR(255),
    created_at    TIMESTAMPTZ   NOT NULL DEFAULT now(),
    updated_at    TIMESTAMPTZ   NOT NULL DEFAULT now(),
    CONSTRAINT chk_booking_range CHECK (start_at < end_at)
);