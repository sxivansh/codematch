# CodeMatch

Developers swipe on each other's profiles and are matched when both say yes.

## Services

| Module | Job |
|---|---|
| `gateway` | Single entry point (Spring Cloud Gateway), sign-in rate limit with Redis |
| `discovery` | Eureka service registry |
| `user-service` | Guest accounts (BCrypt, JWT), GitHub sign-in (OAuth2), profiles, hide/report, match emails |
| `matching-service` | Swipes and matches |
| `notification-service` | Match notifications |
| `common` | Events and the token check every service uses |
| `demo-app` | The same service code in one JVM, for the live demo |

Events: `user.registered`, `swipe.created`, `match.created`. Each service owns its own PostgreSQL database.

## Run all services

    cp .env.example .env      # then fill in the database password and JWT secret
    docker compose up --build

Open http://localhost:8080.

## Run the single-app demo

    mvn package -DskipTests
    java -jar demo-app/target/demo-app-1.0.0-exec.jar

The demo uses in-process events instead of Kafka, so it fits free hosting. Without database settings it keeps
data in memory and loses it on restart.

## Test

    bash test.sh http://localhost:8080    # needs a fresh database

## Who sees whom

- People who sign in with GitHub and have a public repository see each other and the sample profiles.
- Guest accounts see only the invented sample profiles and are never shown to anyone.
- "Hide" removes two people from each other. Reports from three GitHub users remove a profile for everyone.
- Email addresses are never part of a profile. Match emails are off until the person turns them on.

## Settings (all optional for the single-app demo)

| Variable | What it does |
|---|---|
| `GITHUB_CLIENT_ID`, `GITHUB_CLIENT_SECRET` | Turns on GitHub sign-in. Callback URL: `<your address>/login/oauth2/code/github` |
| `DB_URL`, `DB_USER`, `DB_PASSWORD` | PostgreSQL, e.g. `jdbc:postgresql://host/db?sslmode=require` |
| `JWT_SECRET` | At least 32 characters; keeps people signed in across restarts |
| `BREVO_API_KEY`, `MAIL_FROM` | Turns on match emails; `MAIL_FROM` must be a sender verified in Brevo |
| `APP_URL` | Public address, used in match emails |

## Limits

Other developer profile links are typed in by the person and are not verified. A person who deletes their account
and signs in again starts with no reports. There is no admin screen, no photo upload and no automated unit tests.
