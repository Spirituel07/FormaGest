CREATE TABLE inscriptions (
    id                  BIGSERIAL    PRIMARY KEY,
    participant_id      BIGINT       NOT NULL REFERENCES participants(id) ON DELETE RESTRICT,
    session_id          BIGINT       NOT NULL REFERENCES sessions(id)     ON DELETE RESTRICT,
    date_inscription    TIMESTAMP    NOT NULL DEFAULT NOW(),
    statut              VARCHAR(20)  NOT NULL DEFAULT 'EN_ATTENTE' CHECK (statut IN ('EN_ATTENTE','VALIDEE','ANNULEE')),
    validee_par         BIGINT       REFERENCES users(id) ON DELETE SET NULL,
    date_validation     TIMESTAMP,
    notes               TEXT,
    created_at          TIMESTAMP    NOT NULL DEFAULT NOW(),
    updated_at          TIMESTAMP,
    CONSTRAINT uq_inscription UNIQUE (participant_id, session_id)
);
CREATE INDEX idx_inscriptions_participant ON inscriptions(participant_id);
CREATE INDEX idx_inscriptions_session     ON inscriptions(session_id);
CREATE INDEX idx_inscriptions_statut      ON inscriptions(statut);