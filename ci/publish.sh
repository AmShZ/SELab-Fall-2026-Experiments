set -euo pipefail
docker load -i /tmp/release.tar
for service in backend nginx; do
  name=ghcr.io/${GITHUB_REPOSITORY,,}-$service
  docker tag "$name:$GITHUB_SHA" "$name:latest"
  docker push "$name:$GITHUB_SHA"
  docker push "$name:latest"
  digest=$(docker buildx imagetools inspect "$name:latest" --format '{{json .Manifest}}' | jq -r .digest)
  echo "::notice title=Registry::$name tags $GITHUB_SHA latest $digest"
done
