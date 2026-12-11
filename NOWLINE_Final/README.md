# NOWLINE — Java CLI

Current affairs and news-reading portal. Plain Java 17, JDBC, MySQL and two HTTP APIs. No Spring Boot, ORM, GUI, or SQL stored programs.

## 1. Requirements

- JDK 17+ (`java -version`), Maven (`mvn -version`), MySQL 8+ running locally.
- NewsAPI key for live news and news-reading quiz: https://newsapi.org/register
- Open Trivia DB supplies general knowledge, politics, sports, science and geography MCQs. It needs no API key: https://opentdb.com/api_config.php
- Internet access for Maven dependencies and both APIs. The free NewsAPI plan may return delayed articles. Trivia questions are not guaranteed to be recent current affairs.

## 2. Database setup — choose ONE path

**Fresh setup:** If you have no existing `nowline_db`, open MySQL Workbench and execute `sql/nowline_db.sql` in full. Or from the MySQL command line, run `SOURCE C:/path/to/NOWLINE/sql/nowline_db.sql;` using your actual folder path.

**Existing uploaded project (eight-table schema):** Back up `nowline_db` first. Execute `sql/upgrade_nowline_db.sql` **once only**. This adds user access flags and copies existing answer details into the new independent answer table. It retains `quiz_questions` and `legacy_quiz_attempt_answers` as historical records. Confirm the two row counts at the end match. Do not execute the upgrade against a fresh database or a different old schema. If a statement fails, stop and inspect before continuing; MySQL DDL is not rolled back automatically.

The new fresh schema has seven tables: `users`, `articles`, `user_preferences`, `bookmarks`, `favorites`, `quiz_attempts`, `quiz_attempt_answers`. No triggers, procedures, functions or views are required. No manual quiz question bank is required.

## 3. Run in Windows PowerShell / VS Code

Open the extracted project folder in VS Code. In the integrated PowerShell terminal, run:

```powershell
$env:NOWLINE_DB_USER="root"
$env:NOWLINE_DB_PASSWORD="your_mysql_password"
$env:NOWLINE_ADMIN_PASSWORD="choose_your_admin_password"
$env:NEWS_API_KEY="your_newsapi_key"
mvn clean compile
mvn "-Dexec.mainClass=com.nowline.Main" exec:java
```

Default DB URL: `jdbc:mysql://localhost:3306/nowline_db?serverTimezone=UTC&connectTimeout=5000&socketTimeout=10000`. Set `NOWLINE_DB_URL` only if yours differs. If the DB password variable is not set, NOWLINE prompts for it. In terminals without a Java Console, typed passwords may be visible; use a private terminal. Admin email is the existing constant in `AuthService.ADMIN_EMAIL`. Its password is configured separately via `NOWLINE_ADMIN_PASSWORD`; there is no hardcoded admin password. If VS Code's Run action uses a different environment, run via Maven in the same terminal where variables were set.

The app checks database connection and required account columns at startup. Existing SHA-256 password hashes are retained for compatibility with the earlier project; this is a classroom project, not production authentication.

## 4. User workflow

1. Register with a name, unique email and matching password; log in.
2. Browse categories, search, or read the daily briefing. NewsAPI results are cached in MySQL. If news is unavailable, cache is labelled as such; no fake articles are created.
3. Use `B 2` / `F 2` to bookmark / favourite article number 2; enter `0` to leave the list. Saved News lets you remove a saved record.
4. Settings lets you select interests (comma-separated); preference news fetches categories concurrently. Each article URL is stored only once; if an article belongs to multiple categories, its first non-search category is retained in the cache. Live preference results can still contain articles from all selected categories.
5. Quiz menu: news reading (matches API article summaries with their headlines), or genuine API-supplied trivia in five categories. Up to five questions, four shuffled options, A/B/C/D, S to skip, 0 to cancel. A completed attempt and its answer snapshots are saved together. No key is required for trivia. A NewsAPI news quiz requires at least four distinct usable headlines. If an API returns an error or no valid questions, no empty attempt is saved.
6. My Quiz History displays previous attempts, grouped category counts, average percentage, selected/correct answer text and source. Enter `E` to export CSV. Exports are saved under `exports/`.

## 5. Admin workflow

Log in with the configured admin email and password. Menus:
- User management: list, search, activate/deactivate accounts, enable/disable quiz access independently.
- User quiz attempts & preferences: select user ID; inspect preferences, history and individual answer details. No question creation or answer editing.
- Activity overview: user count, attempt count, average score, account status.
- Cached news: list, refresh and export CSV.

Deactivation preserves user data and blocks future login. Quiz disablement blocks new quiz attempts without blocking news or history. Deactivation is checked on return to the dashboard. No destructive user deletion in admin.

## 6. Tests

```powershell
mvn test-compile
mvn "-Dexec.mainClass=com.nowline.SelfTest" "-Dexec.classpathScope=test" exec:java
```

The included SelfTest is a standalone runner (not a JUnit suite). `TEST_RESULTS.txt` contains actual local fixture/unit checks. Follow `TESTING_CHECKLIST.md` for live MySQL, API and restart testing on your computer. The packaging environment had Java and a local Gson library but no Maven, MySQL service/driver, outbound DNS or NewsAPI credentials; full live integration is not certified.

## 7. Viva and architecture

Read `VIVA_AND_SYLLABUS_MAP.md` for exact classes, DB relationships, milestone coverage and limitations. The application is NOWLINE, not the CampusHire placement system; the handbook's Java concepts have been adapted to news and quizzes.



