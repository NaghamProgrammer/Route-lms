# Route LMS

Backend of a learning platform for Route Academy. Admins publish courses and open cohorts, students enroll and complete lessons, instructors grade assignments, and the system issues certificates that anyone can verify.

The system is made of two Spring Boot services, an Oracle database and a Redis cache, all running in Docker:

- **lms-service** (port 8080): users, authentication, courses, cohorts, enrollment, lesson progress, assignments, grading, certificates and reports.
- **notification-service** (port 8081): stores notifications (enrolled, graded, certificate issued) and lets each user read their own.

**Deployed Swagger UI:** https://miniature-space-barnacle-69vrvvr74x9w2rvvp-8080.app.github.dev/swagger-ui.html

## Demo

[![Watch the Demo](https://img.youtube.com/vi/WRWLEQvHZGA/maxresdefault.jpg)](https://youtu.be/WRWLEQvHZGA)

## Tech stack

Java 21 · Spring Boot 4.2 · Maven · Spring Web · Spring Data JPA (Hibernate) · Oracle Database Free (`ojdbc11`) · Spring Security with BCrypt and stateless JWT (jjwt) · Spring Cache with Redis · Bean Validation · Spring AOP · Lombok · SLF4J · springdoc OpenAPI (Swagger UI) · JUnit 5 and Mockito · Docker and Docker Compose · GitHub Actions

## Architecture

```mermaid
flowchart LR
    C["Clients<br/>Swagger UI / Postman<br/>JWT on every request"]
    L["lms-service :8080<br/>security, REST, services, JPA"]
    N["notification-service :8081<br/>own schema, validates the same JWT"]
    O[("Oracle Database Free<br/>schema lms + schema notify")]
    R[("Redis<br/>course cache, 10 min")]
    C -->|all business calls| L
    C -->|read own notifications| N
    L -->|"HTTP + X-Internal-Key<br/>after commit, background thread"| N
    L --> O
    L --> R
    N --> O
```

- Clients talk to **lms-service** for everything except reading their notifications.
- lms-service sends each notification to notification-service over HTTP with a shared `X-Internal-Key`. The call happens **after the database transaction commits**, on a background virtual thread, with a 5-second timeout and at most 5 calls at the same time. If it fails, lms-service logs a warning and carries on.
- Each service owns its data ("database per service"): two Oracle users, `lms` and `notify_user`, each with its own schema in the same Oracle container. Neither service reads the other's tables.
- Both services validate the same JWT (same secret), so a user logs in once.

## Entity relationship diagram

![ERD](docs/ERD.png)

## Quick start

You need Docker (with Compose). Nothing else, and no `.env` file is required for a local run, because every setting has a local-only default.

```bash
git clone https://github.com/NaghamProgrammer/Route-lms.git
cd Route-lms
docker compose up --build
```

The first start takes several minutes: Maven libraries are downloaded while the images are built, and Oracle needs about two minutes to initialise its database (both services wait for it to become healthy).

| What | URL |
|---|---|
| lms-service Swagger UI | http://localhost:8080/swagger-ui.html |
| notification-service Swagger UI | http://localhost:8081/swagger-ui.html |

Use `docker compose down` to stop and `docker compose down -v` to also delete the database (a full reset).

### Seed data (dev profile only)

With the default `dev` profile, the first start creates sample data: 1 admin, 2 instructors, 5 students, 3 published courses with lessons, and 1 open cohort. All seeded users have the password **`Password1`**.

| Role | Emails |
|---|---|
| ADMIN | `admin@route.com` |
| INSTRUCTOR | `instructor1@route.com` (owns Java Fundamentals and Spring Boot Essentials), `instructor2@route.com` (owns SQL and Oracle Basics) |
| STUDENT | `student1@route.com` … `student5@route.com` |

### Using Swagger

1. Open `POST /api/v1/auth/login`, click **Try it out**, send `{"email":"admin@route.com","password":"Password1"}`.
2. Copy the `accessToken` value (without quotes), click **Authorize**, paste it and confirm. The word `Bearer` is added automatically.
3. The same token works on both services. Each Swagger page keeps its own Authorize state, so authorize on both.

## Environment variables

Copy `.env.example` to `.env` and fill it in to override the defaults. **On a real server, always provide your own values.** The `.env` file is never committed.

| Variable | Used by | Purpose |
|---|---|---|
| `ORACLE_PASSWORD` | Oracle | Password of the database administrator (SYS/SYSTEM) |
| `APP_USER`, `APP_USER_PASSWORD` | Oracle, lms-service | Database user and password of lms-service |
| `NOTIFY_DB_USER`, `NOTIFY_DB_PASSWORD` | Oracle, notification-service | Database user and password of notification-service (created by `docker/oracle-init`) |
| `JWT_SECRET` | both services | Secret that signs and verifies JWTs (at least 32 characters, identical in both) |
| `INTERNAL_API_KEY` | both services | Shared secret for calls between the two services (`X-Internal-Key`) |
| `SPRING_PROFILES_ACTIVE` | both services | `dev` (seed data, SQL logging) or `prod` |
| `CORS_ORIGIN` | lms-service | The one frontend origin allowed by CORS (default `http://localhost:3000`) |
| `BOOTSTRAP_ADMIN_EMAIL`, `BOOTSTRAP_ADMIN_PASSWORD` | lms-service | Optional. Creates the first admin on a fresh server when no admin exists (the `prod` profile has no seed data) |

Docker Compose sets these variables for the services itself (they are not part of `.env`): `DB_URL`, `DB_USER`, `DB_PASSWORD`, `REDIS_HOST` and `NOTIFICATION_URL`.

## Tests

19 automated tests:

| Test class | Tests | What it covers |
|---|---|---|
| `GradeCalculatorTest` | 8 | Grade calculator, written test-first (TDD): no submissions, a missing submission counts as 0, a late submission with penalty, rounding HALF_UP |
| `EnrollmentServiceTest` | 5 | One test for each of the four enrollment rules, plus the success case (Mockito) |
| `CourseControllerTest` | 4 | `@WebMvcTest` with the real security setup: 400 on invalid input, 401 without a token, 403 with the wrong role, 201 for an instructor |
| `FullJourneyTest` | 2 | `@SpringBootTest`: register → enroll → complete lessons → submit → grade → close cohort → verify certificate, with the call to notification-service mocked. A second test proves that enrollment still succeeds when that call fails. |

Run them with Oracle up (`docker compose up -d oracle`), from the `lms-service` folder:

```bash
# Windows PowerShell
$env:DB_PASSWORD="<APP_USER_PASSWORD>"; ./mvnw test
# Linux / macOS
DB_PASSWORD=<APP_USER_PASSWORD> ./mvnw test
```

The journey test creates its own uniquely named data and deletes it afterwards. The Git history shows the failing grade-calculator tests committed before their implementation.

## CI

`.github/workflows/ci.yml` runs on every push to `main`: it builds and tests both services (lms-service's journey test runs against an Oracle service container) and builds both Docker images.

## Project layout

```
Route-lms/
├── lms-service/                  Spring Boot service, port 8080
│   └── src/main/java/com/route/lms/
│       ├── user, auth, course, cohort, enrollment,
│       │   assignment, certificate, report      one package per feature:
│       │                                         controller, service, repository, dto, entity
│       ├── security                             JWT filter, security config, OpenAPI config
│       ├── config                               settings, cache, seeder, password encoder
│       ├── notification                         background client for notification-service
│       └── common                               error handling, validation, aspect, shared DTOs
├── notification-service/         Spring Boot service, port 8081
├── docker/oracle-init/           creates the second database user on the first start
├── docker-compose.yml            Oracle, Redis and both services
├── .github/workflows/ci.yml      build, test, build images
├── docs/                         erd.png and evidence/ (SQL logs, cache proof)
└── .env.example                  every environment variable
```

The database schema is written by hand in `lms-service/src/main/resources/schema.sql` (and in `notification-service` for its own table). Hibernate is set to `validate`, so it only checks the tables and never creates them.

## Endpoints

All routes require a JWT (`Authorization: Bearer <token>`) unless marked **public**.

### lms-service (port 8080)

| Method | Path | Who | Description |
|---|---|---|---|
| POST | `/api/v1/auth/register` | public | Register a STUDENT account (409 if the email exists) |
| POST | `/api/v1/auth/login` | public | Log in and get a 60-minute JWT (401 on wrong credentials, 429 after 5 failed attempts within 15 minutes) |
| GET | `/api/v1/users/me` | any logged-in user | Own profile |
| POST | `/api/v1/admin/users` | ADMIN | Create an INSTRUCTOR account |
| POST | `/api/v1/courses` | INSTRUCTOR, ADMIN | Create a DRAFT course (an admin must send `instructorId`) |
| PUT | `/api/v1/courses/{id}` | the course's instructor, ADMIN | Update a course (not when ARCHIVED) |
| POST | `/api/v1/courses/{id}/lessons` | the course's instructor, ADMIN | Add a lesson (409 on a duplicate `orderIndex`) |
| PATCH | `/api/v1/courses/{id}/publish` | the course's instructor, ADMIN | Publish a DRAFT course that has at least one lesson |
| PATCH | `/api/v1/courses/{id}/archive` | the course's instructor, ADMIN | Archive a PUBLISHED course |
| GET | `/api/v1/courses` | any logged-in user | List PUBLISHED courses: `q`, `level`, `tag`, `page` (from 0), `size` (default 10, max 50), `sort=title\|newest` |
| GET | `/api/v1/courses/{id}` | any logged-in user | Course with instructor, tags and ordered lessons (cached in Redis) |
| POST | `/api/v1/admin/cohorts` | ADMIN | Open a cohort for a PUBLISHED course |
| PATCH | `/api/v1/admin/cohorts/{id}/status` | ADMIN | OPEN → IN_PROGRESS, OPEN or IN_PROGRESS → CANCELLED (409 otherwise) |
| POST | `/api/v1/admin/cohorts/{id}/close` | ADMIN | Close an IN_PROGRESS cohort: final grades, PASSED/FAILED, certificates, in one transaction |
| GET | `/api/v1/admin/cohorts/{id}/enrollments` | ADMIN, the course's instructor | Paginated roster |
| GET | `/api/v1/admin/reports/cohorts` | ADMIN | Cohort report from `cohort_report_view` (`minEnrollments`) |
| GET | `/api/v1/cohorts` | any logged-in user | List OPEN cohorts, optionally `courseId` (extra endpoint) |
| POST | `/api/v1/cohorts/{id}/enrollments` | STUDENT | Enroll in a cohort (rules below) |
| GET | `/api/v1/cohorts/{id}/leaderboard` | the cohort's students, the course's instructor | Top 10 by final grade (sorted in Java) |
| GET | `/api/v1/enrollments/me` | STUDENT | Own enrollments with progress percentage |
| DELETE | `/api/v1/enrollments/{id}` | the enrolled STUDENT | Withdraw (status becomes WITHDRAWN, frees the seat) |
| POST | `/api/v1/enrollments/{id}/lessons/{lessonId}/complete` | the enrolled STUDENT | Complete a lesson (idempotent) |
| POST | `/api/v1/cohorts/{cohortId}/assignments` | the course's instructor | Create an assignment |
| GET | `/api/v1/cohorts/{cohortId}/assignments` | enrolled students, the course's instructor, ADMIN | List a cohort's assignments (extra endpoint) |
| POST | `/api/v1/assignments/{assignmentId}/submissions` | STUDENT with an active enrollment | Submit (409 on a second submission, 422 `DEADLINE_PASSED` for REJECT_LATE) |
| GET | `/api/v1/assignments/{assignmentId}/submissions` | the course's instructor, ADMIN | List submissions of an assignment (extra endpoint) |
| PUT | `/api/v1/submissions/{id}/grade` | the course's instructor | Grade a submission |
| GET | `/api/v1/submissions/{id}` | its author, the course's instructor, ADMIN | View a submission (404 for anyone else) |
| GET | `/api/v1/certificates/verify/{code}` | **public** | Verify a certificate (404 for an unknown code) |
| GET | `/api/v1/certificates/me` | STUDENT | Own certificates with their verification codes (extra endpoint) |

### notification-service (port 8081)

| Method | Path | Who | Description |
|---|---|---|---|
| POST | `/internal/notifications` | lms-service (header `X-Internal-Key`) | Receive an event: ENROLLMENT_CONFIRMED, SUBMISSION_GRADED or CERTIFICATE_ISSUED (401 without the right key) |
| GET | `/api/v1/notifications` | any logged-in user | Own notifications, newest first, paginated, optional `unreadOnly=true` |
| GET | `/api/v1/notifications/unread-count` | any logged-in user | Number of own unread notifications |
| PATCH | `/api/v1/notifications/{id}/read` | the owner | Mark as read (404 for anyone else, safe to repeat) |

## Business rules in short

- **Enrollment** checks four rules in this order and stops at the first that fails: cohort is OPEN (409 `COHORT_NOT_OPEN`), not already enrolled (409 `ALREADY_ENROLLED`), prerequisite passed (422 `PREREQUISITE_NOT_MET`), a seat is free (409 `COHORT_FULL`). Checks and save run in one `@Transactional` method, then an `EnrollmentConfirmed` event is published.
- **Late policies** use the Strategy pattern: `RejectLatePolicy` and `FixedPenaltyPolicy` implement one interface, `LatePolicyFactory` picks one from the enum, and the two beans are told apart with `@Qualifier`. The submission service has no `if` or `switch` on the policy.
- **Final grade** = sum of the student's final scores ÷ sum of all max scores × 100, as `BigDecimal` with 2 decimals, rounded HALF_UP. A missing submission counts as 0. A grade of 60.00 or more passes.
- **Closing a cohort** grades every ACTIVE enrollment, marks it PASSED (with a certificate built with the Builder pattern and a random 8-character code) or FAILED, and completes the cohort, all in one transaction.
- **Observer pattern:** `EnrollmentConfirmed`, `CertificateIssued` and `SubmissionGraded` are Spring application events. Separate listeners log the welcome and certificate messages and send notifications, using `@TransactionalEventListener` after commit.
- **Cross-cutting:** an AOP aspect logs any service method slower than 500 ms with its name and duration (`app.performance.slow-method-threshold-ms`).

## Error format

Every error, including 401 and 403 from the security filter, has the same shape. A 500 never shows a stack trace.

```json
{
  "timestamp": "2026-12-21T18:46:30.776",
  "status": 409,
  "code": "COHORT_FULL",
  "message": "This cohort has no free seats",
  "path": "/api/v1/cohorts/43/enrollments"
}
```

Validation errors add `fieldErrors`, for example `"fieldErrors": {"title": "size must be between 3 and 150"}`. Status codes in use: 400, 401, 403, 404, 409, 422, 429 and 500.

## Design decisions

- **Admin creating a course** must send `instructorId` of an existing instructor. An instructor creating a course is always its instructor.
- **Visibility:** lists show only PUBLISHED courses. A DRAFT or ARCHIVED course is visible only to its instructor and to admins (404 for everyone else).
- **Pagination** starts at `page=0`, like Spring Data.
- **A withdrawn student cannot re-enroll in the same cohort**, because the database allows one enrollment row per student and cohort.
- **403 vs 404:** only viewing a submission uses 404 for non-owners, as the spec requires. Other ownership failures return 403.
- **Grading** requires written feedback, a score between 0 and the assignment's max score, and is blocked once the cohort is COMPLETED. `maxScore` is limited to 999 by the `NUMBER(5,2)` columns.
- **Leaderboard:** final grades exist only after a cohort is closed, so it is empty before that. Ties are broken by name. Admins get 403, as the spec lists only the cohort's students and its instructor.
- **Login lockout** is a sliding window of 5 failures per email within 15 minutes, kept in a `ConcurrentHashMap`. It lives in memory, so it resets on restart.
- **Notifications are best effort:** no retry, as the spec allows.
- **Seed data only in `dev`.** For a fresh `prod` server, an optional bootstrap creates the first admin from `BOOTSTRAP_ADMIN_EMAIL` and `BOOTSTRAP_ADMIN_PASSWORD`.
- **Two database users** (`lms` and `notify_user`) are created on the first start by `docker/oracle-init`, so `docker compose up` needs no other step.
- **Last-seat race:** two students enrolling in the very last seat at the same instant could both succeed. Optimistic locking (a bonus task) was not implemented.
- **Postman:** `postman/` contains the collection and its environment. Logging in saves the token automatically for every other request.

## SQL injection and the cohort report

The report endpoint reads the `cohort_report_view` through a read-only `@Immutable` entity and a Spring Data repository with a single `@Query`. The value is passed as a **named parameter**:

```java
@Query("select r from CohortReport r where r.enrolledCount >= :minEnrollments "
        + "order by r.averageFinalGrade desc nulls last, r.cohortName asc")
List<CohortReport> findWithMinEnrollments(@Param("minEnrollments") long minEnrollments);
```

**How string-built SQL allows SQL injection.** If a query is built by joining strings, the user's input becomes part of the SQL text, so the database cannot tell the program's code from the attacker's data. For example:

```java
// DANGEROUS: never do this
String sql = "select * from users where email = '" + email + "'";
```

An attacker who sends `' OR '1'='1` as the email turns the query into `select * from users where email = '' OR '1'='1'`, which returns every user. With other payloads they can read other tables or change and delete data. With a parameter (`:minEnrollments` or `?`), the SQL text is fixed first and the value is sent separately as data, so it can never change the structure of the query.

## Short answers

### 1. Why is it safe to disable CSRF in this API?

CSRF attacks work because browsers attach cookies to requests automatically, so a malicious site can make the victim's browser send an authenticated request. This API is stateless: it has no session cookie and authenticates every request with a JWT in the `Authorization` header, which a browser never adds by itself. A malicious page therefore has no credential to ride on, and CORS additionally restricts which origin may call the API from a browser.

### 2. What was the N+1 problem in course details, and how did you fix it?

The first version loaded the course with `findById`, and the instructor, tags and lessons were lazy, so each one triggered its own extra `select` as soon as the response was built: four statements for one course. It grows with every association (and with every course when many are loaded). The fix is `@EntityGraph(attributePaths = {"instructor", "tags", "lessons"})` on a repository query, which loads everything with joins in a single statement. Both logs follow in the evidence section below.

### 3. Why did you cache course details and not the course list?

Course details are read by id, so the cache key is exact, the value is small, and it is read far more often than it changes. It is evicted precisely, by id, whenever that course is updated, published, archived or gets a new lesson. The list depends on many combinations (`q`, `level`, `tag`, `page`, `size`, `sort`), so there would be a huge number of keys with a low hit rate. Any change to any course would also make many of those entries stale, which is hard to invalidate correctly.

### 4. What happens to the LMS when notification-service is down?

Nothing breaks. Enrolling, grading and closing a cohort still succeed, because notifications are sent only after the transaction commits, from a background virtual thread with a 5-second timeout (at most 5 calls at once), and any failure is caught and logged as a warning. The notification for that event is lost (no retry, as the spec allows), and delivery resumes by itself as soon as the service is back. The log excerpt below shows it happening.

## Evidence

The raw files are in [`docs/evidence/`](docs/evidence/).

### N+1 before the fix (4 statements)

<details>
<summary>SQL log: course details, simple version</summary>

```sql
Hibernate:
    select
        c1_0.id,
        c1_0.created_at,
        c1_0.description,
        c1_0.instructor_id,
        c1_0.course_level,
        c1_0.prerequisite_id,
        c1_0.status,
        c1_0.title,
        c1_0.updated_at
    from
        courses c1_0
    where
        c1_0.id=?
Hibernate:
    select
        u1_0.id,
        u1_0.created_at,
        u1_0.email,
        u1_0.full_name,
        u1_0.password,
        u1_0.phone,
        u1_0.role
    from
        users u1_0
    where
        u1_0.id=?
Hibernate:
    select
        t1_0.course_id,
        t1_1.id,
        t1_1.name
    from
        course_tags t1_0
    join
        tags t1_1
            on t1_1.id=t1_0.tag_id
    where
        t1_0.course_id=?
Hibernate:
    select
        l1_0.course_id,
        l1_0.id,
        l1_0.content,
        l1_0.duration_minutes,
        l1_0.order_index,
        l1_0.title
    from
        lessons l1_0
    where
        l1_0.course_id=?
    order by
        l1_0.order_index
```

</details>

### N+1 after the fix (1 statement)

<details>
<summary>SQL log: course details with @EntityGraph</summary>

```sql
Hibernate:
    select
        c1_0.id,
        c1_0.created_at,
        c1_0.description,
        c1_0.instructor_id,
        i1_0.id,
        i1_0.created_at,
        i1_0.email,
        i1_0.full_name,
        i1_0.password,
        i1_0.phone,
        i1_0.role,
        l1_0.course_id,
        l1_0.id,
        l1_0.content,
        l1_0.duration_minutes,
        l1_0.order_index,
        l1_0.title,
        c1_0.course_level,
        c1_0.prerequisite_id,
        c1_0.status,
        t1_0.course_id,
        t1_1.id,
        t1_1.name,
        c1_0.title,
        c1_0.updated_at
    from
        courses c1_0
    join
        users i1_0
            on i1_0.id=c1_0.instructor_id
    left join
        lessons l1_0
            on c1_0.id=l1_0.course_id
    left join
        course_tags t1_0
            on c1_0.id=t1_0.course_id
    left join
        tags t1_1
            on t1_1.id=t1_0.tag_id
    where
        c1_0.id=?
    order by
        l1_0.order_index
```

</details>

### Redis cache

The course details are cached in Redis in a cache named `courses` with a 10-minute lifetime (`@Cacheable`), and the entry is removed with `@CacheEvict` when the course is updated, published, archived or gets a new lesson. Calling `GET /api/v1/courses/{id}` twice: the first call prints the SQL above, the **second call prints no SQL at all** because the answer comes from Redis (see `docs/evidence/cache-hit.txt`).

### notification-service down

The enrollment was accepted (`Enrollment created`) while notification-service was stopped. lms-service only logged a warning and went on:

```
2026-12-21T18:46:30.745+02:00  INFO 32944 --- [lms-service] [nio-8080-exec-3] c.r.l.e.service.EnrollmentService        : Enrollment created: id=43 student=7 cohort=43
2026-12-21T18:46:30.759+02:00  INFO 32944 --- [lms-service] [nio-8080-exec-3] c.r.l.e.l.EnrollmentEventListener        : Welcome Student 4! You are now enrolled in 'Java Fundamentals' (Java Round 4)
2026-12-21T18:46:30.776+02:00  WARN 32944 --- [lms-service] [    virtual-442] c.r.lms.notification.NotificationClient  : Could not deliver notification ENROLLMENT_CONFIRMED for user 7: java.net.ConnectException
```

## Bonus tasks

None of the bonus tasks were implemented.

## Postman

Import `postman/Route-LMS.postman_collection.json` and `postman/Route-LMS-Local.postman_environment.json`, select the **Route LMS Local** environment, and run **Auth → Login**. A test script on the login request saves the access token in the `token` variable, and the collection sends it as a Bearer token on every other request.

## Deployment

The system is deployed with Docker Compose and the `prod` profile on a GitHub Codespace (a cloud machine with Docker).

- **lms-service Swagger UI:** https://miniature-space-barnacle-69vrvvr74x9w2rvvp-8080.app.github.dev/swagger-ui.html
- **notification-service Swagger UI:** https://miniature-space-barnacle-69vrvvr74x9w2rvvp-8081.app.github.dev/swagger-ui.html

How it was deployed:

1. Create a codespace from the repository (2-core, 8 GB).
2. Create a `.env` (see `.env.example`) with random secrets, `SPRING_PROFILES_ACTIVE=prod`, the `BOOTSTRAP_ADMIN_*` variables and `CORS_ORIGIN`.
3. `docker compose up --build -d`
4. In the **Ports** tab, make ports 8080 and 8081 public.
5. `bash scripts/seed-demo.sh` creates demo data, because the `prod` profile has no seed data.

Notes:

- **CORS:** the Codespaces proxy rewrites the request origin, so `CORS_ORIGIN` holds two comma-separated origins: the public address of port 8080 and `http://localhost:8080`.
- **A codespace stops after a period of inactivity.** To bring the system back: open the codespace, run `docker compose up -d`, and check in the **Ports** tab that 8080 and 8081 are still public. The database is kept.
- **The first admin** is created from `BOOTSTRAP_ADMIN_EMAIL` and `BOOTSTRAP_ADMIN_PASSWORD`. The password is not stored in the repository.
- **Demo accounts** created by `scripts/seed-demo.sh` (password `Demo12345`): `instructor@demo.com` and `student1@demo.com` … `student4@demo.com`.
- **Demo data:** two published courses (Spring Boot Essentials requires Java Fundamentals), one completed cohort with two certificates, and two open cohorts.