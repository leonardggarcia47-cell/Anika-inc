#!/usr/bin/env bash
set -euo pipefail

PROJECT_ID="gen-lang-client-0783264732"
REGION="us-west2"
SERVICE_NAME="anika-google-bridge"
SA_NAME="anika-bridge-sa"
SA_EMAIL="${SA_NAME}@${PROJECT_ID}.iam.gserviceaccount.com"
REPO_NAME="anika-bridge"
PUBSUB_TOPIC="anika-bridge-events"

echo "=== Configuring Google Cloud Project: ${PROJECT_ID} (${REGION}) ==="
gcloud config set project "${PROJECT_ID}"

gcloud services enable \
  run.googleapis.com \
  artifactregistry.googleapis.com \
  cloudbuild.googleapis.com \
  firestore.googleapis.com \
  storage.googleapis.com \
  pubsub.googleapis.com \
  secretmanager.googleapis.com \
  logging.googleapis.com \
  firebase.googleapis.com \
  generativelanguage.googleapis.com \
  drive.googleapis.com \
  gmail.googleapis.com \
  sheets.googleapis.com \
  docs.googleapis.com \
  calendar-json.googleapis.com

gcloud iam service-accounts describe "${SA_EMAIL}" >/dev/null 2>&1 || \
  gcloud iam service-accounts create "${SA_NAME}" --display-name="ANIKA Google Bridge Cloud Run SA"

for ROLE in roles/datastore.user roles/storage.objectAdmin roles/pubsub.publisher roles/secretmanager.secretAccessor roles/logging.logWriter; do
  gcloud projects add-iam-policy-binding "${PROJECT_ID}" \
    --member="serviceAccount:${SA_EMAIL}" \
    --role="${ROLE}" >/dev/null
done

for SECRET_NAME in anika-gemini-api-key anika-explicit-auth-secret anika-workspace-client-secret anika-workspace-refresh-token; do
  gcloud secrets describe "${SECRET_NAME}" >/dev/null 2>&1 || \
    gcloud secrets create "${SECRET_NAME}" --replication-policy="automatic"
done

gcloud pubsub topics describe "${PUBSUB_TOPIC}" >/dev/null 2>&1 || \
  gcloud pubsub topics create "${PUBSUB_TOPIC}"

gcloud pubsub subscriptions describe "${PUBSUB_TOPIC}-dlq" >/dev/null 2>&1 || \
  gcloud pubsub subscriptions create "${PUBSUB_TOPIC}-dlq" --topic="${PUBSUB_TOPIC}"

gcloud artifacts repositories describe "${REPO_NAME}" --location="${REGION}" >/dev/null 2>&1 || \
  gcloud artifacts repositories create "${REPO_NAME}" --repository-format=docker --location="${REGION}"

IMAGE_URI="${REGION}-docker.pkg.dev/${PROJECT_ID}/${REPO_NAME}/${SERVICE_NAME}:latest"
gcloud builds submit --tag "${IMAGE_URI}" "$(dirname "$0")"

gcloud run services replace "$(dirname "$0")/cloudrun.service.yaml" --region="${REGION}"
gcloud run services add-iam-policy-binding "${SERVICE_NAME}" \
  --region="${REGION}" \
  --member="allUsers" \
  --role="roles/run.invoker"

SERVICE_URL="$(gcloud run services describe "${SERVICE_NAME}" --region="${REGION}" --format="value(status.url)")"
echo "=== ANIKA Google Bridge Deployed: ${SERVICE_URL} ==="
curl -fsS "${SERVICE_URL}/health"
echo ""
