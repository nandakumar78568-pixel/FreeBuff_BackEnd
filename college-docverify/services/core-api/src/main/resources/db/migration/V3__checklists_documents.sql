-- Phase 1 / slice 2: checklists and documents.

CREATE TABLE checklists (
    id             UUID PRIMARY KEY,
    category_id    UUID        NOT NULL REFERENCES admission_categories (id),
    version_no     INTEGER     NOT NULL,
    effective_from DATE        NOT NULL,
    active         BOOLEAN     NOT NULL,
    created_at     TIMESTAMPTZ NOT NULL,
    CONSTRAINT uq_checklist_version UNIQUE (category_id, version_no)
);
-- at most one active checklist per category
CREATE UNIQUE INDEX uq_checklists_active ON checklists (category_id) WHERE active;

CREATE TABLE checklist_items (
    id            UUID PRIMARY KEY,
    checklist_id  UUID         NOT NULL REFERENCES checklists (id),
    document_type VARCHAR(32)  NOT NULL,
    required      BOOLEAN      NOT NULL,
    sort_order    INTEGER      NOT NULL,
    description   VARCHAR(200),
    CONSTRAINT uq_checklist_item UNIQUE (checklist_id, document_type)
);

-- the checklist version an application was checked against when it was submitted
ALTER TABLE applications ADD COLUMN checklist_id UUID REFERENCES checklists (id);

CREATE TABLE documents (
    id                 UUID PRIMARY KEY,
    application_id     UUID        NOT NULL REFERENCES applications (id),
    document_type      VARCHAR(32) NOT NULL,
    status             VARCHAR(32) NOT NULL,
    current_version_no INTEGER     NOT NULL,
    created_at         TIMESTAMPTZ NOT NULL,
    updated_at         TIMESTAMPTZ NOT NULL,
    version            BIGINT      NOT NULL,
    CONSTRAINT uq_documents_app_type UNIQUE (application_id, document_type)
);

CREATE TABLE document_versions (
    id           UUID PRIMARY KEY,
    document_id  UUID         NOT NULL REFERENCES documents (id),
    version_no   INTEGER      NOT NULL,
    storage_key  VARCHAR(200) NOT NULL,
    sha256       VARCHAR(64)  NOT NULL,
    mime         VARCHAR(100) NOT NULL,
    size_bytes   BIGINT       NOT NULL,
    uploaded_by  UUID         NOT NULL,
    uploaded_at  TIMESTAMPTZ  NOT NULL,
    CONSTRAINT uq_document_version UNIQUE (document_id, version_no)
);
CREATE INDEX idx_document_versions_sha ON document_versions (sha256);   -- exact-duplicate detection (Part 3)

-- Starter checklists, version 1. PLACEHOLDERS: the college must confirm the real lists (PDF section 14).
INSERT INTO checklists (id, category_id, version_no, effective_from, active, created_at)
SELECT gen_random_uuid(), id, 1, CURRENT_DATE, TRUE, now() FROM admission_categories;

INSERT INTO checklist_items (id, checklist_id, document_type, required, sort_order, description)
SELECT gen_random_uuid(), cl.id, i.document_type, i.required, i.sort_order, i.description
FROM (VALUES
    ('UG', 'TWELFTH_MARKSHEET',    TRUE,  1, 'Class 12 marksheet'),
    ('UG', 'TRANSFER_CERTIFICATE', TRUE,  2, 'Transfer certificate'),
    ('UG', 'COMMUNITY_CERTIFICATE',TRUE,  3, 'Community certificate'),
    ('UG', 'INCOME_CERTIFICATE',   FALSE, 4, 'Income certificate (for fee concession)'),
    ('UG', 'ENTRANCE_SCORE_CARD',  FALSE, 5, 'Entrance score card, if any'),
    ('UG', 'ID_PROOF',             TRUE,  6, 'Photo ID'),
    ('UG', 'PHOTO',                TRUE,  7, 'Passport-size photo'),
    ('UG', 'SIGNATURE',            TRUE,  8, 'Signature'),

    ('PG', 'DEGREE_CERTIFICATE',   TRUE,  1, 'Degree or provisional certificate'),
    ('PG', 'TRANSFER_CERTIFICATE', TRUE,  2, 'Transfer certificate'),
    ('PG', 'COMMUNITY_CERTIFICATE',TRUE,  3, 'Community certificate'),
    ('PG', 'ENTRANCE_SCORE_CARD',  FALSE, 4, 'Entrance score card, if any'),
    ('PG', 'ID_PROOF',             TRUE,  5, 'Photo ID'),
    ('PG', 'PHOTO',                TRUE,  6, 'Passport-size photo'),
    ('PG', 'SIGNATURE',            TRUE,  7, 'Signature'),

    ('LATERAL_ENTRY', 'DIPLOMA_CERTIFICATE',   TRUE, 1, 'Diploma certificate'),
    ('LATERAL_ENTRY', 'TENTH_MARKSHEET',       TRUE, 2, 'Class 10 marksheet'),
    ('LATERAL_ENTRY', 'TRANSFER_CERTIFICATE',  TRUE, 3, 'Transfer certificate'),
    ('LATERAL_ENTRY', 'COMMUNITY_CERTIFICATE', TRUE, 4, 'Community certificate'),
    ('LATERAL_ENTRY', 'ID_PROOF',              TRUE, 5, 'Photo ID'),
    ('LATERAL_ENTRY', 'PHOTO',                 TRUE, 6, 'Passport-size photo'),
    ('LATERAL_ENTRY', 'SIGNATURE',             TRUE, 7, 'Signature'),

    ('QUOTA', 'TWELFTH_MARKSHEET',    TRUE, 1, 'Class 12 marksheet'),
    ('QUOTA', 'TRANSFER_CERTIFICATE', TRUE, 2, 'Transfer certificate'),
    ('QUOTA', 'COMMUNITY_CERTIFICATE',TRUE, 3, 'Community certificate'),
    ('QUOTA', 'INCOME_CERTIFICATE',   TRUE, 4, 'Income certificate'),
    ('QUOTA', 'ID_PROOF',             TRUE, 5, 'Photo ID'),
    ('QUOTA', 'PHOTO',                TRUE, 6, 'Passport-size photo'),
    ('QUOTA', 'SIGNATURE',            TRUE, 7, 'Signature'),

    ('SCHOLARSHIP', 'TWELFTH_MARKSHEET',    TRUE, 1, 'Class 12 marksheet'),
    ('SCHOLARSHIP', 'COMMUNITY_CERTIFICATE',TRUE, 2, 'Community certificate'),
    ('SCHOLARSHIP', 'INCOME_CERTIFICATE',   TRUE, 3, 'Income certificate'),
    ('SCHOLARSHIP', 'ID_PROOF',             TRUE, 4, 'Photo ID'),
    ('SCHOLARSHIP', 'PHOTO',                TRUE, 5, 'Passport-size photo')
) AS i (category_code, document_type, required, sort_order, description)
JOIN admission_categories c ON c.code = i.category_code
JOIN checklists cl ON cl.category_id = c.id AND cl.version_no = 1;