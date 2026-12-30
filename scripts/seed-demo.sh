#!/usr/bin/env bash
# Creates demo data on a fresh system (the prod profile has no seed data).
#
# Run it on the machine where the system is running, from the repo root:
#     bash scripts/seed-demo.sh
#
# It reads the admin password from .env (BOOTSTRAP_ADMIN_PASSWORD).
# Optional overrides: BASE_URL, ADMIN_EMAIL, ADMIN_PASSWORD. Needs curl, python3 and GNU date (Linux).
set -euo pipefail

BASE="${BASE_URL:-http://localhost:8080}"
ADMIN_EMAIL="${ADMIN_EMAIL:-admin@route.com}"
ADMIN_PW="${ADMIN_PASSWORD:-}"
if [ -z "$ADMIN_PW" ] && [ -f .env ]; then
  ADMIN_PW="$(grep '^BOOTSTRAP_ADMIN_PASSWORD=' .env | cut -d= -f2-)"
fi
if [ -z "$ADMIN_PW" ]; then
  echo "Admin password not found. Run from the repo root, or set ADMIN_PASSWORD." >&2
  exit 1
fi
DEMO_PW="Demo12345"

# api METHOD PATH TOKEN [JSON_BODY]: prints the response body and stops the script on any non-2xx answer
api() {
  local method="$1" path="$2" token="$3" body="${4:-}"
  local args=(-sS -X "$method" "$BASE$path" -H "Content-Type: application/json" -w $'\n%{http_code}')
  if [ -n "$token" ]; then args+=(-H "Authorization: Bearer $token"); fi
  if [ -n "$body" ]; then args+=(-d "$body"); fi
  local out
  out="$(curl "${args[@]}")"
  local code="${out##*$'\n'}"
  local json="${out%$'\n'*}"
  case "$code" in
    2??) printf '%s' "$json" ;;
    *) echo "FAILED: $method $path -> HTTP $code" >&2; echo "$json" >&2; exit 1 ;;
  esac
}

# field '["id"]' reads one value from the JSON on stdin
field() { python3 -c 'import sys,json; print(json.load(sys.stdin)'"$1"')'; }

login() { api POST /api/v1/auth/login "" "{\"email\":\"$1\",\"password\":\"$2\"}" | field '["accessToken"]'; }

add_lesson() { # course_id token title order
  api POST "/api/v1/courses/$1/lessons" "$2" \
    "{\"title\":\"$3\",\"content\":\"Lesson material for: $3. Read it, try the examples, then mark the lesson as complete.\",\"orderIndex\":$4,\"durationMinutes\":$((10 + $4 * 5))}" \
    | field '["id"]'
}

complete_lesson() { api POST "/api/v1/enrollments/$1/lessons/$2/complete" "$3" >/dev/null; } # enrollment lesson token

# ---------- already seeded? ----------
status="$(curl -s -o /dev/null -w '%{http_code}' -X POST "$BASE/api/v1/auth/login" \
  -H 'Content-Type: application/json' \
  -d "{\"email\":\"instructor@demo.com\",\"password\":\"$DEMO_PW\"}" || true)"
if [ "$status" = "200" ]; then echo "Demo data already exists. Nothing to do."; exit 0; fi
if [ "$status" = "000" ]; then echo "Cannot reach $BASE. Is the system running?" >&2; exit 1; fi

ADMIN="$(login "$ADMIN_EMAIL" "$ADMIN_PW")"

echo "1/8 Creating the instructor and four students..."
api POST /api/v1/admin/users "$ADMIN" \
  "{\"fullName\":\"Sara Instructor\",\"email\":\"instructor@demo.com\",\"password\":\"$DEMO_PW\",\"phone\":\"01011110000\"}" >/dev/null
names=("Mona Ali" "Omar Hassan" "Nour Salem" "Youssef Adel")
for i in 1 2 3 4; do
  api POST /api/v1/auth/register "" \
    "{\"fullName\":\"${names[$((i - 1))]}\",\"email\":\"student$i@demo.com\",\"password\":\"$DEMO_PW\",\"phone\":\"0102222000$i\"}" >/dev/null
done
INSTR="$(login instructor@demo.com "$DEMO_PW")"
S1="$(login student1@demo.com "$DEMO_PW")"
S2="$(login student2@demo.com "$DEMO_PW")"
S3="$(login student3@demo.com "$DEMO_PW")"

echo "2/8 Creating and publishing the Java Fundamentals course..."
JAVA="$(api POST /api/v1/courses "$INSTR" \
  '{"title":"Java Fundamentals","description":"Learn the core of Java: syntax, classes, collections and exceptions.","level":"BEGINNER","tags":["java","programming"]}' \
  | field '["id"]')"
L1="$(add_lesson "$JAVA" "$INSTR" "Variables and Types" 1)"
L2="$(add_lesson "$JAVA" "$INSTR" "Control Flow" 2)"
L3="$(add_lesson "$JAVA" "$INSTR" "Classes and Objects" 3)"
api PATCH "/api/v1/courses/$JAVA/publish" "$INSTR" >/dev/null

echo "3/8 Creating and publishing Spring Boot Essentials (prerequisite: Java Fundamentals)..."
SPRING="$(api POST /api/v1/courses "$INSTR" \
  "{\"title\":\"Spring Boot Essentials\",\"description\":\"Build REST APIs with Spring Boot, from controllers to security.\",\"level\":\"INTERMEDIATE\",\"prerequisiteId\":$JAVA,\"tags\":[\"java\",\"spring\"]}" \
  | field '["id"]')"
add_lesson "$SPRING" "$INSTR" "Your First Spring Boot App" 1 >/dev/null
add_lesson "$SPRING" "$INSTR" "REST Controllers" 2 >/dev/null
api PATCH "/api/v1/courses/$SPRING/publish" "$INSTR" >/dev/null

echo "4/8 Running a complete cohort (Autumn 2026): enroll, start, lessons..."
COHORT_A="$(api POST /api/v1/admin/cohorts "$ADMIN" \
  "{\"courseId\":$JAVA,\"name\":\"Java Fundamentals - Autumn 2026\",\"startDate\":\"$(date -d '-60 days' +%F)\",\"endDate\":\"$(date -d '-5 days' +%F)\",\"capacity\":20}" \
  | field '["id"]')"
E1="$(api POST "/api/v1/cohorts/$COHORT_A/enrollments" "$S1" | field '["id"]')"
E2="$(api POST "/api/v1/cohorts/$COHORT_A/enrollments" "$S2" | field '["id"]')"
E3="$(api POST "/api/v1/cohorts/$COHORT_A/enrollments" "$S3" | field '["id"]')"
api PATCH "/api/v1/admin/cohorts/$COHORT_A/status" "$ADMIN" '{"status":"IN_PROGRESS"}' >/dev/null
for l in "$L1" "$L2" "$L3"; do complete_lesson "$E1" "$l" "$S1"; done
for l in "$L1" "$L2"; do complete_lesson "$E2" "$l" "$S2"; done
complete_lesson "$E3" "$L1" "$S3"

echo "5/8 Creating assignments and submissions..."
QUIZ="$(api POST "/api/v1/cohorts/$COHORT_A/assignments" "$INSTR" \
  '{"title":"Quiz 1","description":"Answer all the questions.","maxScore":100,"dueAt":"2099-01-01T00:00:00","latePolicy":"REJECT_LATE"}' \
  | field '["id"]')"
PROJECT="$(api POST "/api/v1/cohorts/$COHORT_A/assignments" "$INSTR" \
  '{"title":"Final Project","description":"Build a small console application.","maxScore":100,"dueAt":"2020-01-01T00:00:00","latePolicy":"FIXED_PENALTY","penaltyPercent":20}' \
  | field '["id"]')"
Q1="$(api POST "/api/v1/assignments/$QUIZ/submissions" "$S1" '{"content":"My quiz answers"}' | field '["id"]')"
Q2="$(api POST "/api/v1/assignments/$QUIZ/submissions" "$S2" '{"content":"My quiz answers"}' | field '["id"]')"
Q3="$(api POST "/api/v1/assignments/$QUIZ/submissions" "$S3" '{"content":"My quiz answers"}' | field '["id"]')"
P1="$(api POST "/api/v1/assignments/$PROJECT/submissions" "$S1" '{"content":"github.com/mona/java-project"}' | field '["id"]')"
P2="$(api POST "/api/v1/assignments/$PROJECT/submissions" "$S2" '{"content":"github.com/omar/java-project"}' | field '["id"]')"

echo "6/8 Grading..."
grade() { api PUT "/api/v1/submissions/$1/grade" "$INSTR" "{\"score\":$2,\"feedback\":\"$3\"}" >/dev/null; }
grade "$Q1" 90 "Excellent work"
grade "$Q2" 100 "Perfect"
grade "$Q3" 50 "Review loops and collections"
grade "$P1" 100 "Great project"
grade "$P2" 60 "Good start, finish the tests"

echo "7/8 Closing the cohort and issuing certificates..."
api POST "/api/v1/admin/cohorts/$COHORT_A/close" "$ADMIN" >/dev/null
CODE="$(api GET /api/v1/certificates/me "$S1" | field '[0]["verificationCode"]')"

echo "8/8 Opening two cohorts for the live demo..."
COHORT_B="$(api POST /api/v1/admin/cohorts "$ADMIN" \
  "{\"courseId\":$JAVA,\"name\":\"Java Fundamentals - Spring 2027\",\"startDate\":\"$(date -d '+14 days' +%F)\",\"endDate\":\"$(date -d '+90 days' +%F)\",\"capacity\":10}" \
  | field '["id"]')"
COHORT_C="$(api POST /api/v1/admin/cohorts "$ADMIN" \
  "{\"courseId\":$SPRING,\"name\":\"Spring Boot Essentials - Spring 2027\",\"startDate\":\"$(date -d '+14 days' +%F)\",\"endDate\":\"$(date -d '+90 days' +%F)\",\"capacity\":10}" \
  | field '["id"]')"

cat <<SUMMARY

Demo data created.

Accounts (password for every demo user: $DEMO_PW)
  admin        $ADMIN_EMAIL  (password from .env)
  instructor   instructor@demo.com
  students     student1@demo.com ... student4@demo.com

Courses:   Java Fundamentals (id $JAVA)   Spring Boot Essentials (id $SPRING, needs Java Fundamentals)
Completed cohort (id $COHORT_A): student1 85.00 PASSED, student2 74.00 PASSED, student3 25.00 FAILED
Certificate of student1: $CODE
  verify it: $BASE/api/v1/certificates/verify/$CODE

Open cohorts for the live demo:
  Java Fundamentals - Spring 2027         id $COHORT_B   (student4 can enroll: 201)
  Spring Boot Essentials - Spring 2027    id $COHORT_C   (student4: 422 prerequisite, student1: 201)
SUMMARY
