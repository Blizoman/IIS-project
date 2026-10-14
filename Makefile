.PHONY: firstSetup docker-up docker-down docker-clear docker-logs deploy-rpi-xpruzir00 deploy-rpi-xvaljek00 uploadToEva dev-be dev-fe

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

uploadToEva:
	@cd scripts && ./uploadIndedxToEva.sh

##################### DEPLOY #####################
##################################################
###################### DEV #######################

dev-be: dev-stop
	docker compose --env-file docker/.env -f docker/docker-compose.xpruzir00.yml up -d --wait iis-db
	trap '$(MAKE) dev-stop' EXIT INT TERM; \
	SPRING_DATASOURCE_URL=jdbc:postgresql://localhost:5432/iis_db \
	SPRING_DATASOURCE_USERNAME=iis_db_username \
	SPRING_DATASOURCE_PASSWORD=viherni_tim \
	backend/gradlew -p backend bootRun

dev-fe:
	cd frontend && npm install && npm run dev

dev-stop:
	docker compose --env-file docker/.env -f docker/docker-compose.xpruzir00.yml down iis-be iis-db

###################### DEV #######################
##################################################
