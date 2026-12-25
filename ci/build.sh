set -euo pipefail
images=()
for service in backend nginx; do
  image=ghcr.io/${GITHUB_REPOSITORY,,}-$service:$GITHUB_SHA
  file=Dockerfile
  if [[ $service == nginx ]]; then file=nginx/Dockerfile; fi
  args=(--load --build-arg "REVISION=$GITHUB_SHA" -t "$image" -f "$file")
  start=$(date +%s%3N)
  docker buildx build --no-cache "${args[@]}" .
  middle=$(date +%s%3N)
  docker buildx build "${args[@]}" .
  stop=$(date +%s%3N)
  echo "::notice title=$service::cold_ms=$((middle-start)) warm_ms=$((stop-middle))"
  images+=("$image")
done
docker save -o /tmp/release.tar "${images[@]}"
