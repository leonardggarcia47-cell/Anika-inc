# ANIKA Google Bridge

Shared backend integration & authorization layer uniting:
- **IP-LIQUIDATOR** (asset registry, 50% borrowing base collateral valuation, immutable ledger)
- **Garcia Sounds** (432/528 Hz music catalog, licensing, royalty splits, creator provenance)
- **ANIKA Android** (Kotlin / Jetpack Compose client authenticating via Firebase ID tokens)
- **Google Cloud & Workspace** (Identity, Drive, Gmail, Sheets, Docs, Calendar, Gemini, Firestore, Pub/Sub, Secret Manager, Cloud Logging)

## Security Boundaries Enforced
1. Existing IP-LIQUIDATOR and Garcia Sounds records are never overwritten (`409 Conflict` immutability guard).
2. Read permissions (`*:read`) and write permissions (`*:write`, `*:sync_metadata`, `*:publish`) are strictly separated.
3. Financial, blockchain, and ownership/licensing actions require explicit operator authorization (`X-Anika-Explicit-Auth` + signed reason).
4. Private Google/Gemini API keys remain server-side in Secret Manager — never shipped to Android.
5. Every allowed, denied, and conflicted call is appended to a SHA-256 hash-chained `ImmutableAuditLog`.

## Run Tests Locally
```bash
python3 -m unittest discover -s backend/anika_google_bridge/tests -p "test_*.py" -v
```

## Deploy to Cloud Run
```bash
gcloud builds submit --tag gcr.io/$GCP_PROJECT_ID/anika-google-bridge ./backend/anika_google_bridge
gcloud run services replace ./backend/anika_google_bridge/cloudrun.service.yaml
```
