-- PharmaGuard AI - baseline schema (PostgreSQL)
-- All timestamps are stored in UTC. Demonstration data is seeded by the application.

CREATE TABLE app_users (
    id UUID PRIMARY KEY,
    username VARCHAR(80) NOT NULL,
    password_hash VARCHAR(120) NOT NULL,
    full_name VARCHAR(160) NOT NULL,
    email VARCHAR(160) NOT NULL,
    role VARCHAR(40) NOT NULL,
    enabled BOOLEAN NOT NULL,
    account_non_locked BOOLEAN NOT NULL,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL,
    version BIGINT NOT NULL,
    CONSTRAINT uk_app_users_username UNIQUE (username),
    CONSTRAINT uk_app_users_email UNIQUE (email)
);

CREATE TABLE drug_manufacturers (
    id UUID PRIMARY KEY,
    name VARCHAR(200) NOT NULL,
    country VARCHAR(80),
    address TEXT,
    contact_email VARCHAR(160),
    contact_phone VARCHAR(40),
    license_number VARCHAR(80),
    website VARCHAR(200),
    notes TEXT,
    active BOOLEAN NOT NULL,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL,
    version BIGINT NOT NULL,
    CONSTRAINT uk_manufacturer_name UNIQUE (name)
);

CREATE TABLE active_ingredients (
    id UUID PRIMARY KEY,
    name VARCHAR(200) NOT NULL,
    cas_number VARCHAR(40),
    description TEXT,
    typical_strength VARCHAR(120),
    controlled_substance BOOLEAN NOT NULL,
    notes TEXT,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL,
    version BIGINT NOT NULL,
    CONSTRAINT uk_ingredient_name UNIQUE (name)
);

CREATE TABLE drugs (
    id UUID PRIMARY KEY,
    drug_code VARCHAR(40) NOT NULL,
    name VARCHAR(200) NOT NULL,
    brand_name VARCHAR(200),
    generic_name VARCHAR(200),
    description TEXT,
    dosage_form VARCHAR(80),
    strength VARCHAR(80),
    route VARCHAR(80),
    therapeutic_category VARCHAR(120),
    classification VARCHAR(40) NOT NULL,
    status VARCHAR(40) NOT NULL,
    approval_number VARCHAR(80),
    approval_date DATE,
    safety_information TEXT,
    storage_conditions TEXT,
    catalog_version INTEGER NOT NULL,
    created_by VARCHAR(80),
    manufacturer_id UUID,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL,
    version BIGINT NOT NULL,
    CONSTRAINT uk_drug_code UNIQUE (drug_code),
    CONSTRAINT fk_drug_manufacturer FOREIGN KEY (manufacturer_id) REFERENCES drug_manufacturers (id)
);

CREATE TABLE drug_active_ingredients (
    drug_id UUID NOT NULL,
    ingredient_id UUID NOT NULL,
    PRIMARY KEY (drug_id, ingredient_id),
    CONSTRAINT fk_dai_drug FOREIGN KEY (drug_id) REFERENCES drugs (id) ON DELETE CASCADE,
    CONSTRAINT fk_dai_ingredient FOREIGN KEY (ingredient_id) REFERENCES active_ingredients (id)
);

CREATE TABLE drug_versions (
    id UUID PRIMARY KEY,
    drug_id UUID NOT NULL,
    version_number INTEGER NOT NULL,
    snapshot TEXT NOT NULL,
    change_summary VARCHAR(500),
    changed_by VARCHAR(80),
    created_at TIMESTAMP WITH TIME ZONE NOT NULL,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL,
    version BIGINT NOT NULL,
    CONSTRAINT fk_drug_version_drug FOREIGN KEY (drug_id) REFERENCES drugs (id)
);
CREATE INDEX idx_drug_version_drug ON drug_versions (drug_id);

CREATE TABLE drug_documents (
    id UUID PRIMARY KEY,
    drug_id UUID NOT NULL,
    file_name VARCHAR(255) NOT NULL,
    stored_name VARCHAR(255) NOT NULL,
    content_type VARCHAR(100) NOT NULL,
    size_bytes BIGINT NOT NULL,
    sha256 VARCHAR(64) NOT NULL,
    category VARCHAR(80),
    description VARCHAR(500),
    uploaded_by VARCHAR(80),
    created_at TIMESTAMP WITH TIME ZONE NOT NULL,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL,
    version BIGINT NOT NULL,
    CONSTRAINT fk_drug_document_drug FOREIGN KEY (drug_id) REFERENCES drugs (id)
);
CREATE INDEX idx_drug_document_drug ON drug_documents (drug_id);

CREATE TABLE drug_batches (
    id UUID PRIMARY KEY,
    drug_id UUID NOT NULL,
    batch_number VARCHAR(80) NOT NULL,
    manufacturing_date DATE NOT NULL,
    expiry_date DATE NOT NULL,
    quantity_manufactured INTEGER NOT NULL,
    quantity_available INTEGER NOT NULL,
    status VARCHAR(40) NOT NULL,
    manufacturing_site VARCHAR(200),
    storage_location VARCHAR(200),
    release_date DATE,
    notes TEXT,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL,
    version BIGINT NOT NULL,
    CONSTRAINT uk_batch_drug_number UNIQUE (drug_id, batch_number),
    CONSTRAINT fk_batch_drug FOREIGN KEY (drug_id) REFERENCES drugs (id)
);
CREATE INDEX idx_batch_expiry ON drug_batches (expiry_date);
CREATE INDEX idx_batch_status ON drug_batches (status);

CREATE TABLE batch_movements (
    id UUID PRIMARY KEY,
    batch_id UUID NOT NULL,
    movement_type VARCHAR(40) NOT NULL,
    location VARCHAR(240) NOT NULL,
    custodian VARCHAR(160),
    occurred_at TIMESTAMP WITH TIME ZONE NOT NULL,
    quantity INTEGER NOT NULL,
    notes TEXT,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL,
    version BIGINT NOT NULL,
    CONSTRAINT fk_movement_batch FOREIGN KEY (batch_id) REFERENCES drug_batches (id)
);
CREATE INDEX idx_movement_batch ON batch_movements (batch_id);

CREATE TABLE drug_interactions (
    id UUID PRIMARY KEY,
    drug_a_id UUID NOT NULL,
    drug_b_id UUID NOT NULL,
    severity VARCHAR(40) NOT NULL,
    mechanism TEXT,
    evidence_summary TEXT,
    source_dataset VARCHAR(200) NOT NULL,
    source_reference VARCHAR(500),
    validated BOOLEAN NOT NULL,
    reviewed_by VARCHAR(80),
    reviewed_at TIMESTAMP WITH TIME ZONE,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL,
    version BIGINT NOT NULL,
    CONSTRAINT uk_interaction_pair UNIQUE (drug_a_id, drug_b_id),
    CONSTRAINT fk_interaction_drug_a FOREIGN KEY (drug_a_id) REFERENCES drugs (id),
    CONSTRAINT fk_interaction_drug_b FOREIGN KEY (drug_b_id) REFERENCES drugs (id),
    CONSTRAINT chk_interaction_distinct CHECK (drug_a_id <> drug_b_id)
);
CREATE INDEX idx_interaction_drug_a ON drug_interactions (drug_a_id);
CREATE INDEX idx_interaction_drug_b ON drug_interactions (drug_b_id);

CREATE TABLE reporters (
    id UUID PRIMARY KEY,
    name VARCHAR(160) NOT NULL,
    reporter_type VARCHAR(40) NOT NULL,
    organization VARCHAR(200),
    email TEXT,
    phone TEXT,
    country VARCHAR(80),
    consent_to_contact BOOLEAN NOT NULL,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL,
    version BIGINT NOT NULL
);

CREATE TABLE patient_references (
    id UUID PRIMARY KEY,
    pseudonym_code VARCHAR(60) NOT NULL,
    age_group VARCHAR(30) NOT NULL,
    sex VARCHAR(30) NOT NULL,
    weight_kg DOUBLE PRECISION,
    country VARCHAR(80),
    medical_history TEXT,
    concomitant_medications TEXT,
    notes TEXT,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL,
    version BIGINT NOT NULL,
    CONSTRAINT uk_patient_pseudonym UNIQUE (pseudonym_code)
);

CREATE TABLE safety_cases (
    id UUID PRIMARY KEY,
    case_number VARCHAR(40) NOT NULL,
    drug_id UUID NOT NULL,
    reporter_id UUID,
    patient_id UUID,
    received_date DATE NOT NULL,
    initial_report_date DATE,
    case_status VARCHAR(40) NOT NULL,
    seriousness VARCHAR(30) NOT NULL,
    severity VARCHAR(30) NOT NULL,
    outcome VARCHAR(30) NOT NULL,
    case_type VARCHAR(60),
    narrative TEXT,
    assigned_to VARCHAR(80),
    follow_up_count INTEGER NOT NULL,
    closed_date DATE,
    priority_score DOUBLE PRECISION,
    ai_summary TEXT,
    ai_model_version VARCHAR(80),
    ai_classified_category VARCHAR(80),
    created_at TIMESTAMP WITH TIME ZONE NOT NULL,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL,
    version BIGINT NOT NULL,
    CONSTRAINT uk_case_number UNIQUE (case_number),
    CONSTRAINT fk_case_drug FOREIGN KEY (drug_id) REFERENCES drugs (id),
    CONSTRAINT fk_case_reporter FOREIGN KEY (reporter_id) REFERENCES reporters (id),
    CONSTRAINT fk_case_patient FOREIGN KEY (patient_id) REFERENCES patient_references (id)
);
CREATE INDEX idx_case_status ON safety_cases (case_status);
CREATE INDEX idx_case_received ON safety_cases (received_date);
CREATE INDEX idx_case_drug ON safety_cases (drug_id);

CREATE TABLE adverse_events (
    id UUID PRIMARY KEY,
    safety_case_id UUID NOT NULL,
    event_term VARCHAR(200) NOT NULL,
    meddra_code VARCHAR(40),
    description TEXT,
    severity VARCHAR(30) NOT NULL,
    seriousness VARCHAR(30) NOT NULL,
    onset_date DATE,
    resolution_date DATE,
    outcome VARCHAR(30) NOT NULL,
    causality VARCHAR(30) NOT NULL,
    action_taken VARCHAR(300),
    created_at TIMESTAMP WITH TIME ZONE NOT NULL,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL,
    version BIGINT NOT NULL,
    CONSTRAINT fk_event_case FOREIGN KEY (safety_case_id) REFERENCES safety_cases (id) ON DELETE CASCADE
);
CREATE INDEX idx_event_case ON adverse_events (safety_case_id);
CREATE INDEX idx_event_term ON adverse_events (event_term);

CREATE TABLE safety_assessments (
    id UUID PRIMARY KEY,
    safety_case_id UUID NOT NULL,
    assessment_type VARCHAR(60) NOT NULL,
    conclusion VARCHAR(200) NOT NULL,
    rationale TEXT,
    assessed_by VARCHAR(80),
    assessed_at TIMESTAMP WITH TIME ZONE NOT NULL,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL,
    version BIGINT NOT NULL,
    CONSTRAINT fk_assessment_case FOREIGN KEY (safety_case_id) REFERENCES safety_cases (id) ON DELETE CASCADE
);
CREATE INDEX idx_assessment_case ON safety_assessments (safety_case_id);

CREATE TABLE case_reviews (
    id UUID PRIMARY KEY,
    safety_case_id UUID NOT NULL,
    reviewer VARCHAR(80) NOT NULL,
    decision VARCHAR(30) NOT NULL,
    review_stage VARCHAR(60) NOT NULL,
    comments TEXT,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL,
    version BIGINT NOT NULL,
    CONSTRAINT fk_review_case FOREIGN KEY (safety_case_id) REFERENCES safety_cases (id) ON DELETE CASCADE
);
CREATE INDEX idx_review_case ON case_reviews (safety_case_id);

CREATE TABLE safety_signals (
    id UUID PRIMARY KEY,
    signal_code VARCHAR(40) NOT NULL,
    drug_id UUID,
    title VARCHAR(240) NOT NULL,
    description TEXT,
    source VARCHAR(60) NOT NULL,
    status VARCHAR(30) NOT NULL,
    case_count INTEGER NOT NULL,
    prr DOUBLE PRECISION,
    chi_square DOUBLE PRECISION,
    detected_at TIMESTAMP WITH TIME ZONE NOT NULL,
    reviewed_by VARCHAR(80),
    explanation TEXT,
    ai_generated BOOLEAN NOT NULL,
    ai_model_version VARCHAR(80),
    notes TEXT,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL,
    version BIGINT NOT NULL,
    CONSTRAINT uk_signal_code UNIQUE (signal_code),
    CONSTRAINT fk_signal_drug FOREIGN KEY (drug_id) REFERENCES drugs (id)
);
CREATE INDEX idx_signal_status ON safety_signals (status);
CREATE INDEX idx_signal_drug ON safety_signals (drug_id);

CREATE TABLE recall_records (
    id UUID PRIMARY KEY,
    batch_id UUID NOT NULL,
    recall_number VARCHAR(40) NOT NULL,
    reason TEXT NOT NULL,
    classification VARCHAR(30) NOT NULL,
    status VARCHAR(30) NOT NULL,
    initiated_at DATE NOT NULL,
    completed_at DATE,
    quantity_affected INTEGER NOT NULL,
    quantity_recovered INTEGER NOT NULL,
    regulatory_body VARCHAR(160),
    notes TEXT,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL,
    version BIGINT NOT NULL,
    CONSTRAINT uk_recall_number UNIQUE (recall_number),
    CONSTRAINT fk_recall_batch FOREIGN KEY (batch_id) REFERENCES drug_batches (id)
);
CREATE INDEX idx_recall_batch ON recall_records (batch_id);

CREATE TABLE quality_inspections (
    id UUID PRIMARY KEY,
    batch_id UUID NOT NULL,
    inspection_date DATE NOT NULL,
    inspector_name VARCHAR(160) NOT NULL,
    result VARCHAR(30) NOT NULL,
    parameters TEXT,
    findings TEXT,
    corrective_action TEXT,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL,
    version BIGINT NOT NULL,
    CONSTRAINT fk_inspection_batch FOREIGN KEY (batch_id) REFERENCES drug_batches (id)
);
CREATE INDEX idx_inspection_batch ON quality_inspections (batch_id);

CREATE TABLE regulatory_reports (
    id UUID PRIMARY KEY,
    safety_case_id UUID NOT NULL,
    report_number VARCHAR(40) NOT NULL,
    report_type VARCHAR(30) NOT NULL,
    status VARCHAR(30) NOT NULL,
    regulatory_authority VARCHAR(160) NOT NULL,
    due_date DATE,
    submitted_at DATE,
    approved_by VARCHAR(80),
    content_summary TEXT,
    content_version INTEGER NOT NULL,
    notes TEXT,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL,
    version BIGINT NOT NULL,
    CONSTRAINT uk_report_number UNIQUE (report_number),
    CONSTRAINT fk_report_case FOREIGN KEY (safety_case_id) REFERENCES safety_cases (id)
);
CREATE INDEX idx_report_case ON regulatory_reports (safety_case_id);
CREATE INDEX idx_report_status ON regulatory_reports (status);

CREATE TABLE audit_logs (
    id UUID PRIMARY KEY,
    username VARCHAR(80) NOT NULL,
    role VARCHAR(40),
    action VARCHAR(80) NOT NULL,
    entity_type VARCHAR(80),
    entity_id VARCHAR(80),
    http_method VARCHAR(10),
    path VARCHAR(400),
    ip_address VARCHAR(60),
    details TEXT,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL,
    version BIGINT NOT NULL
);
CREATE INDEX idx_audit_username ON audit_logs (username);
CREATE INDEX idx_audit_created ON audit_logs (created_at);
CREATE INDEX idx_audit_action ON audit_logs (action);
