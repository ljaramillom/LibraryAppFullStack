# Reservation Queries

| | |
| --- | --- |
| **Status** | Implemented and verified: unit and `@WebMvcTest` tests (57 pass) and read-only requests against the running backend |
| **Date** | 2026-12-04 |
| **Scope** | `libraryapp-backend` only |
| **Reference** | Assignment, section 4 "Funcionalidades requeridas - Backend": "Listar las reservas registradas mostrando como mínimo: fecha, cliente y libros reservados" and "Permitir consultar las reservas de un cliente". |

> Part 1 is the specification. Part 2 is written after the implementation and records what was implemented and verified.

---

# Part 1 — Specification

## Goal

Cover the two reservation requirements that the backend did not meet on its own:

1. The reservation list shows the date, the client and the reserved books.
2. The reservations of one client can be queried.

## Starting Point

* `GET /v1/reservations` returned `reservationDate`, `idClient` and `details[].idBook`. These are only ids: client names and book titles were resolved by the frontend.
* There was no query by client. `IReservationRepo` only had `existsByClientIdClient`, which is used by the client-delete guard.

## Scope

In scope:

1. **Read-only display fields** on the existing DTOs:
   * `ReservationDTO`: `clientFirstName`, `clientLastName`, `clientDni`.
   * `ReservationDetailDTO`: `title`, `author`, `isbn`.
   * They carry `@JsonProperty(access = READ_ONLY)`: they appear in responses, and a POST or PUT that sends them has them ignored. Writes stay id-based.
   * `reservationMapper` maps them explicitly in the read direction (entity → DTO).
   * Every reservation endpoint gets them: list, by id, by client, and the PUT response.
2. **`GET /v1/reservations/client/{idClient}`:**
   * `200` with the client's reservations, newest first; reservations with the same date are ordered by id, highest first.
   * `200` with `[]` if the client exists and has no reservations.
   * `404` `ID CLIENT NOT FOUND: {id}` if the client does not exist. The message matches the one used when creating a reservation.
   * `400` for a non-numeric id, from the existing `MethodArgumentTypeMismatchException` handler.

Out of scope:

* Changing the frontend. The new fields are additive and the current screens keep using their own lookups.
* Pagination or date filters on the backend.
* Changing the order of `GET /v1/reservations`.

## Contract

```json
{
  "idReservation": 1,
  "reservationDate": "2026-12-02T11:16:35.273088",
  "idClient": 1,
  "clientFirstName": "Lucía",
  "clientLastName": "Ejemplo Prueba",
  "clientDni": "90000001",
  "details": [
    { "idDetail": 1, "idBook": 1, "title": "La Sombra del Virrey", "author": "Elena Inventada", "isbn": "978-0-00-000001-1" }
  ]
}
```

The POST and PUT bodies are unchanged: `{ "idClient", "details": [{ "idBook" }] }`.

---

# Part 2 — Implementation

## Files

Backend (relative to `libraryapp-backend/src/`):

* `main/java/com/mitocode/repo/IReservationRepo.java`: adds `findByClientIdClientOrderByReservationDateDescIdReservationDesc`.
* `main/java/com/mitocode/service/IReservationService.java`, `service/impl/ReservationServiceImpl.java`: add `findByClient(idClient)`. It returns `404` if `clientRepo.existsById` is false; otherwise it returns the repository list.
* `main/java/com/mitocode/controller/ReservationController.java`: adds `GET /client/{idClient}`.
* `main/java/com/mitocode/dto/ReservationDTO.java`, `dto/ReservationDetailDTO.java`: add the read-only fields.
* `main/java/com/mitocode/config/MapperConfig.java`: adds explicit read mappings for the new fields. The write maps are unchanged.
* Tests (new):
  * `test/java/com/mitocode/config/ReservationMapperTest.java`;
  * `test/java/com/mitocode/controller/ReservationControllerTest.java`;
  * `test/java/com/mitocode/service/impl/ReservationServiceImplTest.java`.

## Deviations from Part 1

None.

## Verification

* `./mvnw test` → 57 tests, 0 failures. The 10 new tests:
  * the mapper fills the display fields when reading;
  * the mapper keeps only ids when writing;
  * the list JSON has date, client and books;
  * by client: a list, an empty list, `404`, and `400` for a non-numeric id;
  * a POST that sends `clientFirstName` or `title` has them ignored;
  * service: returns the repository list, and `404` without a repository call for an unknown client.
* Against the running backend, read-only (3 clients, 3 reservations):
  * `GET /v1/reservations` returns the names, titles, authors and ISBNs.
  * `/client/1`, `/client/2` and `/client/3` each return that client's reservation with its books.
  * `/client/99999` → `404` "ID CLIENT NOT FOUND: 99999".
  * `/client/abc` → `400` "El parámetro idClient tiene un valor no válido".
* Not covered: the ordering with several reservations for one client. Each client has only one, so it is checked by the query name only.
