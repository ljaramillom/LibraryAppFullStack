# Backend Input Normalization

| | |
| --- | --- |
| **Status** | Implemented and verified with unit and `@WebMvcTest` tests (47 pass). Not exercised against the running backend |
| **Date** | 2026-12-04 |
| **Scope** | `libraryapp-backend` only |
| **Reference** | Findings in Part 2 of `client-crud` (email with spaces → `400`, names stored untrimmed) and `category-crud` (unreadable `Content-Type` → `500`). Existing pattern: `BookServiceImpl.normalize` (ISBN trim), `ResponseExceptionHandler` (`CustomErrorTemplate` + `messages*.properties`). |

> Part 1 is the specification. Part 2 is written after the implementation and records what was implemented and verified.

---

# Part 1 — Specification

## Goal

Make the REST API tolerate surrounding whitespace in text fields and answer the right status for media-type errors, so that API clients other than the frontend (which already trims and always sends JSON) get the same results.

## Starting Point

* `ClientDTO.email` carries `@Email`. Bean Validation runs on the raw value, before `ClientServiceImpl.normalize` trims and lowercases it, so `"  a@b.com "` is rejected with `400 client.email.format`.
* `ClientServiceImpl` trims only the email; `firstName` / `lastName` are stored as sent (`" Prueba "`).
* `BookServiceImpl.normalize` trims only the ISBN; `title` / `author` are stored as sent.
* `CategoryServiceImpl` trims nothing: `" Novela "` is stored as is, and the case-insensitive duplicate check does not see it as equal to `"Novela"`. `CategoryDTO` has `@Size(min = 3 / 15)`, checked on the untrimmed value.
* `ResponseExceptionHandler` has no handler for `HttpMediaTypeNotSupportedException` / `HttpMediaTypeNotAcceptableException`; both fall into the generic `Exception` handler → `500`.

## Scope

In scope:

1. **Email trimmed before validation.** `ClientDTO.setEmail` trims (Jackson binds through the setter), so `@Email` and `@Size` see the trimmed value. The service keeps trimming and lowercasing.
2. **Text fields trimmed before storage.** `normalize()` in the service, on save and update, before the duplicate checks:
   * `ClientServiceImpl`: `firstName`, `lastName` (plus the existing email trim + lowercase).
   * `BookServiceImpl`: `title`, `author` (plus the existing ISBN trim).
   * `CategoryServiceImpl`: `name`, `description`.
   * `CategoryDTO.setNameCategory` / `setDescriptionCategory` also trim, because these fields have a **minimum** length: without it `"  ab  "` would pass `@Size(min = 3)` and be stored as `"ab"`. Client and book fields only have a maximum, which trimming can never break, and `@NotBlank` already rejects whitespace-only values.
3. **Media-type errors.** New handlers in `ResponseExceptionHandler`:
   * `HttpMediaTypeNotSupportedException` → `415`, message `error.mediaTypeNotSupported` (covers an unsupported and a malformed `Content-Type`).
   * `HttpMediaTypeNotAcceptableException` → `406`, message `error.mediaTypeNotAcceptable`.
   * Body: the usual `CustomErrorTemplate(datetime, message, details)`. Keys in `messages.properties`, `messages_en.properties`, `messages_fr.properties`.

Out of scope:

* A global Jackson string-trimming module (would also touch reservation fields and every future DTO).
* DNI: it stays strict (`\d{8}`, spaces rejected), as tested in `ClientDTOValidationTest`.
* Translating the hardcoded Spanish category duplicate message.
* Data already stored with surrounding spaces (no migration; the shared database is not modified).

## Contract

| Request | Before | After |
| --- | --- | --- |
| `POST /v1/clients` with `"email":"  Ana@Mail.com "` | `400 client.email.format` | `201`, stored `ana@mail.com` |
| `POST /v1/clients` with `"firstName":" Prueba "` | stored `" Prueba "` | stored `"Prueba"` |
| `POST /v1/categories` with `"nameCategory":" Novela "` when `Novela` exists | `201` (duplicate) | `409` |
| `POST /v1/categories` with `"nameCategory":"  ab  "` | `201`, stored `"  ab  "` | `400 name.size` |
| `POST` with `Content-Type: text/plain` or a malformed `Content-Type` | `500` | `415 error.mediaTypeNotSupported` |
| `GET` with an `Accept` the API cannot produce | `500` | `406` (see Open Questions) |

## Expected Files

* `dto/ClientDTO.java`, `dto/CategoryDTO.java`: trimming setters.
* `service/impl/ClientServiceImpl.java`, `BookServiceImpl.java`, `CategoryServiceImpl.java`: `normalize()`.
* `exception/ResponseExceptionHandler.java`: two handlers.
* `messages.properties`, `messages_en.properties`, `messages_fr.properties`: two keys each.
* Tests: `ClientDTOValidationTest`, `ClientServiceImplTest`, `CategoryServiceImplTest`, new `BookServiceImplTest`, `ClientControllerTest`.

## Acceptance Criteria

* `./mvnw clean compile` and `./mvnw test` pass.
* A client DTO with `"  ana@mail.com "` has no violations and the email reads `ana@mail.com`.
* Client, book and category services store trimmed text and run their duplicate checks on the trimmed value.
* `POST /v1/clients` with `text/plain` and with a malformed `Content-Type` → `415` with the `messages.properties` text; with `Accept: application/xml` → `406`.

## Verification Plan

Unit and `@WebMvcTest` tests only. No write against the shared database is required; if the running backend is used, only a temporary client (DNI 99999998) that is deleted afterwards.

## Open Questions

* **`406` body.** When the client does not accept JSON, Spring may not be able to write a JSON error body; the status must still be `406`.

---

# Part 2 — Implementation

## Files

Backend (relative to `libraryapp-backend/src/`):

* `main/java/com/mitocode/dto/TrimmedStringDeserializer.java` (new): Jackson 3 `ValueDeserializer<String>` that reads the string and trims it; `null` stays `null`.
* `main/java/com/mitocode/dto/ClientDTO.java`: `@JsonDeserialize(using = TrimmedStringDeserializer.class)` on `email`.
* `main/java/com/mitocode/dto/CategoryDTO.java`: the same on `nameCategory` and `descriptionCategory`.
* `main/java/com/mitocode/service/impl/ClientServiceImpl.java`: `normalize()` also trims `firstName` and `lastName` (save and update, before the duplicate checks).
* `main/java/com/mitocode/service/impl/BookServiceImpl.java`: `normalize()` also trims `title` and `author`.
* `main/java/com/mitocode/service/impl/CategoryServiceImpl.java`: new `normalize()` trims `name` and `description`, called in save and update before the duplicate-name check.
* `main/java/com/mitocode/exception/ResponseExceptionHandler.java`: `HttpMediaTypeNotSupportedException` → `415 error.mediaTypeNotSupported`; `HttpMediaTypeNotAcceptableException` → `406 error.mediaTypeNotAcceptable`.
* `main/resources/messages.properties`, `messages_en.properties`, `messages_fr.properties`: the two keys.
* Tests:
  * `test/.../dto/ClientDTOValidationTest.java`: JSON email `"  ana@mail.com "` reads as `ana@mail.com` with no violations.
  * `test/.../dto/CategoryDTOValidationTest.java` (new): name/description trimmed from JSON; `"   ab   "` and a short padded description give `name.size` and `description.size`.
  * `test/.../service/impl/ClientServiceImplTest.java`: first and last name trimmed on save and on update.
  * `test/.../service/impl/CategoryServiceImplTest.java`: trimmed on save and update; `" Novela "` hits the duplicate check as `"Novela"` → `409`.
  * `test/.../service/impl/BookServiceImplTest.java` (new): title, author and ISBN trimmed on save; title and author on update.
  * `test/.../controller/ClientControllerTest.java`: `POST` with `"  Ana@Mail.com "` → `201` and the service receives `Ana@Mail.com` (lowercasing stays in the service); `text/plain` → `415` with the message and `details`; malformed `Content-Type: garbage` → `415`; `Accept: application/xml` → `406`.

## Deviations from Part 1

1. **Deserializer instead of a setter.** Part 1 planned trimming setters. The first test showed Jackson 3 builds these DTOs through the Lombok `@AllArgsConstructor` (constructor parameter names), so a setter is never called and the email still got `400`. A field-level `@JsonDeserialize` applies to both constructor and setter binding. Consequence: trimming happens when the JSON is read, not when Java code calls `setEmail` / `new ClientDTO(...)`. The services still trim, so internal callers are covered at storage time.
2. **`406` has no body.** When the client accepts only XML, Spring cannot write the JSON `CustomErrorTemplate`, so it answers `406` with an empty body and the header `Accept: application/json, application/*+json`. The test asserts the status only. The `415` response does carry the usual JSON body.

## Verification

Run in this session, in `libraryapp-backend`:

* `./mvnw clean compile` → success.
* `./mvnw test` → 47 tests, 0 failures: `ClientControllerTest` 15, `ClientServiceImplTest` 11, `ClientDTOValidationTest` 10, `CategoryServiceImplTest` 4, `CategoryDTOValidationTest` 2, `BookServiceImplTest` 2, `BookMapperTest` 2, `LibraryappBackendApplicationTests` 1 (context load; reads the shared database's schema, writes nothing).
* The new controller test for the spaced email failed with `400 email: El email no tiene un formato válido` before the deserializer and passes after it, so it reproduces the original finding.

Not exercised:

* Requests against the running backend. No row of the shared database was created, changed or deleted.
* Category and book controllers by HTTP: their trimming is covered by the DTO and service tests; the exception handlers are global, so the client controller tests cover them for every controller.
* Rows already stored with surrounding spaces stay as they are (no migration).
