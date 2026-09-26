# IIS viherni tim

## ⚠️ Setup

`make firstSetup`: run this right after you clone repo, it will install formatting precommit

### Development

> need to have `JAVA` in `PATH` (`sudo apt install openjdk-21-jdk`)
>
> need `node`/`npm` installed

Run `make dev-be` to start DB+BE and keep terminal running. When you close terminal or stop it, BE+DB will shut down too.

Run (in other terminal) `make dev-fe` for hot reload, keep it running same as _dev-be_

## Structure

| folder   | explanation                         | used technology                     |
| -------- | ----------------------------------- | ----------------------------------- |
| backend  | API + DB                            | Kotlin, SpringBoot, PostgreSQL      |
| docker   | Docker compose + dockerfiles        | Docker, yml                         |
| docs     | diagrams, assignment, documentation | Mermaid or something, markdown, ... |
| frontend | Frontend                            | Vue                                 |
| scripts  | helper scripts                      | bash, docker?                       |

## Makefile rules

`firstSetup`: already mentioned earlier
`docker-up`: Starts all containers
`docker-down`: Stops all containers
`docker-clear`: Stops all containers + clears them
`docker-logs`: Shows logs

`deploy-rpi-xpruzir00`: **Can be only run by xpruzir00**, uploads to his RPI
`deploy-rpi-xvaljek00`: **Can be only run by xvaljek00**, uploads to his RPI

---

## ⚠️ TODOS

### UI

- write into frontend/src/
- VUE login: `axios.post(url, {nickname, password}, { withCredentials: true })`
- use `credentials: 'include'` everywhere

### BE

- setup `application-prod.properties` with prod `app.cors.allowed-origin` + activate via
  `SPRING_PROFILES_ACTIVE=prod` in RPI compose files
- update app.cors.allowed-origin=http://localhost:5173 in application.properties

### miscs

- ERD
- USE-CASE
- kiko setup for RPI
- docs, README
- zip

---

<img src="docs/logo.png" width="33%" align="right" alt="logo" />
