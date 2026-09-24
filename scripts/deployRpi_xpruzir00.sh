#!/usr/bin/env bash
set -euo pipefail

RPI_HOST="self.rp"
RPI_DIR="/mnt/disk1/Docker/IIS"

cd "$(dirname "$0")/.."

echo "==> Building backend jar"
backend/gradlew -p backend bootJar

echo "==> Uploading to $RPI_HOST:$RPI_DIR"
ssh "$RPI_HOST" "mkdir -p '$RPI_DIR/docker' '$RPI_DIR/backend/build/libs'"
scp docker/docker-compose.xpruzir00.yml docker/Dockerfile_BE docker/.env "$RPI_HOST:$RPI_DIR/docker/"
scp backend/build/libs/*.jar "$RPI_HOST:$RPI_DIR/backend/build/libs/"

echo "==> Starting on RPi"
ssh "$RPI_HOST" "cd '$RPI_DIR' && sudo docker compose --env-file docker/.env -f docker/docker-compose.xpruzir00.yml up -d --build"

echo "==> Health check"
for i in $(seq 1 30); do
	response="$(ssh "$RPI_HOST" "curl -sf http://localhost:8080/ping" 2>/dev/null || true)"
	if [ "$response" = "pong" ]; then
		echo "==> OK - BE is up"
		exit 0
	fi
	sleep 2
done
echo "!! Health check failed - check: ssh $RPI_HOST 'cd $RPI_DIR && sudo docker compose logs be'"
exit 1
