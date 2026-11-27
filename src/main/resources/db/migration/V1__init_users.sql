-- ══════════════════════════════════════════
--  M1 — Table users (utilisée en production)
-- ══════════════════════════════════════════
CREATE TABLE users (
    id          BIGSERIAL    PRIMARY KEY,
    first_name  VARCHAR(50)  NOT NULL,
    last_name   VARCHAR(50)  NOT NULL,
    email       VARCHAR(100) NOT NULL UNIQUE,
    password    VARCHAR(255) NOT NULL,
    role        VARCHAR(20)  NOT NULL
                CHECK (role IN ('ADMIN', 'FORMATEUR', 'APPRENANT')),
    enabled     BOOLEAN      NOT NULL DEFAULT TRUE,
    created_at  TIMESTAMP    NOT NULL DEFAULT NOW(),
    updated_at  TIMESTAMP
);

CREATE INDEX idx_users_email ON users(email);

-- Compte admin par défaut (mot de passe : Admin@2026)
-- Hash BCrypt 12 rounds de "Admin@2026"
INSERT INTO users (first_name, last_name, email, password, role, enabled)
VALUES (
    'Admin',
    'FormaGest',
    'admin@formagest.fr',
    '$2a$12$92IXUNpkjO0rOQ5byMi.Ye4oKoEa3Ro9llC/.og/at2uheWG/igi.',
    'ADMIN',
    TRUE
);