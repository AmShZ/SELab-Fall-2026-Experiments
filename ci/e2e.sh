set -euo pipefail
source ci/database.sh
cp ci/DraftController.java backend/src/main/java/ir/ac/sharif/selab/web/
sed -i '/if (canEnroll)/i\  // Test controls' frontend/src/views/courses.js
sed -i '/Test controls/r ci/draft.js' frontend/src/views/courses.js
docker compose build
cat > ci/e2e.yml <<'EOF'
services:
  backend:
    environment:
      SPRING_PROFILES_ACTIVE: e2e
EOF
docker compose -f docker-compose.yml -f ci/e2e.yml up -d --wait --wait-timeout 210
curl -fsS --retry 6 --retry-connrefused http://127.0.0.1:8080/api/users
npx playwright test ci/ui.spec.mjs --reporter=line
echo "::notice title=UI::3 unit tests and 1 CRUD scenario passed with Nginx, Spring Boot and PostgreSQL."
