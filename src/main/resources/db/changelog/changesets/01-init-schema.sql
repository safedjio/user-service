-- liquibase formatted sql

-- changeset safedjio:1
CREATE TABLE users (
                       id BIGSERIAL PRIMARY KEY,
                       name VARCHAR(255) NOT NULL,
                       surname VARCHAR(255) NOT NULL,
                       birth_date DATE NOT NULL,
                       email VARCHAR(255) NOT NULL UNIQUE,
                       active BOOLEAN NOT NULL DEFAULT TRUE,
                       created_at TIMESTAMP NOT NULL,
                       updated_at TIMESTAMP NOT NULL
);

CREATE INDEX idx_user_email ON users(email);
CREATE INDEX idx_user_names ON users(name, surname);

-- changeset safedjio:2
CREATE TABLE payment_cards (
                               id BIGSERIAL PRIMARY KEY,
                               user_id BIGINT NOT NULL,
                               number VARCHAR(255) NOT NULL UNIQUE,
                               holder VARCHAR(255) NOT NULL,
                               expiration_date DATE NOT NULL,
                               active BOOLEAN NOT NULL DEFAULT TRUE,
                               created_at TIMESTAMP NOT NULL,
                               updated_at TIMESTAMP NOT NULL,
                               CONSTRAINT fk_payment_card_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE
);

CREATE INDEX idx_card_number ON payment_cards(number);
CREATE INDEX idx_card_user_id ON payment_cards(user_id);