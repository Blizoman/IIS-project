.PHONY: firstSetup up down logs deploy-rpi-xpruzir00 deploy-rpi-xvaljek00

include docker/.env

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
	docker compose --env-file docker/.env -f docker/docker-compose.$(LOGIN).yml up -d --build

docker-down:
	docker compose --env-file docker/.env -f docker/docker-compose.$(LOGIN).yml down

docker-clear:
	docker compose --env-file docker/.env -f docker/docker-compose.$(LOGIN).yml down -v

docker-logs:
	docker compose --env-file docker/.env -f docker/docker-compose.$(LOGIN).yml logs -f be

##################### DOCKER #####################
##################################################
##################### DEPLOY #####################

deploy-rpi-xpruzir00:
	@scripts/deployRpi_xpruzir00.sh

deploy-rpi-xvaljek00:
	@scripts/deployRpi_xvaljek00.sh

##################### DEPLOY #####################
##################################################
