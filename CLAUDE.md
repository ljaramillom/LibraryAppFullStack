# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## Stack

Spring Boot 4.2.0 (Maven, Java 25), Spring MVC (`spring-boot-starter-webmvc`), Spring Data JPA, PostgreSQL, Lombok. Base package: `com.mitocode`.

## Commands

Use the Maven wrapper:

- Build / compile: `./mvnw clean compile`
- Run the app: `./mvnw spring-boot:run`
- All tests: `./mvnw test`
- Single test class: `./mvnw test -Dtest=LibraryappBackendApplicationTests`
- Single test method: `./mvnw test -Dtest=ClassName#methodName`

The only existing test is a `@SpringBootTest` context-load test, so it needs a reachable database (see below).

## Architecture

Layered structure, each layer defined by an interface (`I*`) plus an `*Impl` class:

`controller` (REST, `@RequestMapping("v1/...")`) → `service` (`ICategoryService` / `CategoryServiceImpl`) → `repo` (`ICategoryRepo` / `CategoryRepoImpl`) → `model` (entities).

- Dependencies are injected through Lombok `@RequiredArgsConstructor` with `private final` fields (no `@Autowired`).
- Business validation lives in the service layer (e.g. null-id check in `CategoryServiceImpl`).
- Lombok runs as an annotation processor configured explicitly in the `maven-compiler-plugin` executions in `pom.xml`. If you add another annotation processor, add it there too.

### Work in progress

The project is mid-migration from a stub to JPA:

- `CategoryRepoImpl` is a hardcoded stub that returns `new Category(id, "name", "description", true)`. It does not touch the database.
- `Category` is annotated `@Entity` but needs `jakarta.persistence` imports (Spring Boot 3+/4 uses `jakarta`, not `javax`) and an `@Id` field (`idCategory`) before it works as an entity.
- The intended next step is to replace `ICategoryRepo` / `CategoryRepoImpl` with a Spring Data `JpaRepository`.
- `CategoryController.getCategory()` currently always calls `validAndGetCategory(1)`.

## Configuration

`src/main/resources/application.yaml` connects to PostgreSQL (Supabase). Override it with the `DB_URL`, `DB_USERNAME` and `DB_PASSWORD` environment variables. `ddl-auto: update` means Hibernate alters the schema on startup.

The yaml currently contains a default password in plain text. Do not copy it into other files or commits. Prefer moving it to env vars only.

## Specs

`.agents/features/<feature>/spec` holds feature specs (currently `dbentity`, empty). Check there before implementing a feature.

## Agents, Skills

SKILLS are located in ./.agents/skills
AGENTS are located in ./.agents/subagents
FEATURES are located in ./.agents/features