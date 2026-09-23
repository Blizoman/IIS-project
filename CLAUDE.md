Our work plan:
- first week: setup repo, do backend
- second week: do frontend

in docs is ASSIGNMENT.md, check it.
Keep code simple. Dont commit yourself, all commits will be done by us.
We are working 3 people on this: xpruzir00 xblizna00 xvaljek00
We dont need tests
This is school project

## Backend conventions

Package per table under `sections/<table>/`, everything about that table lives there:
- entity class (JPA `@Entity`)
- `<Table>Repository.kt` (`JpaRepository`)
- `<Table>Controller.kt` (or several controllers, e.g. `user/` has both `UserController` and
  `AuthController`)
- `BodyClasses.kt` - all request/response DTOs for that section's endpoints, one file, not spread
  across controllers or inlined
- enums owned by that table live in that package too (e.g. `ParticipantType` in `tournament/`,
  `MatchState` in `match/`)

`config/` holds cross-cutting, table-agnostic stuff only:
- `ApiUrls.kt` - path constants, one nested object per section (mirrors `sections/`) plus `Miscs`
- `ColumnMaxSize.kt` - varchar length constants, one nested object per section
- `SecurityConfig.kt`, `AuthExtensions.kt` - security wiring and small extension functions

DTOs never bind directly to entities - always a dedicated request class exposing only what the
client should be able to set (never `id`, generated timestamps, or security-sensitive fields like
`isAdmin`)
