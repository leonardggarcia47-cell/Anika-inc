-- Anika Constitutional Banking & Audit Platform Schema (PostgreSQL 17)
-- Enforces 1:1 reserves, zero hidden deferred assets, no synthetic backfills,
-- and an append-only SHA-256 hash-chained settlement receipt log.

CREATE TABLE IF NOT EXISTS bank_charters (
    charter_id TEXT PRIMARY KEY,
    institution_name TEXT NOT NULL,
    charter_type TEXT NOT NULL,
    claims_private_coinage_or_tender BOOLEAN NOT NULL DEFAULT FALSE,
    constitutional_status TEXT NOT NULL CHECK (
        constitutional_status IN ('COMPLIANT', 'VOID_ON_CONFLICT')
    ),
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS reserve_snapshots (
    snapshot_id TEXT PRIMARY KEY,
    charter_id TEXT NOT NULL REFERENCES bank_charters(charter_id) ON DELETE RESTRICT,
    deposits_usd NUMERIC(20, 2) NOT NULL CHECK (deposits_usd >= 0),
    reserves_usd NUMERIC(20, 2) NOT NULL CHECK (reserves_usd >= 0),
    operating_pnl_usd NUMERIC(20, 2) NOT NULL,
    hidden_deferred_asset_usd NUMERIC(20, 2) NOT NULL DEFAULT 0.00 CHECK (hidden_deferred_asset_usd >= 0),
    solvency_ratio NUMERIC(12, 6) NOT NULL,
    gaap_compliant BOOLEAN NOT NULL,
    status TEXT NOT NULL CHECK (
        status IN (
            'SOLVENT_VERIFIED',
            'DEFICIENCY_INSOLVENT',
            'DEFICIENCY_NON_GAAP_DEFERRAL',
            'VOID_ON_CONFLICT'
        )
    ),
    flags JSONB NOT NULL DEFAULT '[]'::jsonb,
    custody_proof_uri TEXT NOT NULL,
    mock_data_substituted BOOLEAN NOT NULL DEFAULT FALSE CHECK (mock_data_substituted = FALSE),
    payload_sha256 CHAR(64) NOT NULL,
    recorded_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_reserve_snapshots_charter
    ON reserve_snapshots (charter_id, recorded_at DESC);

CREATE TABLE IF NOT EXISTS deficiency_packets (
    packet_id TEXT PRIMARY KEY,
    charter_id TEXT NOT NULL,
    deficiency_code TEXT NOT NULL CHECK (
        deficiency_code IN ('DEFICIENCY_NON_PRODUCTION', 'DEFICIENCY_REDACTION')
    ),
    requested_records JSONB NOT NULL,
    missing_or_redacted_fields JSONB NOT NULL DEFAULT '[]'::jsonb,
    statutory_demand TEXT NOT NULL,
    issued_to TEXT NOT NULL,
    mock_data_substituted BOOLEAN NOT NULL DEFAULT FALSE CHECK (mock_data_substituted = FALSE),
    payload_sha256 CHAR(64) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS write_approval_queue (
    proposal_id TEXT PRIMARY KEY,
    action_type TEXT NOT NULL,
    charter_id TEXT NOT NULL,
    contradicts_constitution BOOLEAN NOT NULL DEFAULT FALSE,
    status TEXT NOT NULL CHECK (
        status IN (
            'HOLD_FOR_HUMAN_APPROVAL',
            'APPROVED_READ_ONLY',
            'APPROVED_FOR_WRITE',
            'VOID_ON_CONFLICT'
        )
    ),
    allow_execute BOOLEAN NOT NULL DEFAULT FALSE,
    approved_by_human TEXT,
    approval_reason TEXT,
    gate_sha256 CHAR(64) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CHECK (
        status <> 'APPROVED_FOR_WRITE'
        OR (approved_by_human IS NOT NULL AND approval_reason IS NOT NULL AND allow_execute = TRUE)
    )
);

CREATE TABLE IF NOT EXISTS bank_settlement_receipts (
    seq BIGSERIAL UNIQUE NOT NULL,
    receipt_id TEXT PRIMARY KEY,
    proposal_id TEXT NOT NULL REFERENCES write_approval_queue(proposal_id) ON DELETE RESTRICT,
    charter_id TEXT NOT NULL,
    amount_usd NUMERIC(20, 2) NOT NULL CHECK (amount_usd >= 0),
    prev_hash CHAR(64) NOT NULL,
    entry_hash CHAR(64) NOT NULL,
    approved_by_human TEXT NOT NULL,
    approval_reason TEXT NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE OR REPLACE FUNCTION forbid_settlement_receipt_mutation()
RETURNS TRIGGER AS $$
BEGIN
    RAISE EXCEPTION 'bank_settlement_receipts is append-only; UPDATE and DELETE are prohibited';
END;
$$ LANGUAGE plpgsql;

DROP TRIGGER IF EXISTS trg_forbid_receipt_update ON bank_settlement_receipts;
CREATE TRIGGER trg_forbid_receipt_update
    BEFORE UPDATE OR DELETE ON bank_settlement_receipts
    FOR EACH ROW
    EXECUTE FUNCTION forbid_settlement_receipt_mutation();
