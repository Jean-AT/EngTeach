# EnglishTeach modular monolith

EnglishTeach is a Spring Boot modular monolith. Each business capability is a
top-level package under `com.apps.englishteach`. Spring Modulith verifies that
modules stay acyclic and that one module only uses another module's named
interfaces.

## Modules and boundaries

| Module | Package | Responsibility | Allowed module dependencies |
| --- | --- | --- | --- |
| Learner | `com.apps.englishteach.learner` | Learner identity, profile level, account lifecycle | none |
| Question | `com.apps.englishteach.question` | Question authoring, options, difficulty, publishing lifecycle | none |
| Practice | `com.apps.englishteach.practice` | Practice sessions that select questions for a learner | `learner :: domain`, `question :: domain` |
| Evaluation | `com.apps.englishteach.evaluation` | Answer evaluation and scoring for a practice session | `learner :: domain`, `question :: domain`, `practice :: domain` |
| Progress | `com.apps.englishteach.progress` | Aggregate learner progress from completed evaluations | `learner :: domain`, `evaluation :: domain` |

The dependency graph is acyclic:

```text
learner     question
   \          /
    \        /
     practice
        |
     evaluation
        |
     progress
```

### What each module exposes

- `domain` is the only named interface (`@NamedInterface("domain")`). Other
  modules may use domain value objects and aggregate identifiers, and must not
  reach into `application` or future adapter packages.
- `application` is internal to the module. It contains use-case services and
  outbound ports. Services are constructed with constructor injection.
- `web` and `infrastructure` are reserved for thin inbound/outbound adapters.
  Controllers map transport data to application calls and contain no business
  rules. Adapters implement the `application` ports. Neither layer exists yet;
  PER-31 establishes the domain and application boundaries they will plug into.

### Layer rules

- Domain types do not depend on Spring, Jakarta, Jackson, Hibernate, or any
  other framework.
- Application services orchestrate domain behavior and depend only on domain
  types and outbound port interfaces.
- Values are immutable records; closed sets of states are enums.
- Validation belongs at the boundary of the domain constructors/factories and
  is repeated by application services where external input enters.

## Entities and values

### Learner

Aggregate root: `Learner` (identity `LearnerId`).

| Field | Type |
| --- | --- |
| `id` | `LearnerId` |
| `displayName` | `String` (1..120 characters, trimmed) |
| `level` | `LearnerLevel` (`BEGINNER`, `ELEMENTARY`, `INTERMEDIATE`, `ADVANCED`) |
| `status` | `LearnerStatus` |
| `registeredAt`, `updatedAt` | `Instant` |

Lifecycle:

```text
register -> ACTIVE -> SUSPENDED -> ACTIVE
                \         /
                 \       /
                DEACTIVATED (terminal)
```

- `suspend`: `ACTIVE -> SUSPENDED`
- `reactivate`: `SUSPENDED -> ACTIVE`
- `deactivate`: `ACTIVE | SUSPENDED -> DEACTIVATED`
- A deactivated learner cannot be renamed, have its level changed, or transition again.

### Question

Aggregate root: `Question` (identity `QuestionId`). Options are the
`AnswerOption` values owned by the question.

| Field | Type |
| --- | --- |
| `id` | `QuestionId` |
| `prompt` | `String` (1..1000 characters, trimmed) |
| `type` | `QuestionType` (`SINGLE_CHOICE`, `MULTIPLE_CHOICE`, `TRUE_FALSE`, `SHORT_TEXT`) |
| `difficulty` | `QuestionDifficulty` (`EASY`, `MEDIUM`, `HARD`) |
| `options` | immutable `List<AnswerOption>` |
| `status` | `QuestionStatus` |
| `createdAt`, `updatedAt` | `Instant` |

Lifecycle:

```text
draft -> DRAFT -> PUBLISHED -> ARCHIVED
             \                 ^
              \---------------/
```

- `publish`: `DRAFT -> PUBLISHED`
- `archive`: `DRAFT | PUBLISHED -> ARCHIVED`
- `ARCHIVED` is terminal.
- `SHORT_TEXT` has no options. `TRUE_FALSE` has exactly two options and one
  correct answer. `SINGLE_CHOICE` has at least two options and exactly one
  correct answer. `MULTIPLE_CHOICE` has at least two options and at least one
  correct answer. Option texts are unique within a question.

### Practice session

Aggregate root: `PracticeSession` (identity `PracticeSessionId`).

| Field | Type |
| --- | --- |
| `id` | `PracticeSessionId` |
| `learnerId` | `LearnerId` |
| `questionIds` | non-empty immutable `List<QuestionId>` with unique values |
| `status` | `PracticeStatus` |
| `createdAt` | `Instant` |
| `startedAt` | nullable `Instant` |
| `finishedAt` | nullable `Instant` |

Lifecycle:

```text
create -> CREATED -> IN_PROGRESS -> COMPLETED (terminal)
              \          /
               \        /
                ABANDONED (terminal)
```

- `start`: `CREATED -> IN_PROGRESS`
- `complete`: `IN_PROGRESS -> COMPLETED`
- `abandon`: `CREATED | IN_PROGRESS -> ABANDONED`
- `COMPLETED` and `ABANDONED` are terminal.

### Evaluation

Aggregate root: `Evaluation` (identity `EvaluationId`). A completed evaluation
owns an immutable `EvaluationResult` with the evaluated answers and a 0..100
score.

| Field | Type |
| --- | --- |
| `id` | `EvaluationId` |
| `practiceSessionId` | `PracticeSessionId` |
| `learnerId` | `LearnerId` |
| `status` | `EvaluationStatus` |
| `result` | `Optional<EvaluationResult>` |
| `createdAt`, `updatedAt` | `Instant` |

Lifecycle:

```text
pending -> PENDING -> IN_PROGRESS -> COMPLETED (terminal)
                \          /
                 \        /
                  FAILED (terminal)
```

- `start`: `PENDING -> IN_PROGRESS`
- `complete`: `PENDING | IN_PROGRESS -> COMPLETED`, produces the result
- `fail`: `PENDING | IN_PROGRESS -> FAILED`
- `COMPLETED` requires a result; all other states must not expose one.
- `AnswerOutcome` is `CORRECT` (2 points), `PARTIALLY_CORRECT` (1 point), or
  `INCORRECT` (0 points). The score is the rounded percentage of the maximum
  available points.

### Learner progress

Aggregate root: `LearnerProgress` (identity `LearnerId`).

| Field | Type |
| --- | --- |
| `learnerId` | `LearnerId` |
| `status` | `ProgressStatus` |
| `completedEvaluations` | `int` |
| `correctAnswers`, `totalAnswers` | `int` |
| `updatedAt` | `Instant` |

Lifecycle:

```text
not started -> NOT_STARTED -> IN_PROGRESS -> MASTERED
```

- A completed evaluation moves `NOT_STARTED` to `IN_PROGRESS`.
- `MASTERED` is entered after at least 10 answered questions with at least 80% accuracy.
- Counters only increase; once `MASTERED`, later weaker answers do not remove mastery.

## Application ports

Each module defines outbound ports in its `application` package:

| Module | Port |
| --- | --- |
| Learner | `LearnerRepository` |
| Question | `QuestionRepository` |
| Practice | `PracticeSessionRepository` |
| Evaluation | `EvaluationRepository` |
| Progress | `LearnerProgressRepository` |

Persistence adapters and thin controllers are deliberately not part of PER-31.
They must implement these ports or call the application services without
leaking persistence or transport concerns into the domain.

## Verification

`ModularMonolithArchitectureTests` runs with the normal test task:

```bash
./gradlew test
```

It verifies that Spring Modulith finds no cyclic or illegal module dependency
and that domain packages do not depend on framework packages.
