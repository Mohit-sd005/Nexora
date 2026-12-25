# Nexora architecture

Status: approved on 26 December 2026 (Phase 0).

Nexora is a modular monolith: one application split into modules with strict
boundaries. It keeps one deployment and one database transaction, while each
module hides its internals.

## Approved decisions

| # | Decision | Reason |
| --- | --- | --- |
| 1 | Spring Boot 4.2.1 and Spring AI 2.1.1 on Java 21 | Spring AI 2.1 is built on Boot 4.2 |
| 2 | One repository with `backend/`, `frontend/` and `docs/` | A feature and its UI are reviewed together |
| 3 | Spring Modulith tests enforce module boundaries | The build fails when a module reaches into another's internals |
| 4 | One proposal table and one approval table, for people and agents | One set of approval rules |
| 5 | The Phase 2 agent is read-only, and basic run tracking moves to Phase 3 | Proposals need the approval module, and multi-agent runs need records for debugging |
| 6 | The branch and commit convention below | Each section gets its own branch and review |
| 7 | Supabase Auth signs people in, and Nexora decides what they may do | Nexora never stores passwords, and roles stay in its own database |

## Security rules

1. Every token's signature, issuer, expiry and audience are checked before it is used.
2. A valid sign-in proves who someone is. It does not give access to company data.
3. Access to an organization needs a membership in Nexora's database.
4. An organization ID or role sent by the browser or a model is never trusted.
5. Reading data never changes it. `GET` requests create nothing.

## Versions

| Part | Version |
| --- | --- |
| Java | 21 |
| Spring Boot | 4.2.1 |
| Spring AI | 2.1.1 |
| Spring Modulith | 2.2.0 |
| Flyway | The version managed by Spring Boot (12.11.0) |
| React | 19.3.1 |
| Vite | 8.4.6 |
| TypeScript | 6.0.3, because typescript-eslint 8.77.0 needs a version below 6.1 |
| Database | PostgreSQL, hosted on Supabase |

## Local development

| Part | Where it runs |
| --- | --- |
| React frontend | `localhost:5173` |
| Spring Boot backend | `localhost:8080` |
| PostgreSQL | Supabase, in a project used only for development |
| PostgreSQL for tests | Temporary local PostgreSQL, started and removed by the test run |
| OpenAI API | External service |

Docker is not needed for development. It packages the backend for deployment
in Phase 7. Database credentials come from environment variables and are never
committed.

Integration tests start with a clean database, run the Flyway migrations first,
and never use the development database. Spring profiles keep the two
configurations separate. Unit tests do not need a database.

## Modules

Backend modules are packages under `com.nexora`.

| Module | Contents |
| --- | --- |
| `shared` | IDs, error format, trusted request context |
| `identity` | Users, memberships, roles, JWT checks |
| `organization` | Organizations, employees, teams |
| `work` | Projects, tasks, task history |
| `approval` | Proposals, decisions, execution |
| `analytics` | Read-only calculations |
| `audit` | Audit log |
| `ai` | Supervisor, agents, tools, runs, conversations |
| `knowledge` | Company documents (Phase 6) |

Rules:

1. `ai` may call business modules. Business modules never call `ai`.
2. A module exposes services and DTOs. Its entities and repositories stay private.
3. `approval` defines an executor interface, and `work` implements it.
4. Business rules and transactions live in services, which the REST API and the AI tools share.

## Agent design

The model chooses what to do next. Java decides whether it is allowed.

| Class | Responsibility |
| --- | --- |
| `AgentOrchestrator` | Starts a run, sets its limits and deadline, saves its status |
| `SupervisorAgent` | Lets the model choose specialists and combine their findings |
| `SpecialistAgent` | Common interface with a typed request and result |
| `TaskManagementAgent` | Overdue, blocked and project work |
| `WorkforceAgent` | Employees, skills and workload |
| `AnalyticsAgent` | Explains figures calculated in Java or SQL |
| `AgentToolRegistry` | Gives each agent only its own tools |
| `AgentExecutionContext` | Holds the signed-in user, organization, role and run ID |
| `RunBudget` | Counts delegations, tool calls and model calls across the whole run |
| `AgentExecutionService` | Records runs, steps and tool calls |
| `ApprovalService` (in `approval`) | Checks the approver and the exact proposal, then executes it |

Rules:

1. Specialists are exposed to the Supervisor as delegation tools. No keyword routing.
2. Identity and organization come from the backend through `ToolContext`, never from the model.
3. Tools call domain services, never repositories or SQL.
4. Agents cannot approve actions.
5. Conversation history lives in Nexora's own tables. Spring AI's `ChatMemory` is deprecated.
6. Long runs return a run ID, and the UI polls for status.

## Database tables by phase

Every migration adds only what its phase uses.

| Phase | Tables |
| --- | --- |
| 1 | `organizations`, `users`, `organization_memberships`, `teams`, `employees`, `projects`, `tasks`, `task_history`, `audit_logs` |
| 2 | `agent_conversations`, `agent_messages` |
| 3 | `agent_runs`, `agent_steps`, `agent_tool_calls` |
| 4 | `action_proposals`, `approvals` |

Rules:

1. Primary keys are UUIDs. Organization-owned tables carry `organization_id`, and their foreign keys include it.
2. Overdue is calculated, not stored.
3. `tasks` has a `version` column to detect stale proposals.
4. An employee can exist without a login.
5. `SUPER_ADMIN` is a platform flag. `ORG_ADMIN`, `MANAGER` and `EMPLOYEE` belong to a membership.

## Branches and commits

- `main` holds finished phases only, each tagged, such as `v0.1.0`.
- `develop` holds reviewed work. Nothing is committed to it directly.
- Section branches start from `develop` and return to it through a pull request.
- Branch names use `type/phase-section`, such as `feature/p1-identity`.
- Commits use `type(module): what changed`, with one logical change each. The module is left out when none applies.
- Types: `feat`, `fix`, `test`, `docs`, `refactor`, `build`, `chore`.
