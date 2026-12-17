#!/usr/bin/env bash
set -euo pipefail

project=selab5-verify
export LAB_PORT=18082
export NGINX_POLICY=round_robin
compose=(docker compose --env-file .env.example -p "$project")
check() {
  python3 scripts/check-docker.py "$1" --port "$LAB_PORT" "${@:2}"
}

h2_pid=
cache_dir=
cleanup() {
  if [[ -n "$h2_pid" ]]; then kill "$h2_pid" 2>/dev/null || true; fi
  if [[ -n "$cache_dir" ]]; then rm -rf -- "$cache_dir"; fi
  "${compose[@]}" down -v >/dev/null 2>&1 || true
}
trap cleanup EXIT

start_h2() {
  java -Xmx192m -jar backend/target/selab-0.1.0.jar --server.port=18081 >/tmp/selab5-h2.log 2>&1 &
  h2_pid=$!
  for _ in {1..45}; do
    if curl -fsS http://127.0.0.1:18081/actuator/health >/dev/null 2>&1; then return; fi
    sleep 1
  done
  cat /tmp/selab5-h2.log >&2
  return 1
}

echo '=== H2, no Docker ==='
start_h2
python3 scripts/check-docker.py scenario --port 18081 --code H2CHECK1
python3 scripts/check-docker.py present --port 18081 --code H2CHECK1
kill "$h2_pid"
wait "$h2_pid" || true
h2_pid=
start_h2
python3 scripts/check-docker.py present --port 18081 --code H2CHECK1
kill "$h2_pid"
wait "$h2_pid" || true
h2_pid=

echo '=== Images and startup ==='
docker build --tag selab-backend:single --file Dockerfile.single . >&2
"${compose[@]}" config --quiet
"${compose[@]}" up -d --build --wait --wait-timeout 180 >&2
docker image inspect selab-backend:single selab-backend:multi --format '{{index .RepoTags 0}} {{.Size}} bytes'
cache_dir=$(mktemp -d /tmp/selab5-cache.XXXXXX)
cp -a Dockerfile .dockerignore backend frontend "$cache_dir/"
printf '\n<!-- change only the application layer -->\n' >> "$cache_dir/frontend/index.html"
docker build --progress=plain --tag selab-backend:cache-proof "$cache_dir" >"$cache_dir/build.log" 2>&1
grep -A1 -E 'RUN chmod|COPY frontend|RUN ./mvnw -B -DskipTests package' "$cache_dir/build.log"

echo '=== PostgreSQL and network isolation ==='
"${compose[@]}" exec -T backend curl -fsS http://127.0.0.1:8080/actuator/health
echo
backend=$("${compose[@]}" ps -q backend)
db=$("${compose[@]}" ps -q db)
nginx=$("${compose[@]}" ps -q nginx)
docker inspect "$backend" --format 'user={{.Config.User}} memory={{.HostConfig.Memory}} cpu={{.HostConfig.NanoCpus}} health={{.State.Health.Status}} networks={{range $name, $value := .NetworkSettings.Networks}}{{$name}} {{end}}'
docker inspect "$db" --format 'db ports={{json .NetworkSettings.Ports}} networks={{range $name, $value := .NetworkSettings.Networks}}{{$name}} {{end}}'
docker inspect "$nginx" --format 'nginx user={{.Config.User}} networks={{range $name, $value := .NetworkSettings.Networks}}{{$name}} {{end}}'
check scenario --code PGKEEP
check present --code PGKEEP
"${compose[@]}" down
"${compose[@]}" up -d --wait --wait-timeout 180
echo 'After down and up:'
check present --code PGKEEP
"${compose[@]}" down -v
"${compose[@]}" up -d --wait --wait-timeout 180
echo 'After down -v and up:'
check present --code PGKEEP

echo '=== Nginx headers and rate limiting ==='
check headers
check rate
sleep 3

echo '=== Round-robin on three backend instances ==='
"${compose[@]}" up -d --scale backend=3 --wait --wait-timeout 180
sleep 5
check spread
check mixed

echo '=== Least connections, same requests ==='
NGINX_POLICY=least_conn "${compose[@]}" up -d --no-deps --force-recreate nginx
sleep 5
check mixed

echo '=== Data written on replica 1, read on replica 2 ==='
one=$("${compose[@]}" exec -T --index 1 backend hostname)
two=$("${compose[@]}" exec -T --index 2 backend hostname)
created=$("${compose[@]}" exec -T --index 1 backend curl -fsS \
    -H 'X-Demo-User-Id: 1' -H 'Content-Type: application/json' \
    --data '{"code":"REPLICA5","title":"Shared state verification"}' \
    http://127.0.0.1:8080/api/courses)
id=$(python3 -c 'import json,sys; print(json.load(sys.stdin)["id"])' <<<"$created")
"${compose[@]}" exec -T --index 1 backend curl -fsS \
    -H 'X-Demo-User-Id: 1' -X POST "http://127.0.0.1:8080/api/courses/$id/publish" >/dev/null
readback=$("${compose[@]}" exec -T --index 2 backend curl -fsS \
    -H 'X-Demo-User-Id: 3' "http://127.0.0.1:8080/api/courses/$id")
printf 'Source %s, reader %s: %s\n' "$one" "$two" "$readback"

echo '=== With one replica stopped ==='
victim=$("${compose[@]}" ps -q backend | head -n1)
docker stop "$victim"
check spread
sleep 4
check spread
echo 'Representative access log:'
"${compose[@]}" logs --no-log-prefix --tail 3 nginx
