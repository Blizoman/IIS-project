.PHONY: firstSetup up down logs deploy-rpi-xpruzir00 deploy-rpi-xvaljek00

##################### VALUES #####################
##################################################
################## FIRST SETUP ###################

firstSetup:
	@scripts/installGitHooks.sh

################## FIRST SETUP ###################
##################################################
##################### DOCKER #####################

docker-up:
	backend/gradlew -p backend bootJar
	docker compose -f docker/docker-compose.yml up -d --build

docker-down:
	docker compose -f docker/docker-compose.yml down

docker-clear:
	docker compose -f docker/docker-compose.yml down -v

docker-logs:
	docker compose -f docker/docker-compose.yml logs -f be

##################### DOCKER #####################
##################################################
##################### DEPLOY #####################

deploy-rpi-xpruzir00:
	@scripts/deployRpi_xpruzir00.sh

deploy-rpi-xvaljek00:
	@scripts/deployRpi_xvaljek00.sh

##################### DEPLOY #####################
##################################################
