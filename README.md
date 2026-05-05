# classrollcall

Web app for taking and tracking class attendance, originally built for
AGU coursework. Teachers manage sections and lessons and record student
attendance through a browser dashboard; admins manage users and view
aggregated data.

## Features

- Teacher login with JWT and Redis-backed sessions
- Sections, lessons, students and teacher management
- Attendance recording per lesson
- Admin dashboard
- Static HTML/JS frontend served from `src/main/resources/static`
- MySQL persistence

## Tech Stack

- Spring Boot, Java 21
- MySQL
- Redis (sessions)
- JJWT
- Apache HttpClient
- Lombok

## Configuration

Set in `src/main/resources/application.properties`:

- `spring.datasource.*` — MySQL connection
- `spring.data.redis.*` — Redis connection
- JWT secret and any related app properties

Sessions time out after 30 minutes by default.

## Run

```
./mvnw spring-boot:run
```

## Build

```
./mvnw clean package
```

The packaged JAR will be in `target/`.
