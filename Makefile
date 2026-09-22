.PHONY: firstSetup up down logs deploy-rpi-xpruzir00 deploy-rpi-xvaljek00

firstSetup:
	@scripts/installGitHooks.sh

up:
	backend/gradlew -p backend bootJar
	docker compose -f docker/docker-compose.yml up -d --build

down:
	docker compose -f docker/docker-compose.yml down

logs:
	docker compose -f docker/docker-compose.yml logs -f be

deploy-rpi-xpruzir00:
	@scripts/deployRpi_xpruzir00.sh

deploy-rpi-xvaljek00:
	@scripts/deployRpi_xvaljek00.sh
