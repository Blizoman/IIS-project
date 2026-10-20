.PHONY: firstSetup docker-up docker-down docker-clear docker-logs deploy-rpi-xpruzir00 deploy-rpi-xvaljek00 uploadToEva dev-be dev-fe dev-stop zip

-include docker/.env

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
	@cd scripts && ./uploadIndexToEva.sh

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
###################### ZIP #######################

zip:
	rm -f ~/Downloads/xpruzir00.zip
	zip -r xpruzir00.zip \
		docs/doc.html \
		docs/usecase_diagram.png \
		docs/database_diagram.png \
		backend \
		frontend \
		docker \
		Makefile \
		-x "*/node_modules/*" \
		-x "*/build/*" \
		-x "*/.gradle/*" \
		-x "*/dist/*" \
		-x "*/.idea/*" \
		-x "*/.kotlin/*" \
		-x "*/.claude/*" \
		-x "*/.vscode/*" \
		-x "*.gitignore" \
		-x "*.dockerignore" \
		-x "*.gitattributes" \
		-x docker/.env \
		-x backend/local.properties \
		-x "frontend/homepageidea*" \
		-x frontend/TODO.md
	mv xpruzir00.zip ~/Downloads/

###################### ZIP #######################
##################################################
