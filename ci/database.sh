set -euo pipefail
export POSTGRES_USER=selab POSTGRES_DB=selab
POSTGRES_PASSWORD=$(openssl rand -hex 20)
export POSTGRES_PASSWORD
echo "::add-mask::$POSTGRES_PASSWORD"
docker compose up -d --wait --wait-timeout 90 db
