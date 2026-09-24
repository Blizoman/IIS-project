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

- setup VUE + add to docker etc idk how it works
- setup editorconfig
- setup readme files to it
- setup makefile
- setup gitignore
- VUE login: `axios.post(url, {nickname, password}, { withCredentials: true })`
- use `credentials: 'include'` everywhere
- update app.cors.allowed-origin=http://localhost:5173 i application.properties

- write into frontend/src/

### BE

- User management
- spring security
- public endpoints
- controllers
- seed

### Kiko

- `scripts/deployRpi_xvaljek00.sh` is plain file - fill in your RPi host/dir, inspire by `deployRpi_xpruzir00.sh`
- `make docker-up LOGIN=xvaljek00` to run your own stack locally

### miscs

- ERD
- USE-CASE
- in which program we did it previously?
- kiko setup for RPI

---

<img src="docs/logo.png" width="33%" align="right" alt="logo" />
