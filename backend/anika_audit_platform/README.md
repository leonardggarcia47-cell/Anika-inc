# Anika Constitutional Banking & Audit Platform

Standalone constitutional banking and audit platform uniting:
- **bank-charter-and-reserve-auditor** (U.S. Constitution Art. I Sec. 8 & 10 check, 1:1 reserve check, zero hidden GAAP deferrals)
- **bank-record-production-enforcer** (non-mock `DEFICIENCY_NON_PRODUCTION` and `DEFICIENCY_REDACTION` packet emitter)
- **settlement-gate-and-chain-verifier** (human-gated write queue defaulting to `HOLD_FOR_HUMAN_APPROVAL` and genesis-to-head SHA-256 chain verifier)

## Architecture
```text
backend/anika_audit_platform/
├── migrations/
│   └── 001_constitutional_bank_schema.sql
├── app/
│   ├── main.py
│   ├── gates.py
│   └── chain.py
├── cli/
│   └── audit_cli.py
├── tests/
│   └── test_audit_platform.py
├── Dockerfile
├── docker-compose.yml
└── requirements.txt
```

## Run Tests
```bash
python3 -m unittest discover -s backend/anika_audit_platform/tests -p "test_*.py" -v
```

## Run Locally with Docker Compose
```bash
POSTGRES_PASSWORD=change_me_strong_password docker compose -f backend/anika_audit_platform/docker-compose.yml up --build
```
