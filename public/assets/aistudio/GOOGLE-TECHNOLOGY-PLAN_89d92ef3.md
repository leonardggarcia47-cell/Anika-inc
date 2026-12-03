# ANIKA INC — Google Technology Gateway

## Objective
Extend the existing Google AI Studio / Firebase application into one Google-connected ANIKA platform. This is an integration plan and source addition, not a claim that Google has partnered with ANIKA or that cloud resources have been provisioned.

## Target topology

Existing ANIKA Android / web clients
  -> Firebase Authentication (Google Sign-In)
  -> Firebase App Check (Android) / server-side identity validation
  -> ANIKA API gateway on Cloud Run
      -> Gemini via Vertex AI / Google Gen AI SDK
      -> Firestore (shared project; existing collections preserved)
      -> ADK agent services (Python, TypeScript, Java, Go or Kotlin as appropriate)
      -> IP-LIQUIDATOR API (asset records, valuation workflow, collateral state)
      -> Base read-only verifier (chain 8453; separate signer boundary)
      -> build/test workers (isolated, non-production by default)

## New Google connections to develop

1. **Gemini / Vertex AI** — server-side model invocation through Google Gen AI SDK and Cloud Run service identity. The included `services/google-bridge` is a minimal authenticated adapter.
2. **Firebase Authentication** — verify Firebase ID tokens on every protected API call. Preserve existing users and provider configuration; do not create a second identity system.
3. **Cloud Firestore** — use the existing project and existing database. Add only a namespaced `anika_google_audit` collection after reviewing Firestore rules and indexes.
4. **Firebase App Check** — enforce for Android client-originated Firebase AI Logic requests; server APIs must still verify Firebase ID tokens and authorize each action.
5. **Cloud Run** — deploy the API adapter using a dedicated service account and least-privilege IAM. Store secrets in Secret Manager; prefer workload identity / Application Default Credentials.
6. **Google Antigravity / AI Studio Build** — use as development agents against the existing source repository. Agent output must go through code review, tests, and explicit deployment approval.
7. **Google Developer Knowledge API / MCP** — evaluate the public-preview documentation retrieval service as a build-time tool for agents. Treat documentation retrieval as read-only; it does not grant project access or deploy code.
8. **Google ADK** — add specialized agents (Android Builder, Firebase Operator, Contract Analyst, IP Registry Analyst) behind typed tools, role checks, trace IDs and human approval for write/deploy actions.
9. **Android Native AI** — use Kotlin/Jetpack Compose, Firebase AI Logic and App Check where suitable. Preserve the registered `applicationId`, signing configuration, package namespace, and existing Firebase app registration.
10. **Cloud Build / Artifact Registry** — optional CI pipeline for reproducible builds, signed images, SBOMs, vulnerability scans and promotion from staging to production.

## Integration contracts

- The browser / Android client never receives Vertex AI service credentials or wallet private keys.
- Google authentication identifies the user; ANIKA authorization decides which assets, contracts and operations that user may access.
- Gemini may draft code, analyze assets and propose actions. It cannot independently approve transfers, collateral release, contract upgrades or production deployment.
- IP-LIQUIDATOR remains the asset system of record. Firestore is not a substitute for Base-chain confirmation.
- Base transactions require a separately configured signer, explicit policy approval, simulation, broadcast and receipt verification. Google integration does not imply wallet custody or transaction execution.
- All external connectors use states: DESIGNED -> CONFIGURED -> VERIFIED -> PRODUCTION. State transitions require provider response evidence.

## Suggested Firestore collections

- `anika_google_audit/{eventId}` — uid, action, model/tool, timestamp, outcome, traceId; never store prompts containing secrets.
- `anika_agent_runs/{runId}` — agent, version, input reference, output reference, tool calls, approval state, timestamps.
- `anika_integrations/{provider}` — environment, configured state, last successful check, evidence reference, owner.
- `anika_build_jobs/{jobId}` — repository revision, build command, test report, artifact digest, promotion state.

Use restrictive rules: clients may read only their own authorized records; only trusted server identities may write audit, integration and build-job records. Do not use broad authenticated-user write rules for audit collections.

## Deployment prerequisites

- Confirm the exact Google Cloud project ID and region with the project owner.
- Confirm whether the current AI Studio app already has Firebase enabled and identify its existing Firestore database.
- Confirm the Android `applicationId` from `app/build.gradle(.kts)` and compare it with Firebase Android app registration and Play signing identity.
- Enable required APIs and grant the Cloud Run service account only required Vertex AI, Firestore and Secret Manager roles.
- Set `GOOGLE_CLOUD_PROJECT`, `GOOGLE_CLOUD_LOCATION`, `GEMINI_MODEL` in Cloud Run. The example model name is configurable and must be checked against the project's available model catalog before deployment.
- Run staging smoke tests with test users and no production signing keys.

## Verification gates

| Gate | Evidence required |
|---|---|
| Firebase auth | Valid token accepted; invalid/expired token rejected |
| Vertex AI | Authenticated generate request succeeds; model + region recorded |
| Firestore audit | Server-side audit record appears with trace ID |
| App Check | Invalid app attestation rejected on protected Android paths |
| Android identity | Existing applicationId and Firebase app ID unchanged |
| ADK tools | Per-tool authorization, schema validation and trace records |
| Cloud Run | Revision healthy, IAM least privilege, logs and rollback verified |
| Production | Human release approval, security review, deployment ID and smoke-test evidence |

## Not claimed as completed

No Google organization has been contacted or asked to introduce technology to ANIKA. No Google partnership is asserted. No cloud deployment, API enablement, Firebase project mutation, model call, Android package migration or Play Store release is performed by creating these source files. Those steps require access to the actual Google project and owner authorization.
