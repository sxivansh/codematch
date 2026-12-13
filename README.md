# CodeMatch

Developers swipe on each other's profiles and are matched when both say yes.

## Services

| Module | Job |
|---|---|
| `gateway` | Single entry point (Spring Cloud Gateway), sign-in rate limit with Redis |
| `discovery` | Eureka service registry |
| `user-service` | Registration, sign-in (BCrypt, JWT), profiles |
| `matching-service` | Swipes and matches |
| `notification-service` | Match notifications |
| `common` | Events and the token check every service uses |
| `demo-app` | The same service code in one JVM, for the live demo |

Events: `user.registered`, `swipe.created`, `match.created`. Each service owns its own PostgreSQL database.

## Run all services

    cp .env.example .env      # then fill in the two values
    docker compose up --build

Open http://localhost:8080.

## Run the single-app demo

    mvn package -DskipTests
    java -jar demo-app/target/demo-app-1.0.0-exec.jar

The demo uses an in-memory database and in-process events instead of PostgreSQL and Kafka, so it fits free hosting.
Profiles you can swipe on are invented samples, and data is lost on restart.

## Test

    bash test.sh http://localhost:8080    # needs a fresh database

## Not included yet

Social sign-in (Google/GitHub), photo upload, HTTPS termination and automated unit tests.
