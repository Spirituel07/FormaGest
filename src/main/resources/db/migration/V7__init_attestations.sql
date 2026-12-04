-- Table attestations (absente des migrations V1..V6 de la branche, présente dans l'entité Attestation)
CREATE TABLE IF NOT EXISTS attestations (
    id              BIGSERIAL    PRIMARY KEY,
    inscription_id  BIGINT       NOT NULL UNIQUE
                    REFERENCES inscriptions(id) ON DELETE CASCADE,
    numero          VARCHAR(50)  NOT NULL UNIQUE,
    date_generation TIMESTAMP    NOT NULL DEFAULT NOW(),
    date_envoi      TIMESTAMP,
    envoye_par      BIGINT
                    REFERENCES users(id) ON DELETE SET NULL,
    fichier_path    VARCHAR(500),
    created_at      TIMESTAMP    NOT NULL DEFAULT NOW()
);
