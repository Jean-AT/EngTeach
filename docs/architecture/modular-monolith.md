# EnglishTeach modular monolith

EnglishTeach is a Spring Boot modular monolith for English practice aimed at
software-career interviews. Learners answer open technical or behavioral
interview questions by typing (MVP) or speaking (later). Feedback is
dimensional: grammar, clarity, relevance and technical communication, plus
pronunciation only when the attempt actually supports it. This is not a
multiple-choice quiz.

Each business capability is a top-level package under
`com.apps.englishteach`. Spring Modulith verifies that modules stay acyclic and
that one module only uses another module's named interfaces.

## Modules and boundaries

| Module | Package | Responsibility | Allowed module dependencies |
| --- | --- | --- | --- |
| Learner | `com.apps.englishteach.learner` | Learner identity, profile level, account lifecycle | none (`allowedDependencies = {}`) |
| Question | `com.apps.englishteach.question` | Open interview question authoring: category, difficulty, expected competencies, publishing lifecycle | none (`allowedDependencies = {}`) |
| Practice | `com.apps.englishteach.practice` | Practice sessions that select questions for a learner | `learner :: domain`, `question :: domain` |
| Evaluation | `com.apps.englishteach.evaluation` | Submitting a practice attempt and recording dimensional feedback | `learner :: domain`, `question :: domain`, `practice :: domain` |
| Progress | `com.apps.englishteach.progress` | Activity counts derived from completed evaluations | `learner :: domain`, `evaluation :: domain` |

Learner and Question are explicit leaf modules. Their `allowedDependencies`
is empty, and `ModularMonolithArchitectureTests` additionally asserts with
ArchUnit that neither module depends on another EnglishTeach module.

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
  outbound ports. Services use constructor injection.
- `web` and `infrastructure` are reserved for thin inbound/outbound adapters.
  Controllers map transport data to application calls and contain no business
  rules. Adapters implement the `application` ports. Neither layer exists yet;
  PER-31 establishes the domain and application boundaries they will plug into.

### Layer rules

- Domain types do not depend on Spring, Jakarta, Jackson, Hibernate, or any
  other framework. `package-info.java` is the only permitted metadata
  dependency at the module boundary.
- Application services orchestrate domain behavior and depend only on domain
  types and outbound port interfaces.
- Values are immutable records; closed sets of states are enums.
- Validation belongs at the boundary of the domain constructors/factories and
  is repeated by application services where external input enters.
- No AI provider, authentication, persistence or frontend implementation is
  part of PER-31.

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

Aggregate root: `Question` (identity `QuestionId`). A question is an open
interview prompt, never a quiz item, so it has no answer options and no
correct/incorrect flag.

| Field | Type |
| --- | --- |
| `id` | `QuestionId` |
| `prompt` | `String` (1..1000 characters, trimmed) |
| `category` | `InterviewCategory` (`BEHAVIORAL`, `TECHNICAL`) |
| `difficulty` | `QuestionDifficulty` (`EASY`, `MEDIUM`, `HARD`) |
| `expectedCompetencies` | non-empty immutable `List<String>` of unique trimmed values (1..200 characters each) |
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

Timeline invariants enforced by construction and transitions:

- `CREATED` has neither `startedAt` nor `finishedAt`.
- `IN_PROGRESS` has `startedAt`, no `finishedAt`, and `createdAt <= startedAt`.
- `COMPLETED` has both timestamps and `createdAt <= startedAt <= finishedAt`.
- `ABANDONED` has `finishedAt` with `createdAt <= finishedAt`; when `startedAt`
  is present it must satisfy `createdAt <= startedAt <= finishedAt`.

### Practice attempt

Immutable `PracticeAttempt` (identity `PracticeAttemptId`) identifies the
submitted answer that an evaluation scores.

| Field | Type |
| --- | --- |
| `id` | `PracticeAttemptId` |
| `practiceSessionId` | `PracticeSessionId` |
| `questionId` | `QuestionId` |
| `inputMode` | `InputMode` (`TYPED`, `SPOKEN`) |
| `answer` | non-blank trimmed `String` |
| `submittedAt` | `Instant` |

PER-31 adds the attempt value only; it does not implement a submission
workflow.

### Evaluation

Aggregate root: `Evaluation` (identity `EvaluationId`). An evaluation always
identifies the submitted `PracticeAttempt`. A completed evaluation owns an
immutable `EvaluationResult` made of dimensional feedback.

| Field | Type |
| --- | --- |
| `id` | `EvaluationId` |
| `attempt` | `PracticeAttempt` |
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
- The result's `evaluatedAt` must fall between `createdAt` and `updatedAt`.

### Dimensional feedback

`EvaluationResult` holds a non-empty, unique-per-dimension
`List<DimensionFeedback>` and its `evaluatedAt` time. It deliberately has no
overall score, no accuracy percentage and no pass/fail threshold.

`DimensionFeedback`:

| Field | Type |
| --- | --- |
| `dimension` | `EvaluationDimension` (`GRAMMAR`, `CLARITY`, `RELEVANCE`, `TECHNICAL_COMMUNICATION`, `PRONUNCIATION`) |
| `score` | `Optional<Integer>`, bounded 0..100; empty means the dimension was not evaluated |
| `feedback` | non-blank `String` |
| `strengths`, `improvements` | immutable `List<String>` |
| `suggestedAnswer` | `String` (trimmed; may be empty) |
| `rubricVersion` | non-blank `String` |

Typed attempts must not carry a pronunciation score. A `PRONUNCIATION`
dimension may appear with an empty score to state that it was not evaluated,
but a typed attempt cannot provide a numeric pronunciation value. Pronunciation
is only scored for input modes that support it.

### Learner progress

Aggregate root: `LearnerProgress` (identity `LearnerId`). Progress records
activity only; it makes no mastery claim and stores no accuracy.

| Field | Type |
| --- | --- |
| `learnerId` | `LearnerId` |
| `status` | `ProgressStatus` (`NOT_STARTED`, `IN_PROGRESS`) |
| `completedEvaluations` | `int` |
| `evaluationIds` | immutable `Set<EvaluationId>` of already-recorded evaluations |
| `updatedAt` | `Instant` |

- `NOT_STARTED` has no completed evaluations.
- The first distinct completed evaluation moves progress to `IN_PROGRESS` and
  increments `completedEvaluations`.
- Recording the same `EvaluationId` again is a no-op, so identical evaluations
  cannot be double counted.
- An evaluation for a different learner is rejected, preventing cross-learner
  contamination.
- `completedEvaluations` must always equal the number of recorded evaluation ids.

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

On this machine the global Gradle cache has a root-owned Lombok directory, so
an isolated cache can be used as an environment workaround, not a project
requirement:

```bash
GRADLE_USER_HOME=/tmp/opencode/gradle-home ./gradlew test
```

The architecture tests verify that Spring Modulith finds no cyclic or illegal
module dependency, that Learner and Question do not depend on other feature
modules at the ArchUnit level, that domain packages do not depend on framework
packages, and that application packages do not depend on adapters.

`EnglishTeachApplicationTests.contextLoads` is an existing integration test
that is intentionally preserved instead of disabled or expanded into PER-32.
Its observed failure is caused by the missing datasource
(`DataSourceProperties$DataSourceBeanCreationException`).
