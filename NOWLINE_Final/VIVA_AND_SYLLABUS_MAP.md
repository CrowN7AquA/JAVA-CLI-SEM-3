# Java syllabus and CampusHire milestone mapping

The CampusHire handbook (pp. 5–9, 14) is a reference for Java concepts, not NOWLINE's business requirements. The following mapping is adapted to NOWLINE. Marks below are guide allocations, not predicted grades.

| Guide milestone | Marks | NOWLINE evidence | Scope |
|---|---:|---|---|
| M1 OOP, strings, exceptions | 8 | User, Article, QuizQuestion, QuizAttempt; private fields, constructors/getters; GenericRepository interface; StringBuilder in reports/hash; checked InvalidQuizQuestionException and input validation | Core concepts implemented; no forced inheritance |
| M2 Collections | 6 | ArrayList for questions/attempts; HashMap for displayed articles; HashSet for duplicate questions/options; LinkedHashSet for preferences; Comparator sorting | Add/read/update/delete across users, preferences, bookmarks; user deletion intentionally replaced by deactivate |
| M3 Threads and synchronization | 7 | NewsTasks workers run category fetches concurrently; synchronized queue operations protect shared state | Real news fetching, no artificial slot simulation; manual Thread lifecycle demo omitted |
| M4 Producer-consumer and executor | 6 | NewsTasks.CategoryQueue; main produces category jobs; worker Callable tasks consume; while + wait + notifyAll, Future.get, executor shutdown | Core concepts implemented in actual preference-news flow |
| M5 JDBC and relational persistence | 8 | DB.open, repositories/services, PreparedStatement, ResultSet, try-with-resources; CRUD; saveAttempt and settings transaction commit/rollback | Seven simple tables; live DB tests pending |
| M6 Lambda and streams | 6 | QuizService history sorted/limit/groupingBy/counting/average; NewsService cached filtering; QuizApi distinct titles | Implemented |
| M7 Generics and files | 4 | GenericRepository<T> implemented for both User and Article; CSV exports through BufferedWriter/FileWriter | Export implemented, import intentionally omitted to avoid extra features |
| M8 Integration, tests, docs | 5 | Main menus, Input, README, test runner/checklist, diagrams below | Local tests executed; live demo and screenshots pending |

## Architecture

```text
Main + Input (CLI)
   |-- AuthService / AdminService / SettingsService
   |-- NewsService ------ NewsTasks ------ NewsAPI (HTTP + JSON)
   |-- QuizService ------ QuizApi -------- Open Trivia DB (HTTP + JSON)
   |                         `------------ NewsAPI descriptions via NewsService
   |-- BookmarkService / FavoriteService
   |-- UserRepository / ArticleRepository (GenericRepository<T>)
   `-- DB.open -> DriverManager -> Connection -> PreparedStatement -> MySQL
```

The CLI controls navigation, services contain feature logic, repository classes contain common record lookups. Small feature-specific queries remain in services to keep class count reasonable.

## ER diagram (fresh schema)

```text
users (user_id PK) 1 --- * user_preferences (user_id, category PK)
users             1 --- * bookmarks (user_id, article_id PK) * --- 1 articles
users             1 --- * favorites (user_id, article_id PK) * --- 1 articles
users             1 --- * quiz_attempts (attempt_id PK)
quiz_attempts     1 --- * quiz_attempt_answers (answer_id PK)
articles (article_id PK, url UNIQUE)
```

`quiz_attempt_answers` is a snapshot of the actual question, answer texts and source at attempt time. This supports both news and trivia without a permanent question bank. `users.email` and `articles.url` are unique. Bookmark and favourite composite primary keys prevent duplicate saves. Foreign keys maintain referential integrity.

## Class diagram (core)

```text
GenericRepository<T> <|.. ArticleRepository -> Article
GenericRepository<T> <|.. UserRepository    -> User
Main -> AuthService -> User
Main -> NewsService -> Article
NewsService -> NewsTasks -> CategoryQueue
Main -> QuizService -> QuizApi -> QuizQuestion
QuizService -> QuizAttempt
AdminService -> UserRepository / QuizService / ArticleRepository
Services and repositories -> DB
```

## Short viva answers

- **Why JDBC?** Connect Java to MySQL with DriverManager and Connection; PreparedStatement binds values and avoids concatenating user input into SQL; ResultSet reads rows.
- **executeQuery vs executeUpdate?** SELECT returns ResultSet; INSERT/UPDATE/DELETE returns affected row count.
- **Where is CRUD?** Register user (create), admin user/history retrieval (read), account/preferences update (update), bookmark/favourite removal (delete).
- **Where is a transaction?** QuizService.saveAttempt inserts attempt and all answers; if any insert fails, rollback; otherwise commit. SettingsService similarly replaces preferences atomically.
- **Why HashMap?** Display number maps directly to an Article. HashSet tracks uniqueness. ArrayList stores ordered questions. LinkedHashSet keeps preferred categories unique while retaining their entered order.
- **Why synchronization?** Workers must not remove the same category from the shared queue. Synchronized methods guard queue state. `wait()` releases the monitor; `notifyAll()` wakes waiting workers; while rechecks the condition.
- **Where is Callable/Future?** Worker submitted through ExecutorService returns a list of fetched articles; Future.get retrieves the result. The pool is shut down after work.
- **What is a stream?** A pipeline over data; filter/map/sorted/limit are intermediate; collect/average are terminal. Quiz history groups attempts by category and computes average from actual scores.
- **Generics?** One typed GenericRepository<T> contract supports both Article and User without unsafe casts.
- **File handling?** CSV reports use BufferedWriter/FileWriter with try-with-resources; escaping quotes handles commas inside news titles.
- **Quiz source?** Open Trivia DB supplies real MCQs and answer keys. NewsAPI gives articles; the news-reading mode builds headline/summary matching questions only from returned metadata, not invented facts.
- **Why no triggers/procedures?** The application contains its own validation and transaction rules. Only necessary relational constraints and JDBC SQL are needed for this scope.

## Deliberately excluded

Spring Boot, Hibernate, JavaFX, web UI, trigger/procedure/function/view requirements, artificial concurrency demos, redundant admin question creation, destructive account deletion, and unnecessary CSV import. Maven is only a build/dependency tool, not an application framework.
