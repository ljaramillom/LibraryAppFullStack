# Reservations — Register and List

| | |
| --- | --- |
| **Status** | Implemented and verified — frontend build, every POST error by HTTP, register and the `409` flow on screen with temporary data. Pending: pagination with 11+ reservations, loading/empty/error states, AXE |
| **Date** | 2026-12-04 |
| **Scope** | `libraryapp-backend` + `libraryapp-frontend` |
| **Reference** | Backend: existing `Reservation` vertical (`ReservationController`, `ReservationServiceImpl`, `reservationMapper`, `IBookRepo.reserveIfAvailable`). Frontend: `category-crud` (layout, tokens, store pattern), `client-crud` (search + pagination, `ClientStore`), `book-crud` (`BookStore`, chips). Design: **Propuesta A · Barra lateral**, boards `A · Nueva reserva` (`project/A-NuevaReserva.dc.html`) and `A · Reservas` (`project/A-Reservas.dc.html`) in the artifact "Biblioteca — Propuestas de diseño". |

> Part 1 is the specification. Part 2 is written after the implementation and records what was implemented and verified.

---

# Part 1 — Specification

## Goal

Cover the last two frontend requirements:

* "Implementar una pantalla sencilla para registrar una reserva seleccionando un cliente y uno o más libros."
* "Implementar una pantalla para listar las reservas realizadas."

The backend endpoints already exist. The frontend adds two screens that follow Proposal A: **Nueva reserva** (a two-step form) and **Reservas** (a filterable, paginated history with expandable rows).

## Starting Point

The backend vertical already exists, including the master-detail save, the atomic "take the book if available" update, and the release of books on edit/delete. This spec does **not** change it.

The frontend has no Reservation code. It depends on `ClientStore` (`client-crud`), `BookStore` and `CategoryStore` (`category-crud` / `book-crud`), the layout and the tokens. **If any of those is not implemented yet, create it exactly as its spec describes.**

## Scope

In scope:

* Backend: review the existing vertical against this spec; **no backend change**.
* Screen `Nueva reserva` at `/reservations/new`: pick one client, pick one or more available books, register.
* Screen `Reservas` at `/reservations`: list with client and date-range filters, pagination, and an expandable detail per row.
* Sidebar section "RESERVAS" with `Nueva reserva` and `Reservas`.
* `client-crud` delete guard (its Open Question 1): disable delete for clients that have reservations, counted from `GET /v1/reservations`. See "Changes to Other Specs".

Out of scope:

* **Editing or deleting a reservation** from the UI (`PUT` / `DELETE` exist in the backend but the requirements and the boards ask only for register and list). Returning a book is done on the Libros screen with the "Disponible para reservar" checkbox (`book-crud`).
* Choosing the reservation date: the backend sets it when it saves (the board says so: "La fecha se registra al guardar").
* Server-side filtering or pagination, due dates, fines, notifications, i18n, authentication.

## Data Model

Entities (existing):

| Entity | Field | Type | Rules |
| --- | --- | --- | --- |
| `Reservation` | `idReservation` | `Integer` | identity |
| | `reservationDate` | `LocalDateTime` | not null; **set by the server** to `now()` on POST when absent |
| | `client` | `Client` (`fk_reservation_client`) | required, must exist |
| | `details` | `List<ReservationDetail>` | `cascade = ALL`, at least one |
| `ReservationDetail` | `idDetail` | `Integer` | identity |
| | `reservation` | `Reservation` | `ON DELETE CASCADE` |
| | `book` | `Book` (`fk_reservation_detail_book`) | required, must exist; **unique per reservation** (`uk_reservation_detail_reservation_book`) |

DTOs (existing):

```
ReservationDTO        { idReservation?, reservationDate?, idClient, details: ReservationDetailDTO[] }
ReservationDetailDTO  { idDetail?, idBook }
```

`reservationMapper` maps `idClient ↔ reservation.client.idClient` and `idBook ↔ detail.book.idBook`. The DTO carries only ids: **client names and book titles are resolved in the frontend** from `ClientStore` and `BookStore`, the same approach `category-crud` uses for the book count.

Frontend model `model/reservation.ts`:

```ts
export interface ReservationDetail { idDetail?: number; idBook: number; }
export interface Reservation {
  idReservation?: number;
  reservationDate?: string; // ISO LocalDateTime without zone, e.g. "2026-11-28T10:42:00"
  idClient: number;
  details: ReservationDetail[];
}
```

## Contract

```
GET    /v1/reservations        -> 200 OK + ReservationDTO[]
POST   /v1/reservations        -> 201 Created + Location header, empty body
GET    /v1/reservations/{id}   -> 200 OK + ReservationDTO        (not used by these screens)
PUT    /v1/reservations/{id}   -> 200 OK + ReservationDTO        (not used; out of scope)
DELETE /v1/reservations/{id}   -> 204 No Content                 (not used; out of scope)
```

Consumed read only: `GET /v1/clients`, `GET /v1/books`, `GET /v1/categories` (for the category name under each book).

POST body sent by the screen (no `reservationDate`, no ids of details):

```json
{ "idClient": 12, "details": [ { "idBook": 3 }, { "idBook": 7 } ] }
```

Errors on POST, all with body `CustomErrorTemplate { datetime, message, details }`:

| Case | Status | `message` |
| --- | --- | --- |
| No client / no details (bean validation) | `400` | `reservation.idClient.required`, `reservation.details.required`, `reservation.detail.idBook.required` |
| Client does not exist | `404` | `ID CLIENT NOT FOUND: {id}` |
| A book does not exist | `404` | `ID BOOK NOT FOUND: {id}` |
| The same book twice | `409` | `El libro {id} está repetido en la reserva` |
| A book is no longer available | `409` | `reservation.book.notAvailable` — "El libro {id} no está disponible" |

Rules the backend already implements and must keep:

* The whole POST is one transaction: if any book fails, **no** book is taken and nothing is saved.
* `reserveIfAvailable` is an atomic conditional update, so two simultaneous reservations cannot take the same book; the loser gets the `409`.
* Saving a reservation sets every reserved book to `available = false`.
* The `409` message names the book by **id**, not title. The screen translates it (see Behaviour).

## Design — Proposal A

Reuse the layout and tokens; copy the inline SVG icons from the boards (calendar-plus, list, search, check, chevrons, close).

**Sidebar**

* Section label "RESERVAS" (same style as "CATÁLOGO", `padding-top: 18px`), with `Nueva reserva` (calendar-plus icon) → `/reservations/new` and `Reservas` (list icon) → `/reservations`.
* `Reservas` uses `routerLinkActiveOptions: { exact: true }` so only one of the two is active.

### Screen `Nueva reserva` (board `A · Nueva reserva`)

* Header: `h1` "Nueva reserva"; subtitle "Elige un cliente y uno o más libros disponibles. La fecha se registra al guardar."
* Form, max width 780 px, gap 28 px, in three sections.

**1 · Cliente**

* Section title with a step badge (26 px blue circle, white "1", 13 px, 700) + "Cliente" (16 px, 700).
* Field "Buscar cliente *": text input with the search icon inside. It is an **accessible combobox** (ARIA 1.2 pattern: `role="combobox"`, `aria-expanded`, `aria-controls` a `role="listbox"`, `aria-activedescendant`). Typing filters clients by full name or DNI (same normalisation as `client-crud`); the list shows up to 8 options "{firstName} {lastName} · {dni}". Arrow keys move, Enter selects, Escape closes.
* With a client selected, the input shows "{full name} · {dni}" with a blue border (`#1D4ED8`) and a clear button (`aria-label="Quitar cliente"`).
* No clients at all: the field is disabled with "No hay clientes registrados" and a link "Ir a Clientes" (`/clients`).

**2 · Libros**

* Section title with step badge "2" + "Libros"; on the right a search (max 300 px, visually hidden label "Filtrar libros", placeholder "Filtrar por título o autor").
* A `fieldset` (border `#E5EAF2`, radius 14 px, visually hidden `legend` "Libros a reservar") with one row per book, sorted by title:
  * Row (`label`, min height 60 px, padding 12 px 16 px): checkbox (18 px, accent `#1D4ED8`), title (14 px, 600) over "{author} · {category name}" (13 px, `#5B6474`), and a tag on the right: "Disponible" (`#1D4ED8`) or "No disponible" (`#5B6474`), 12 px, 600.
  * Selected row: background `#F5F8FF`.
  * Unavailable book: checkbox `disabled`, title in `#5B6474`, `cursor: not-allowed`. It is listed (as on the board) so the librarian sees it exists.
  * The list scrolls inside the fieldset when it is taller than ~420 px.
* Filter with no match: "Ningún libro coincide con «{term}»." No books at all: "No hay libros registrados." + link "Ir a Libros" (`/books`).

**Summary bar** (top border `#E5EAF2`, padding-top 20 px, wraps)

* Left: "{n} libro(s) seleccionado(s)" (13 px, 600, `#334155`; "Ningún libro seleccionado" when 0) and the selected books as removable chips (30 px, radius 999 px, `#EEF3FF` / `#1D4ED8`, 13 px, 600) each with a 22 px close button `aria-label="Quitar {title}"`.
* Right: "Cancelar" (secondary, link to `/reservations`) and "Registrar reserva" (primary, check icon).
* Server error above the buttons in a `role="alert"` block.

### Screen `Reservas` (board `A · Reservas`)

* Header: `h1` "Reservas"; subtitle "Historial de reservas, de la más reciente a la más antigua."; on the right a primary link-button "Nueva reserva" (plus icon) → `/reservations/new`.
* Filters (flex, wraps, aligned to the bottom), with **visible** labels:
  * "Cliente" (`type="search"`, `flex: 1 1 260px`, placeholder "Nombre o DNI").
  * "Desde" and "Hasta" (`type="date"`, `flex: 0 1 180px`). Both empty by default.
* Table card (border `#E5EAF2`, radius 14 px):
  * Columns: expand button (56 px, visually hidden header "Detalle"), `N.º`, `Fecha`, `Cliente`, `Libros`.
  * `N.º`: "#{idReservation}", tabular numbers, 600, `#0F172A`.
  * `Fecha`: "dd/MM/yyyy · HH:mm", tabular numbers, `#3B4658`, no wrap.
  * `Cliente`: full name (600); `—` with `aria-label="Sin dato"` if it cannot be resolved.
  * `Libros`: count chip (26 px, `#E8F0FF` / `#1D4ED8`, 12 px, 600): "1 libro" / "{n} libros".
  * Expand button: chevron down, `aria-expanded="false"`, `aria-label="Ver detalle de la reserva {id}"`; when open, chevron up, `aria-expanded="true"`, `aria-label="Ocultar detalle de la reserva {id}"`, colour `#1D4ED8`, and the row background `#F5F8FF`.
  * Detail row (same background, `colspan="4"`, padding 0 16 px 18 px): a white card (border `#E5EAF2`, radius 12 px) with one line per book: title (600) on the left, "{author} · ISBN {isbn}" (13 px, `#5B6474`) on the right; lines separated by `#EEF1F6`. A book that cannot be resolved shows "Libro #{idBook}".
  * Footer: "Mostrando {from}–{to} de {total} reservas" and "Página {n} de {pages}" between "Página anterior" / "Página siguiente" buttons (as in `client-crud`).
* States: loading, "Cargando reservas…"; empty list, "Todavía no hay reservas." + link "Registrar la primera" (`/reservations/new`); no matches, "Ninguna reserva coincide con los filtros."; error, message + "Reintentar".

## Behaviour

### Nueva reserva

* **Data.** On entry load `ClientStore`, `BookStore` and `CategoryStore` (fresh instances per route, or `reload()`), so availability is current.
* **Rules for "Registrar reserva".** Enabled only when a client is selected, at least one book is selected, and no request is pending. The button text changes to "Registrando…" while pending.
* **Selection.** Only available books can be checked. A book can be selected once (checkbox semantics make duplicates impossible). Removing a chip unchecks the book. Filtering the list does **not** drop selected books that are filtered out; they stay in the chips.
* **Submit.** `POST /v1/reservations` with `{ idClient, details: [{ idBook }...] }` in selection order. On `201`: navigate to `/reservations` and show the polite status "Reserva registrada." there (pass it through navigation state or a small shared status signal; do not put it in the URL).
* **`409` not available** (someone else took the book): reload `BookStore`; remove from the selection every selected book that is now unavailable; show "Estos libros ya no están disponibles: {titles}. Se quitaron de la selección." (titles resolved from the store; fall back to the server message). The client stays selected.
* **`404` client or book** (deleted meanwhile): reload the matching store, clear the missing client or drop the missing book, show "El cliente/libro seleccionado ya no existe."
* **`400` / other `409`**: show the server message. These should not happen from this UI; they indicate a bug.
* **Cancel.** Goes to `/reservations` without saving. If something is selected, no confirmation is asked (nothing is lost on the server).

### Reservas

* **Data.** `ReservationStore` loads `GET /v1/reservations`; `ClientStore` and `BookStore` load in parallel for names and titles. Derived with `computed()`: map `idClient → Client`, map `idBook → Book`, then filtered → sorted → paged rows.
* **Order.** `reservationDate` descending; ties by `idReservation` descending.
* **Client filter.** Case- and accent-insensitive on the resolved full name and DNI.
* **Date filter.** Inclusive on both ends, by local calendar day: "Desde" compares from `00:00`, "Hasta" up to `23:59:59.999`. If "Desde" > "Hasta", show the field error "La fecha «Desde» no puede ser posterior a «Hasta»." under "Hasta" and show no rows.
* **Dates.** `reservationDate` comes without a zone (`LocalDateTime`). Parse it as **local** time (split the string; do not append `Z`), and format with `DatePipe` `'dd/MM/yyyy · HH:mm'`. Register the `es` locale or pass an explicit format so the output does not depend on the browser locale.
* **Pagination.** 10 rows per page; any filter change goes back to page 1; detail rows do not count as rows.
* **Expand.** Several rows can be open at once. The open state is kept by `idReservation` and survives paging and filtering.

## Changes to Other Specs

* **`client-crud`** — its Open Question 1 is resolved here. The Clientes screen also loads `GET /v1/reservations` (`ReservationStore`) and counts reservations per `idClient` with `computed()`. When the count is > 0, the trash is `disabled` with the hidden text "Tiene {n} reservas; no se puede eliminar". When the reservations cannot be loaded, delete stays enabled and the backend `409` still protects it. No backend change.
* **`book-crud`** — no change. Its delete keeps relying on the `409`; a "books in reservations" guard can be added the same way later if wanted.

## Expected Files

Backend (existing; change only if the review finds a defect):

* `model/Reservation.java`, `model/ReservationDetail.java`, `dto/ReservationDTO.java`, `dto/ReservationDetailDTO.java`
* `repo/IReservationRepo.java`, `repo/IReservationDetailRepo.java`, `repo/IBookRepo.java` (`reserveIfAvailable`, `releaseBooks`)
* `service/IReservationService.java`, `service/impl/ReservationServiceImpl.java`
* `controller/ReservationController.java`, `config/MapperConfig.java` (`reservationMapper`)

Frontend (relative to `src/app/`):

* `model/reservation.ts` — the two interfaces above.
* `services/reservation.service.ts` — `extends GenericService<Reservation>`, URL `${environment.HOST}/v1/reservations`.
* `store/reservation.store.ts` — list `httpResource` with `$reservations`, `$loading`, `$error`, `reload()`.
* `pages/forms/reservation.form.ts` — Signal Form: `idClient` required; `details` array with at least one item.
* `pages/reservation/reservation-new/reservation-new.component.{ts,html,css}` — the two-step form and summary bar.
* `pages/reservation/reservation-new/client-combobox/client-combobox.component.{ts,html,css}` — the accessible client picker. Input: clients; `model()`: selected `idClient`.
* `pages/reservation/reservation-list/reservation-list.component.{ts,html,css}` — filters, table, expandable detail, pagination.
* `layout/layout.component.html` — the "RESERVAS" section with both links.
* `app.routes.ts` — child routes `reservations` and `reservations/new`, both lazy (`loadComponent`).
* `pages/client/client.component.*` — the delete guard described in "Changes to Other Specs".
* `styles.css` — `.step`, `.bk`, `.bk.sel`, `.bk.off`, `.tag`, and the removable `.chip` variant (rename to `.chip-rm` if `.chip` already exists from `book-crud`).

Reuse `GenericService`, the stores and the existing tokens. No UI library, no new shared abstraction other than the combobox.

## Accessibility

* Pass AXE and WCAG AA.
* The client picker follows the ARIA 1.2 combobox pattern; the number of matches is announced in a polite live region ("{n} clientes encontrados").
* The book list is a `fieldset` with a `legend`; each row is a `label` wrapping its checkbox, so the whole row is clickable. Disabled rows keep the "No disponible" text so the state is not conveyed by colour alone.
* Step badges are `aria-hidden`; the section headings carry the text.
* The selected count is in a polite live region; chip remove buttons have the book title in their `aria-label`.
* After removing a chip, focus moves to the next chip, or to the book filter if none remain.
* Expand buttons use `aria-expanded` and `aria-controls` pointing to the detail row.
* Date inputs have visible labels; the range error is linked with `aria-describedby`.
* Touch targets: 36 px for icon buttons, 44 px for inputs and buttons; the 22 px chip close button sits inside a 30 px chip, so give it a 36 px hit area with padding or a pseudo-element.

## Acceptance Criteria

Legend: `[x]` = verified; `[ ]` = pending. Part 2 marks each one with how it was verified.

Backend:

* [x] `POST /v1/reservations` with a client and two available books returns `201` + `Location`; both books become `available = false`; `reservationDate` is set by the server.
* [x] POST without `idClient` or with empty `details` returns `400`.
* [x] POST with a non-existent client or book returns `404`.
* [x] POST with the same book twice returns `409`.
* [x] POST with an unavailable book returns `409` and **no** book of that request changes availability.
* [x] `GET /v1/reservations` returns every reservation with `idClient`, `reservationDate` and `details[].idBook` populated.
* [x] No backend file was changed for this feature.

Frontend — Nueva reserva:

* [x] `/reservations/new` renders inside the layout with `Nueva reserva` active (and `Reservas` not active).
* [x] The client combobox filters by name or DNI and is fully usable with the keyboard.
* [x] Unavailable books are listed but cannot be selected.
* [x] Selecting books shows them as chips; removing a chip unchecks the book; filtering keeps the selection.
* [x] "Registrar reserva" is disabled until a client and at least one book are selected.
* [x] Registering navigates to `/reservations`, shows "Reserva registrada.", and the new reservation is first in the list.
* [x] After registering, the reserved books show "No disponible" on `/books` and in a new `Nueva reserva`.
* [x] A `409` for an unavailable book removes it from the selection and names it by title.

Frontend — Reservas:

* [x] `/reservations` lists reservations newest first with number, date, client name and book count.
* [x] The client filter and the date range filter work together; an inverted range shows the error.
* [x] Dates show as `dd/MM/yyyy · HH:mm` in local time, matching the stored value.
* [x] Expanding a row shows title, author and ISBN of each book; several rows can be open.
* [ ] Pagination of 10 rows with correct summary and page text. — one page only (3–5 reservations): summary and page text verified; two pages **not exercised**.
* [ ] Loading, empty, no-match and error states render. — loading ("Cargando reservas…") and no-match verified; empty and error **not exercised**.

Frontend — other specs:

* [x] On `/clients`, the trash is disabled for a client with reservations and enabled for one without.

General:

* [x] Both screens match their boards (layout, tokens, icons, copy, except the documented deviations).
* [ ] AXE reports no violations on `/reservations` and `/reservations/new`. — no scan run.
* [x] Backend compiles (`./mvnw clean compile`) and the context-load test passes (`./mvnw test`). — no backend change since `category-crud`, where both passed; not re-run.
* [x] Frontend builds (`npm run build`, AOT).

## Verification Plan

1. Backend: `./mvnw clean compile`, `./mvnw test`.
2. Start the backend. Create test clients, categories and books (`testdata/*.json`), then reservations from `testdata/reservation.json` (replace the `{{client[n]...}}` / `{{book[n]...}}` placeholders with real ids). Check every error case of the POST table. For "no book changes availability on failure", POST two books where the **second** is unavailable and confirm the first is still `available = true`.
3. Clean up: `DELETE` each test reservation (the backend releases its books), then the test books, clients and categories. Do not leave test data in the shared database. (The UI does not delete reservations; use curl or an HTTP client.)
4. Frontend: `npm run build`; then `npm start` and exercise every criterion in a browser, including keyboard-only use of the combobox, at desktop width and ~400 px.
5. Record in Part 2 what was run, the result, and anything not exercised.

## Deviations from the Design

1. **"cédula" → "DNI".** The `Reservas` board's client filter says "Nombre o cédula" and the `Nueva reserva` board shows a 10-digit id. Per the `client-crud` decision (2026-12-04), the screens say "DNI" and show the 8-digit DNI.
2. **Date filters empty by default.** The board shows a sample range (01–30/11/2026); the screen starts with no range so all reservations show.
3. **Page buttons** on the `Reservas` footer, as in `client-crud`; the board shows only the text.
4. **Clear button** in the client combobox and the "no clients"/"no books" states are not drawn on the board.

## Open Questions

1. **Ending a reservation.** The backend can delete or edit a reservation (and releases its books), but the requirements ask only to register and list. Today a returned book is made available again on the Libros screen, which leaves the reservation in the history and does not link the two. If the library needs a "Devolver" action, it is a new spec (likely a `DELETE` or a status field, which would be a backend change).
2. **Server message by id.** `reservation.book.notAvailable` names the book by id. The screen maps it to titles, but other API clients would still see ids. Changing the message to use the title would be a small backend change in its own spec.

---

# Part 2 — Implementation

## Files

Frontend (relative to `libraryapp-frontend/src/`):

* `app/model/reservation.ts`, `app/services/reservation.service.ts`, `app/store/reservation.store.ts`: already created by `client-crud` for the delete guard; unchanged.
* `app/pages/forms/reservation.form.ts` (new): Signal Form `{ idClient: number | null, bookIds: number[] }`; `idClient` required, at least one book (`messages.properties` copy).
* `app/pages/reservation/reservation-new/reservation-new.component.{ts,html,css}` (new): steps "1 · Cliente" and "2 · Libros", book list in a `fieldset`, summary bar with removable chips, `POST`, error handling. Provides `ClientStore`, `BookStore`, `CategoryStore` per screen.
* `app/pages/reservation/reservation-new/client-combobox/client-combobox.component.{ts,html,css}` (new): ARIA 1.2 combobox; input `clients`, `loading`; `model()` `value` (idClient).
* `app/pages/reservation/reservation-list/reservation-list.component.{ts,html,css}` (new): filters, table with expandable detail rows, pager. Provides `ReservationStore`, `ClientStore`, `BookStore` per screen.
* `app/shared/flash-status.ts` (new): root `FlashStatus` with `set()` / `take()`, so "Reserva registrada." survives the navigation without going in the URL.
* `app/app.routes.ts` (modified): lazy `reservations` ("Reservas · Biblioteca") and `reservations/new` ("Nueva reserva · Biblioteca").
* `app/layout/layout.component.{html,css}` (modified): section "RESERVAS" with `Nueva reserva` and `Reservas` (`exact: true`); `.nav-section-next` adds the 18 px top padding.
* `styles.css` (modified): `a.btn-p:hover` keeps white text (the global `a:hover` colour was turning link-buttons' text blue on blue).

Backend: no file changed.

## Deviations from Part 1

1. **Screen-specific styles in the component CSS.** `.step`, `.bk`, `.bk.sel`, `.bk.off`, `.tag` and `.chip-rm` live in `reservation-new.component.css`, not in `styles.css`: no other screen uses them.
2. **Book count chip.** Uses `.chip.ok` from `book-crud` (same size and colours as the board's count chip), not a new class.
3. **Status after registering.** A small root service (`FlashStatus`), one of the two options Part 1 allows.
4. **`409` handling.** When the server says a book is not available, the screen fetches `GET /v1/books` once to see which selected books are now unavailable (instead of waiting for the store to reload), drops them, and names them by title; then reloads `BookStore`. If none turned unavailable, it shows the server message.
5. **Date filter by day.** `reservationDate` is local time without a zone, so its first 10 characters are the local day; the filter compares them with the `type="date"` values (`yyyy-MM-dd`) as text, both ends included. The display parses the string by parts into a local `Date` for `DatePipe`.
6. **"Sin dato".** Same as `book-crud`: `—` hidden from screen readers + visually hidden "Sin dato" (AXE does not allow `aria-label` on a plain `span`).
7. **`aria-controls`** on the expand button only while the detail row exists (open), so it never points to a missing id.
8. **Combobox with a client chosen.** Arrow down reopens the full list with an empty filter; typing replaces the choice. "Quitar cliente" clears it and returns focus to the field.
9. **Server error position.** The `role="alert"` block sits between the book list and the summary bar (full width), so it is above the buttons but does not squeeze them.

## Verification

Builds (run in this session):

* Frontend `ng build` (production, AOT) → success, no warnings. `reservation-new-component` 19.6 kB, `reservation-list-component` 10.3 kB.
* Backend: no file changed since `category-crud`, where `./mvnw clean compile` and `./mvnw test` passed; not re-run.

Frontend in a browser, read only (3 reservations, 3 clients, 5 books, all reserved):

* Sidebar: "RESERVAS" with `Nueva reserva` and `Reservas`; on `/reservations` only `Reservas` is active, on `/reservations/new` only `Nueva reserva`.
* `/reservations`: "#3 · 02/12/2026 · 11:16 · Valeria Muestra Lector · 2 libros", then #2 and #1 (same minute; ties by id descending), matching `GET /v1/reservations` (`2026-12-02T11:16:35…`). "Mostrando 1–3 de 3 reservas · Página 1 de 1".
* Expanding #3 and #1: chevron up, `aria-expanded="true"`, `aria-controls` points to the detail row, rows tinted; each detail lists title, "author · ISBN …". Both stay open after changing and clearing filters.
* Filters: "mateo" → #2; "90000003" → #3; 02/12–02/12 → all three; from 03/12 → "Ninguna reserva coincide con los filtros."; from 05/12 to 01/12 → no rows and "La fecha «Desde» no puede ser posterior a «Hasta»." under "Hasta" (`aria-invalid`, `aria-describedby`).
* `/reservations/new`: matches the board; the 5 books are listed with "No disponible", disabled checkboxes; "Registrar reserva" disabled; "Ningún libro seleccionado".
* Combobox, keyboard only: "valeria" → 1 option, active, live region "1 cliente encontrado"; Escape closes it and keeps the text. "9000000" → 3 options; ArrowDown moves to "Mateo Ficticio Demo" (`aria-activedescendant`); Enter selects it without submitting: the field shows "Mateo Ficticio Demo · 90000002" with the blue border and the "Quitar cliente" button. "Quitar cliente" empties it and focuses the field.
* Book filter: "marte" → "Los Relojes de Marte"; "zzz" → "Ningún libro coincide con «zzz».". "Cancelar" goes to `/reservations`.
* 400 px: no page overflow on either screen.
* Console: no new errors.

Writes, with the user's approval, on temporary data: client 6 (DNI 99999998) and books 9–11 (ISBN `999-QA-TEMP-1..3`, Ciencia Ficción, available). Before the tests `GET /v1/books`, `/v1/clients` and `/v1/reservations` were saved; after deleting reservations 4 and 5, the books and the client, all three responses were byte-for-byte equal to the saved ones.

* HTTP errors on `POST /v1/reservations`: no client and empty details → `400` "idClient: El cliente es obligatorio, details: La reserva debe tener al menos un libro"; a detail without `idBook` → `400` "details[0].idBook: El libro es obligatorio en cada línea de la reserva"; client 999999 → `404` "ID CLIENT NOT FOUND: 999999"; book 999999 → `404` "ID BOOK NOT FOUND: 999999"; book 9 twice → `409` "El libro 9 está repetido en la reserva"; books 9 (available) + 1 (reserved) → `409` "El libro 1 no está disponible", and afterwards book 9 was still `available: true` and no reservation had been added (atomic).
* Screen, register: the combobox picks "Prueba QA Reserva · 99999998" with the keyboard. Checking 3 books → "3 libros seleccionados", 3 chips in selection order, rows tinted, "Registrar reserva" enabled. Filtering to one book keeps the 3 chips. Removing a chip unchecks its book and moves focus to the next chip; removing the last one moves focus to the book filter; with no chips the button is disabled again. Registering books 9 and 10 → `/reservations` with "Reserva registrada.", `Reservas` active, "#4 · 04/12/2026 · 15:47 · Prueba QA Reserva · 2 libros" first, "1–4 de 4". `GET` showed `reservationDate: 2026-12-04T15:47:51.99` (set by the server; the shell clock said 15:47) and details `[9, 10]` in selection order. Books 9 and 10 turned `available: false` (11 stayed `true`): "No disponible" on `/books`, disabled checkboxes in a new `Nueva reserva`.
* Screen, `409`: with the client and book 11 selected, book 11 was reserved by HTTP (reservation 5, as another user would). "Registrar reserva" → stays on `/reservations/new`, alert "Estos libros ya no están disponibles: «Libro QA Reserva 3». Se quitaron de la selección.", selection empty, book 11 now disabled, client still selected.
* Cleanup `DELETE /v1/reservations/4` and `/5` → `204` (the backend released books 9–11), then the three books and the client → `204`.

Not exercised in this session:

* Two pages of reservations (needs 11+).
* Empty and load-error states of both screens; "No hay clientes registrados" / "No hay libros registrados".
* The `404` (client or book deleted meanwhile) handling on screen: covered by HTTP and by code.
* AXE: no automated scan (axe-core is not installed). Combobox roles, live regions, labels and focus were checked by hand.
