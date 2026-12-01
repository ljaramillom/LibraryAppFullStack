# DB Entities - JPA model generated from the diagram

| | |
| --- | --- |
| **Status** | Draft |
| **Date** | 2026-11-30 |
| **Scope** | `libraryapp-backend` |
| **Affects** | `com.mitocode.model.*`, `../resources/sql_output/schema-backup.sql` |
| **Reference** | `.agents/features/dbentity/resources/db_diagram.png` (source of truth for tables and relationships; from the spec folder, `../resources/db_diagram.png`) |

> Specification only. Part 2 is written after the implementation.

---

# Part 1 — Specification

## Problem

The project has the JPA configuration and one entity, `Category`, written by hand as a demonstration. The other entities of the book reservation system exist only as a diagram (`../resources/db_diagram.png`), which no compiler reads and which cannot be diffed against the code.

Typing the five tables by hand is slow and, worse, fails silently: a missing foreign key, a `length` that differs from the diagram, or a column name that Hibernate derives differently.

There is also no SQL anywhere for the schema. `ddl-auto: update` builds the tables in memory at boot, so recreating the database without the source code is impossible.

## Goal

Generate the complete JPA model of `com.mitocode.model` from the diagram, and **produce the SQL script of the resulting schema as a backup**.

Two deliverables:

1. The entity classes under `../../../../src/main/java/com/mitocode/model`.
2. `../resources/sql_output/schema-backup.sql`: the DDL of the schema those entities create, extracted without connecting to the database. The application never runs it; a person runs it with one command to rebuild the five tables on an empty database.

## Scope

In: the five tables of the diagram as five entities, and the SQL backup script.

Out: DTOs, repositories, services, controllers, seed data, Flyway/Liquibase, the reservation business logic (section 3.4 of the plan), and anything not in the diagram.

The rule "a reservation has at least one book" is enforced by the service inside the transaction, not by the model. That point belongs to the `reservation-register` spec.

## Rules

* **Overwrite, never merge.** The package must end up with exactly the five classes in the "Entity Model" section. The existing `Category` class is rewritten to comply with this spec.
* The existing `Repo`, `Service` and `Controller` classes (`CategoryRepoImpl`, `ICategoryRepo`, `CategoryServiceImpl`, `ICategoryService`, `CategoryController`) are outside this spec. **They must keep compiling.** This requires `Category` to keep the all-fields constructor `(Integer, String, String, Boolean)`.
* `jakarta.persistence.*`. Lombok: `@Data @AllArgsConstructor @NoArgsConstructor @EqualsAndHashCode(onlyExplicitlyIncluded = true)`, with `@EqualsAndHashCode.Include` on the id. No business logic.
* Fields in camelCase; columns derived as snake_case. `@Column(name = ...)` only where noted. `@Table` only where noted.
* Ids: `@GeneratedValue(strategy = GenerationType.IDENTITY)` in every entity. The id is an `Integer`.
* Every `@ManyToOne`: `@JoinColumn(name = ..., nullable = false, foreignKey = @ForeignKey(name = "fk_..."))`, names in lowercase.
* All columns are `not null` unless noted otherwise.
* The diagram is followed literally, except as stated in "Deviations and Assumptions".

## Entity Model

Notation: `!` = `nullable = false`; number = `length`; `UK` = unique. The id carries no marker: it is identity.

* **category** (`Category`): `idCategory`, `name` 50! UK, `description` 150!, `enabled` `Boolean`!
* **book** (`Book`): `idBook`, `title` 150!, `author` 100!, `isbn` 17! UK, `available` `Boolean`!, `category` → `category` (`fk_book_category`, column `id_category`)
* **client** (`Client`): `idClient`, `firstName` 70!, `lastName` 70!, `dni` 20! UK, `email` 100! UK
* **reservation** (`Reservation`): `idReservation`, `reservationDate` `LocalDateTime`! (column `reservation_date`), `client` → `client` (`fk_reservation_client`, column `id_client`), `details` `List<ReservationDetail>` `@OneToMany(mappedBy = "reservation", cascade = CascadeType.ALL)`
* **reservation_detail** (`ReservationDetail`, `@Table(name = "reservation_detail", uniqueConstraints = @UniqueConstraint(name = "uk_reservation_detail_reservation_book", columnNames = {"id_reservation", "id_book"}))`): `idDetail`, `reservation` → `reservation` (`fk_reservation_detail_reservation`, column `id_reservation`, with `@OnDelete(action = OnDeleteAction.CASCADE)`), `book` → `book` (`fk_reservation_detail_book`, column `id_book`)

Mapping notes:

* In `Book` the field is named `category`, but the column is `id_category`. The same applies to `Reservation` (`client` / `id_client`) and `ReservationDetail` (`reservation` / `id_reservation`, `book` / `id_book`).
* `Category.enabled` changes from a nullable `Boolean` to a `not null` `Boolean`, following the general rule.
* `Category.name` becomes unique. It is not unique today.

## Deviations and Assumptions

* **`restrict` constraints.** The diagram asks for `restrict` on `book.id_category`, `reservation.id_client` and `reservation_detail.id_book`. Hibernate does not generate `on delete restrict`; these foreign keys have no `ON DELETE` clause, which PostgreSQL treats as `NO ACTION` (in practice the same effect). No annotation is added for this.
* **Cascade delete.** JPA's `cascade = CascadeType.ALL` does not create `on delete cascade` in the database. That is why `ReservationDetail.reservation` carries `@OnDelete(action = OnDeleteAction.CASCADE)`. The generated DDL must be checked: `on delete cascade` appears only on `fk_reservation_detail_reservation`.
* **Composite unique key.** The diagram marks `(id_reservation, id_book)` as unique. This is handled with `@UniqueConstraint` in `@Table` of `ReservationDetail`. It is not the primary key: `id_detail` remains the key.
* **Types and lengths.** They come from the diagram and the plan (section 3.2) and are a proposal. The Java types (`Integer`, `String`, `Boolean`, `LocalDateTime`) are also a proposal.
* **Table names.** They are the English names from the diagram (`category`, `book`, `client`, `reservation`, `reservation_detail`). None is a reserved word in PostgreSQL, so `@Table` is needed only on `reservation_detail` (for the unique constraint).
* **Resources folder.** The path `../resources` is relative to this spec folder, as in `db_diagram_spec.md`.

## SQL Backup Script

`../resources/sql_output/schema-backup.sql`: run against an empty database, the five tables appear with their named foreign keys.

Generate it without starting the application or connecting to the database: a throwaway JUnit test builds a Hibernate `Metadata` from the five classes and calls `SchemaCreatorImpl.generateCreationCommands(metadata, false)`. `SchemaExport` no longer exists in Hibernate 7. Configuration:

```
hibernate.dialect = org.hibernate.dialect.PostgreSQLDialect
hibernate.physical_naming_strategy = org.hibernate.boot.model.naming.PhysicalNamingStrategySnakeCaseImpl
hibernate.implicit_naming_strategy = org.springframework.boot.hibernate.SpringImplicitNamingStrategy
hibernate.boot.allow_jdbc_metadata_access = false
```

Write the `create table` statements first, then the `alter table ... add constraint` ones. Then delete the test.

## Data Contract

This spec defines no HTTP contract. The REST contract (`/v1/categories`, `/v1/books`, `/v1/clients`, `/v1/reservations`) is specified in each CRUD spec.

## Acceptance Criteria

* [ ] The five entities exist under `com.mitocode.model` and every column of the diagram is mapped.
* [ ] The package contains exactly the five classes; no demonstration class survives.
* [ ] `./mvnw -DskipTests compile` succeeds, and the existing `Repo`, `Service` and `Controller` classes still compile.
* [ ] Booting creates the five tables on an empty database.
* [ ] All five entities generate their id with identity.
* [ ] Every `@ManyToOne` declares a named lowercase `@ForeignKey`, and those names appear in the database.
* [ ] `reservation_detail` has the unique constraint `(id_reservation, id_book)`; inserting the same pair twice fails.
* [ ] Saving a `Reservation` with its `details` list persists the `reservation_detail` rows through the cascade, and deleting the `Reservation` removes them.
* [ ] Deleting a `Category` that has books fails on the foreign key (the book is not silently deleted).
* [ ] `../resources/sql_output/schema-backup.sql` exists, contains the five tables with their named foreign keys, and only `fk_reservation_detail_reservation` carries `on delete cascade`.

## Prerequisites

* `spring-boot-starter-data-jpa`, the PostgreSQL driver and Lombok on the classpath (already in `pom.xml`).
* `ddl-auto: update` in development.
* **Credentials outside the repository.** `src/main/resources/application.yaml` currently has the remote database URL, user and password as default values. Required:
  1. Remove the default values of `DB_URL`, `DB_USERNAME` and `DB_PASSWORD`, so the application requires the environment variables.
  2. Rotate the password in Supabase. Deleting the value from the file is not enough: it remains in Git history.
  3. Use a local PostgreSQL database for development and tests, as the plan indicates.
* The database must be empty or contain only the tables of this spec. Tables left by earlier tests are dropped by hand.

---

# Part 2 — Implementation Notes

Implemented on 2026-11-30.

## Files created or changed

* `src/main/java/com/mitocode/model/Category.java` (rewritten: `name` unique, `enabled` not null; `(Integer, String, String, Boolean)` constructor kept)
* `src/main/java/com/mitocode/model/Book.java` (new)
* `src/main/java/com/mitocode/model/Client.java` (new)
* `src/main/java/com/mitocode/model/Reservation.java` (new)
* `src/main/java/com/mitocode/model/ReservationDetail.java` (new)
* `src/main/resources/application.yaml` (default values of `DB_URL`, `DB_USERNAME`, `DB_PASSWORD` removed; the environment variables are now required)
* `.agents/features/dbentity/resources/sql_output/schema-backup.sql` (new, generated)

`CategoryRepoImpl`, `ICategoryRepo`, `CategoryServiceImpl`, `ICategoryService` and `CategoryController` were not touched.

The throwaway generator test (`src/test/java/com/mitocode/tmp/SchemaBackupGeneratorTest.java`) was created, run alone and deleted.

## Deviations found

* None from the Entity Model. Every column, length, uniqueness and FK name matches the spec and the diagram.
* The diagram does not draw the `restrict` / `cascade` actions or the `(id_reservation, id_book)` unique key; these come from the spec text.
* Hibernate (7.4.15) emits single-column unique keys inline (`... not null unique`) with database-generated names, not as named constraints. Only the composite key has an explicit name (`uk_reservation_detail_reservation_book`).
* The FKs are emitted as `alter table if exists ... add constraint ...`, with `references <table>` (no column list, so it points to the primary key).
* `reservation_date` is generated as `timestamp(6)` (Hibernate's mapping of `LocalDateTime`), the diagram says `timestamp`.
* The ids are `generated by default as identity` (not `always`), which is what Hibernate generates for `IDENTITY` on PostgreSQL.
* Hibernate warns that `hibernate.dialect` does not need to be set explicitly. It was kept, as the spec asks.
* The password rotation in Supabase (Prerequisites, step 2) cannot be done from code and is still pending for a person.
* `CLAUDE.md` ("Work in progress") still describes `Category` as missing its `jakarta` imports and `@Id`; that text is now out of date.

## Verification

Compiled:

* `./mvnw -DskipTests compile` before the changes: success.
* `./mvnw -DskipTests compile` after the changes (and after deleting the throwaway test): success. The existing `Repo`, `Service` and `Controller` classes compile without changes.

Executed:

* `./mvnw test -Dtest=SchemaBackupGeneratorTest`: 1 test, 0 failures. It built the Hibernate `Metadata` from the five classes with `allow_jdbc_metadata_access = false`; no database connection. Result: 5 `create table` and 4 `alter table ... add constraint foreign key`.
* Checked `schema-backup.sql`: the five tables, the four named FKs (`fk_book_category`, `fk_reservation_client`, `fk_reservation_detail_book`, `fk_reservation_detail_reservation`), and `on delete cascade` appears exactly once, on `fk_reservation_detail_reservation`.
* The context-load test (`LibraryappBackendApplicationTests`) was not run.

Not executed (they need a running database; the application was not started, neither against the remote database nor against a local PostgreSQL):

* Booting creates the five tables on an empty database.
* The FK names appear in the database.
* Inserting the same `(id_reservation, id_book)` pair twice fails.
* Saving a `Reservation` with `details` persists the rows by cascade, and deleting it removes them.
* Deleting a `Category` that has books fails on the FK.
* Running `schema-backup.sql` against an empty database.

Acceptance criteria status: entities and columns mapped, exactly five classes, compilation, identity ids, named lowercase `@ForeignKey` in the code, and the SQL script are met. The criteria that need a database are pending.
