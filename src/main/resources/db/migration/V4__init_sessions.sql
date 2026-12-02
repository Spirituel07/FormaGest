CREATE TABLE sessions (
    id              BIGSERIAL    PRIMARY KEY,
    code            VARCHAR(20)  NOT NULL UNIQUE,
    formation_id    BIGINT       NOT NULL REFERENCES formations(id) ON DELETE RESTRICT,
    formateur_id    BIGINT       REFERENCES formateurs(id) ON DELETE SET NULL,
    date_debut      DATE         NOT NULL,
    date_fin        DATE         NOT NULL,
    heure_debut     TIME         NOT NULL DEFAULT '09:00',
    heure_fin       TIME         NOT NULL DEFAULT '17:00',
    lieu            VARCHAR(200),
    salle           VARCHAR(100),
    capacite_max    INTEGER      NOT NULL CHECK (capacite_max > 0),
    statut          VARCHAR(20)  NOT NULL DEFAULT 'A_VENIR' CHECK (statut IN ('A_VENIR','EN_COURS','CONFIRMEE','TERMINEE','ANNULEE')),
    seuil_reussite  INTEGER      NOT NULL DEFAULT 10 CHECK (seuil_reussite BETWEEN 0 AND 20),
    created_at      TIMESTAMP    NOT NULL DEFAULT NOW(),
    updated_at      TIMESTAMP,
    CONSTRAINT chk_session_dates CHECK (date_fin >= date_debut)
);
CREATE INDEX idx_sessions_formation ON sessions(formation_id);
CREATE INDEX idx_sessions_formateur ON sessions(formateur_id);
CREATE INDEX idx_sessions_dates     ON sessions(date_debut, date_fin);
CREATE INDEX idx_sessions_statut    ON sessions(statut);