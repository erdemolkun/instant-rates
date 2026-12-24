#!/usr/bin/env bash
# One-time Google Cloud setup so GitHub Actions can deploy the rates server to Cloud Run.
# Run it in Cloud Shell (console.cloud.google.com, the >_ button) on a project with billing:
#
#   bash setup-gcp.sh PROJECT_ID
#
# It is safe to run again. It creates:
# - an Artifact Registry repository for the server's images, keeping the 3 newest;
# - a service account the server runs as, with no permissions;
# - a service account GitHub Actions deploys as, which only this repository's workflows can use,
#   through Workload Identity Federation: no key is created or stored anywhere;
# - permission for that account to upload releases to Firebase App Distribution
#   (docs/releasing.md);
# - a monthly budget of 1 (in the billing account's currency) that emails the billing admins at
#   50% and 100%.
# At the end it prints the three repository variables to add in GitHub.
set -euo pipefail

PROJECT_ID=${1:?usage: bash setup-gcp.sh PROJECT_ID}
GITHUB_REPO=${GITHUB_REPO:-erdemolkun/instant-rates}
REGION=europe-west1

gcloud config set project "$PROJECT_ID" >/dev/null
PROJECT_NUMBER=$(gcloud projects describe "$PROJECT_ID" --format='value(projectNumber)')
BILLING_ACCOUNT=$(gcloud billing projects describe "$PROJECT_ID" --format='value(billingAccountName)')
if [ -z "$BILLING_ACCOUNT" ]; then
  echo "Billing is not enabled for $PROJECT_ID. Link a billing account in the console first." >&2
  exit 1
fi

echo "Enabling the APIs..."
gcloud services enable run.googleapis.com artifactregistry.googleapis.com iam.googleapis.com \
  iamcredentials.googleapis.com sts.googleapis.com billingbudgets.googleapis.com \
  firebaseappdistribution.googleapis.com

echo "Image repository..."
if ! gcloud artifacts repositories describe rates --location="$REGION" >/dev/null 2>&1; then
  gcloud artifacts repositories create rates --repository-format=docker --location="$REGION" \
    --description="Rates server images"
fi
POLICY=$(mktemp)
cat > "$POLICY" <<'JSON'
[
  {"name": "keep-newest", "action": {"type": "Keep"}, "mostRecentVersions": {"keepCount": 3}},
  {"name": "delete-older", "action": {"type": "Delete"}, "condition": {"olderThan": "1d"}}
]
JSON
gcloud artifacts repositories set-cleanup-policies rates --location="$REGION" --policy="$POLICY" --no-dry-run >/dev/null

echo "Service accounts..."
RUNTIME_SA="rates-server@$PROJECT_ID.iam.gserviceaccount.com"
DEPLOYER_SA="rates-deployer@$PROJECT_ID.iam.gserviceaccount.com"
gcloud iam service-accounts describe "$RUNTIME_SA" >/dev/null 2>&1 ||
  gcloud iam service-accounts create rates-server --display-name="Rates server (Cloud Run)"
gcloud iam service-accounts describe "$DEPLOYER_SA" >/dev/null 2>&1 ||
  gcloud iam service-accounts create rates-deployer --display-name="Rates server deployer (GitHub Actions)"
for role in roles/run.admin roles/artifactregistry.writer roles/firebaseappdistro.admin; do
  gcloud projects add-iam-policy-binding "$PROJECT_ID" --member="serviceAccount:$DEPLOYER_SA" \
    --role="$role" --condition=None >/dev/null
done
# Deploying a service that runs as the runtime account needs permission to act as it.
gcloud iam service-accounts add-iam-policy-binding "$RUNTIME_SA" --member="serviceAccount:$DEPLOYER_SA" \
  --role=roles/iam.serviceAccountUser >/dev/null

echo "GitHub Actions sign-in (Workload Identity Federation)..."
gcloud iam workload-identity-pools describe github --location=global >/dev/null 2>&1 ||
  gcloud iam workload-identity-pools create github --location=global --display-name="GitHub Actions"
gcloud iam workload-identity-pools providers describe instant-rates --location=global \
  --workload-identity-pool=github >/dev/null 2>&1 ||
  gcloud iam workload-identity-pools providers create-oidc instant-rates --location=global \
    --workload-identity-pool=github --display-name="instant-rates" \
    --issuer-uri="https://token.actions.githubusercontent.com" \
    --attribute-mapping="google.subject=assertion.sub,attribute.repository=assertion.repository" \
    --attribute-condition="assertion.repository == '$GITHUB_REPO'"
gcloud iam service-accounts add-iam-policy-binding "$DEPLOYER_SA" --role=roles/iam.workloadIdentityUser \
  --member="principalSet://iam.googleapis.com/projects/$PROJECT_NUMBER/locations/global/workloadIdentityPools/github/attribute.repository/$GITHUB_REPO" \
  >/dev/null

echo "Budget alert..."
# The amount must be in the billing account's currency; 1 of it alerts on almost any charge.
ACCOUNT_ID=${BILLING_ACCOUNT#billingAccounts/}
CURRENCY=$(gcloud billing accounts describe "$ACCOUNT_ID" --format='value(currencyCode)' 2>/dev/null || true)
if gcloud billing budgets list --billing-account="$ACCOUNT_ID" --format='value(displayName)' 2>/dev/null |
  grep -qx "Rates server"; then
  echo "The budget alert exists."
elif ! gcloud billing budgets create --billing-account="$ACCOUNT_ID" \
  --display-name="Rates server" --budget-amount="1${CURRENCY:-USD}" \
  --filter-projects="projects/$PROJECT_ID" \
  --threshold-rule=percent=0.5 --threshold-rule=percent=1.0; then
  echo "Warning: the budget alert could not be created. The rest of the setup is done; add one" >&2
  echo "in the console under Billing > Budgets & alerts if you want it." >&2
fi

cat <<DONE

Done. In GitHub, open the repository's Settings > Secrets and variables > Actions > Variables,
and add these three repository variables (they are not secrets):

  GCP_PROJECT_ID                   $PROJECT_ID
  GCP_WORKLOAD_IDENTITY_PROVIDER   projects/$PROJECT_NUMBER/locations/global/workloadIdentityPools/github/providers/instant-rates
  GCP_SERVICE_ACCOUNT              $DEPLOYER_SA

Then run the "Deploy server" workflow from the Actions tab. The server will be at
https://rates-$PROJECT_NUMBER.$REGION.run.app
DONE
