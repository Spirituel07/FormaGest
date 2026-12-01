CREATE TABLE entreprises (
    id            BIGSERIAL    PRIMARY KEY,
    nom           VARCHAR(100) NOT NULL UNIQUE,
    secteur       VARCHAR(100),
    ville         VARCHAR(100),
    email_contact VARCHAR(100),
    created_at    TIMESTAMP    NOT NULL DEFAULT NOW()
);

CREATE TABLE formateurs (
    id            BIGSERIAL   PRIMARY KEY,
    user_id       BIGINT      NOT NULL UNIQUE REFERENCES users(id) ON DELETE CASCADE,
    specialite    VARCHAR(100),
    telephone     VARCHAR(20),
    disponibilite VARCHAR(20) NOT NULL DEFAULT 'DISPONIBLE' CHECK (disponibilite IN ('DISPONIBLE','EN_SESSION','INDISPONIBLE')),
    created_at    TIMESTAMP   NOT NULL DEFAULT NOW(),
    updated_at    TIMESTAMP
);

CREATE TABLE participants (
    id            BIGSERIAL   PRIMARY KEY,
    user_id       BIGINT      NOT NULL UNIQUE REFERENCES users(id) ON DELETE CASCADE,
    entreprise_id BIGINT REFERENCES entreprises(id) ON DELETE SET NULL,
    telephone     VARCHAR(20),
    ville         VARCHAR(100),
    statut        VARCHAR(20) NOT NULL DEFAULT 'ACTIF' CHECK (statut IN ('ACTIF','INACTIF')),
    created_at    TIMESTAMP   NOT NULL DEFAULT NOW(),
    updated_at    TIMESTAMP
);

CREATE INDEX idx_participants_entreprise ON participants(entreprise_id);