# ANIKA Google Bridge

Shared backend integration & authorization layer uniting:
- **IP-LIQUIDATOR** (asset registry, 50% borrowing base collateral valuation, immutable ledger)
- **Garcia Sounds** (432/528 Hz music catalog, licensing, royalty splits, creator provenance)
- **ANIKA Android** (`com.aistudio.anikainc.vqrmtx`, authenticating via Firebase ID tokens)
- **Google Cloud & Workspace** (Project `gen-lang-client-0783264732` / `706410201219`, Workspace OAuth Project `project-f9da57cd-bc34-4d2a-99c` / `547951550102`, named Firestore DB `ai-studio-android-anikainc-7023f7ed-4c77-46a9-b905-cea1d7d483ea`, Cloud Storage, Cloud Pub/Sub `anika-bridge-events`, Secret Manager, Drive, Gmail, Sheets, Docs, Calendar, Gemini, Cloud Logging)

## Security Boundaries Enforced
1. Existing IP-LIQUIDATOR and Garcia Sounds records are never overwritten (`409 Conflict` immutability guard).
2. Read permissions (`*:read`) and write permissions (`*:write`, `*:sync_metadata`, `*:publish`) are strictly separated.
3. Financial, blockchain, and ownership/licensing actions require explicit operator authorization (`X-Anika-Explicit-Auth` + signed reason) and are cryptographically isolated from Google Sign-In / Workspace OAuth (`GOOGLE_AUTH_ONLY` is rejected with `403`).
4. Private Google/Gemini API keys & Workspace OAuth refresh tokens remain server-side in Secret Manager — never shipped to Android.
5. Every allowed, denied, and conflicted call is appended to a SHA-256 hash-chained `ImmutableAuditLog` and mirrored append-only to Firestore `bridge_audit_logs`.

## Run Tests Locally
```bash
python3 -m unittest discover -s backend/anika_google_bridge/tests -p "test_*.py" -v
```

## Deploy to Cloud Run (`gen-lang-client-0783264732` • `us-west2`)
Ensure Secret Manager values exist for `anika-gemini-api-key`, `anika-explicit-auth-secret`, `anika-workspace-client-secret`, and `anika-workspace-refresh-token`, then run:
```bash
bash ./backend/anika_google_bridge/deploy_anika_bridge.sh
```
