# API design

TODO: document better

---

## User

| Method | Endpoint            | Role   | Purpose                |
| ------ | ------------------- | ------ | ---------------------- |
| GET    | `/user/me`          | auth   | own profile            |
| GET    | `/user/{id}`        | anyone | public profile + stats |
| POST   | `/user/register`    | anyone | register - **done**    |
| POST   | `/user/login`       | anyone | login - **done**       |
| POST   | `/user/logout`      | auth   | logout - **done**      |
| PUT    | `/user/me/nickname` | auth   | change own nickname    |
| PUT    | `/user/me/password` | auth   | change own password    |

## UserAsAdmin

| Method | Endpoint                  | Role  | Purpose           |
| ------ | ------------------------- | ----- | ----------------- |
| GET    | `/user/getAll`            | admin | list users        |
| PUT    | `/user/{id}/activate`     | admin | activate user     |
| PUT    | `/user/{id}/deactivate`   | admin | deactivate user   |
| PUT    | `/user/{id}/make-admin`   | admin | grant admin role  |
| PUT    | `/user/{id}/remove-admin` | admin | remove admin role |

---

## Tournament

| Method | Endpoint                           | Role          | Purpose                                                   |
| ------ | ---------------------------------- | ------------- | --------------------------------------------------------- |
| GET    | `/tournament/getAll`               | anyone        | browse/filter (sport, state, date)                        |
| GET    | `/tournament/{id}`                 | anyone        | detail incl participants, results                         |
| GET    | `/tournament/{id}/matches`         | anyone        | bracket/schedule                                          |
| POST   | `/tournament/create`               | registered    | create - creator becomes tournament admin                 |
| POST   | `/tournament/{id}/generateMatches` | creator       | draw round 1 randomly, later rounds from previous winners |
| PUT    | `/tournament/{id}/description`     | creator       | edit description                                          |
| PUT    | `/tournament/{id}/prize`           | creator       | edit prize                                                |
| PUT    | `/tournament/{id}/schedule`        | creator       | edit start/end date                                       |
| PUT    | `/tournament/{id}/approve`         | admin         | approve tournament                                        |
| PUT    | `/tournament/{id}/start`           | creator       | lock registrations, generate bracket                      |
| DELETE | `/tournament/{id}`                 | creator/admin | cancel                                                    |

_`generateMatches` = the bracket ("spider") generation: round 1 assigned at random among
approved participants, each following round built from the winners of the previous one_

---

## Participant

| Method | Endpoint                              | Role                  | Purpose                |
| ------ | ------------------------------------- | --------------------- | ---------------------- |
| GET    | `/tournament/{id}/getAllParticipants` | anyone                | list participants      |
| POST   | `/tournament/{id}/addParticipant`     | registered/team admin | register self or team  |
| PUT    | `/participant/{id}/approve`           | tournament creator    | approve entrant        |
| PUT    | `/participant/{id}/deactivate`        | creator/self          | withdraw/reject (soft) |

---

## Team

| Method | Endpoint                | Role       | Purpose                             |
| ------ | ----------------------- | ---------- | ----------------------------------- |
| GET    | `/team/getAll`          | anyone     | browse teams                        |
| GET    | `/team/{id}`            | anyone     | detail + roster                     |
| POST   | `/team/create`          | registered | create - creator becomes team admin |
| PUT    | `/team/{id}/name`       | team admin | rename                              |
| PUT    | `/team/{id}/logo`       | team admin | change logo                         |
| PUT    | `/team/{id}/deactivate` | team admin | deactivate team (soft, was delete)  |

---

## TeamMember

| Method | Endpoint                                 | Role       | Purpose                          |
| ------ | ---------------------------------------- | ---------- | -------------------------------- |
| GET    | `/team/{id}/members`                     | anyone     | list roster                      |
| POST   | `/team/{id}/members`                     | team admin | add member                       |
| PUT    | `/team/{id}/members/{userId}/deactivate` | team admin | remove member (soft, was delete) |

---

## Match

| Method | Endpoint                   | Role               | Purpose                                             |
| ------ | -------------------------- | ------------------ | --------------------------------------------------- |
| GET    | `/match/{id}`              | anyone             | match detail                                        |
| GET    | `/match/{id}/participants` | anyone             | the two competing sides                             |
| GET    | `/match/mine`              | player             | matches for logged-in user's own participants/teams |
| PUT    | `/match/{id}/state`        | tournament creator | set match state                                     |
| PUT    | `/match/{id}/schedule`     | tournament creator | set start/end date                                  |

---

## Point

| Method | Endpoint             | Role               | Purpose                  |
| ------ | -------------------- | ------------------ | ------------------------ |
| GET    | `/match/{id}/points` | anyone             | view result              |
| POST   | `/match/{id}/point`  | tournament creator | submit one score entry   |
| DELETE | `/point/{id}`        | tournament creator | remove wrong score entry |
