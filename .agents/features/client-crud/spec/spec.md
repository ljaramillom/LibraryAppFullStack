# Client CRUD

| | |
| --- | --- |
| **Status** | Draft — specification only, not implemented |
| **Date** | 2026-12-04 |
| **Scope** | `libraryapp-backend` + `libraryapp-frontend` |
| **Reference** | Backend: existing `Client` vertical (`ClientController`, `ClientServiceImpl`, `defaultMapper`). Frontend: `category-crud` spec (layout, tokens, `ConfirmDialogComponent`, store pattern). Design: **Propuesta A · Barra lateral**, board `A · Clientes` (`project/A-Clientes.dc.html` in the artifact "Biblioteca — Propuestas de diseño"). |

> Part 1 is the specification. Part 2 is written after the implementation and records what was implemented and verified.

---

# Part 1 — Specification

## Goal

A complete CRUD for `Client`: the REST endpoints that already exist in the backend, and a management screen in the frontend that follows the minimalist design of Proposal A (white sidebar, a searchable paginated table, dialogs for create/edit and delete, no Angular Material).

## Starting Point

The backend vertical already exists and is the contract this screen consumes. This spec does **not** rewrite it; it only lists what must stay true.

The frontend has no Client code. It depends on pieces defined by the `category-crud` spec: the layout shell with the sidebar, the CSS tokens in `styles.css`, `GenericService`, the store pattern and `ConfirmDialogComponent`. **If `category-crud` is not implemented yet, create those pieces exactly as that spec describes**, not a variant of them.

## Scope

In scope:

* Backend: review the existing vertical against this spec; **no backend change**.
* Frontend screen `Clientes`: header with "Nuevo cliente", search, table with pagination, create/edit dialog, delete confirmation, server error display.
* Sidebar entry `Clientes` and lazy route `/clients`.

Out of scope:

* A count or list of each client's reservations in the table. The design shows none. (The delete guard below uses the count without showing it.)
* Server-side search or pagination. Both are done in the browser on the full list.
* Sorting by column (the design shows no sort controls).
* Reservations screens, i18n of the UI, authentication, bulk operations.

## Data Model

| Entity field | Type | Rules | DTO field |
| --- | --- | --- | --- |
| `idClient` | `Integer` | identity, generated | `idClient` |
| `firstName` | `String` | required, max 70 | `firstName` |
| `lastName` | `String` | required, max 70 | `lastName` |
| `dni` | `String` | required, **exactly 8 digits** (`\d{8}`), unique (case-insensitive) | `dni` |
| `email` | `String` | required, valid email, max 100, unique (case-insensitive), **stored in lowercase** | `email` |

DTO and entity names are the same, so the controller uses `defaultMapper`. Keep it that way; do not add a `clientMapper`.

The frontend `Client` model mirrors the DTO. `idClient` is optional (absent on create).

## Contract

```
GET    /v1/clients        -> 200 OK + ClientDTO[]
GET    /v1/clients/{id}   -> 200 OK + ClientDTO
POST   /v1/clients        -> 201 Created + Location header, empty body
PUT    /v1/clients/{id}   -> 200 OK + ClientDTO
DELETE /v1/clients/{id}   -> 204 No Content
```

Errors, all with body `CustomErrorTemplate { datetime, message, path }`:

| Case | Status | `message` (from `messages.properties`) |
| --- | --- | --- |
| Bean validation fails | `400` | `field: message, ...` (`client.firstName.*`, `client.lastName.*`, `client.dni.*`, `client.email.*`) |
| Malformed JSON, non-numeric id | `400` | `error.malformedBody` / `error.typeMismatch` |
| Missing id (GET by id, PUT, DELETE) | `404` | `ID NOT FOUND: {id}` |
| Duplicate DNI on POST or PUT | `409` | `client.dni.duplicate` — "Ya existe un cliente con el DNI: {dni}" |
| Duplicate email on POST or PUT | `409` | `client.email.duplicate` — "Ya existe un cliente con el email: {email}" |
| DELETE of a client with reservations | `409` | `client.delete.hasReservations` |

Rules the backend already implements and must keep:

* A POST ignores any `idClient` in the body.
* PUT checks the `404` before the `409`; DNI is checked before email.
* The email is trimmed and lowercased before the uniqueness check and before saving.
* PUT sends the **full** DTO.

## Design — Proposal A

Source: board `A · Clientes`. Reuse the layout and tokens from `category-crud`; copy the inline SVG icons (plus, search, pencil, trash) from the board.

**Header**

* Left: `h1` "Clientes" and subtitle "Personas registradas que pueden hacer reservas." (14 px, `#5B6474`).
* Right, aligned to the bottom of the title: primary button "Nuevo cliente" with the plus icon. The header wraps on narrow screens.

**Search**

* One `type="search"` input, max width 420 px, with the search icon inside on the left (`padding-left: 42px`), placeholder "Buscar por nombre, DNI o email", and a visually hidden label "Buscar cliente".

**Table card** (border `#E5EAF2`, radius 14 px, horizontal scroll on overflow)

* Columns: `Cliente`, `DNI`, `Email`, `Acciones` (right-aligned).
* `Cliente`: avatar with initials (34 px circle, background `#EEF3FF`, `#1D4ED8`, 12 px, 700; first letter of `firstName` + first letter of `lastName`, uppercase; `aria-hidden`) and the full name `firstName lastName` (600).
* `DNI`: tabular numbers (`font-variant-numeric: tabular-nums`), `#3B4658`.
* `Acciones`: pencil and trash icon buttons (36 px) with `aria-label="Editar {full name}"` / `"Eliminar {full name}"`.
* The row whose delete dialog is open is highlighted: row background `#FFF6F5`, trash button background `#FDE8E6`, colour `#B42318`.
* Footer (13 px, `#5B6474`, padding 12 px 16 px, space-between): "Mostrando {from}–{to} de {total} clientes" on the left; "Página {n} de {pages}" on the right, between two icon buttons "Página anterior" / "Página siguiente" (disabled at the ends). The board draws only the text; the buttons are needed to move between pages.
* States: loading, one row "Cargando clientes…"; empty list, "Todavía no hay clientes."; search with no matches, "Ningún cliente coincide con «{term}»."; load error, the message and a "Reintentar" button that calls `ClientStore.reload()`.

**Create/edit dialog**

The board does not draw it, but Proposal A uses dialogs ("tablas y diálogos") and has no side form on this screen. Use a native `<dialog>` with the same frame as the delete dialog (max width 440 px, radius 16 px, padding 28 px, shadow `0 24px 48px rgba(15,23,42,.18)`, backdrop `rgba(15,23,42,.32)`):

* Title "Nuevo cliente" or "Editar cliente".
* Fields (44 px inputs, border `#D5DEEC`, radius 10 px, focus outline 2 px `#1D4ED8`): `Nombre *`, `Apellido *` (side by side when there is room), `DNI *` (`inputmode="numeric"`, `maxlength="8"`, placeholder "8 dígitos"), `Email *` (`type="email"`, `autocomplete="email"`).
* Field errors under each field, linked with `aria-describedby`. Server error (400/409) above the buttons, in a `role="alert"` block.
* Buttons right-aligned: "Cancelar" (secondary) and "Guardar" (primary).

**Delete dialog** (as drawn on the board)

* `role="alertdialog"`, `aria-labelledby` the title, `aria-describedby` the text.
* 44 px square icon (radius 12 px, background `#FDE8E6`, colour `#B42318`) with the trash icon.
* Title "¿Eliminar a {full name}?" (20 px, 700).
* Text: "Esta acción no se puede deshacer. Si el cliente tiene reservas registradas, el sistema no permitirá eliminarlo." (14 px, line-height 1.55, `#3B4658`).
* Buttons right-aligned: "Cancelar" (secondary) and "Eliminar" (danger: background `#B42318`, white).

**New tokens** (add to `styles.css` next to the ones from `category-crud`)

| Token | Value |
| --- | --- |
| `--danger` | `#B42318` (6.6:1 on white) |
| `--danger-soft` | `#FDE8E6` |
| `--danger-row` | `#FFF6F5` |
| `--avatar-bg` | `#EEF3FF` (same as `--primary-soft`) |

## Behaviour

* **List.** `ClientStore` (`httpResource`) loads `GET /v1/clients`. The component derives everything else with `computed()`: filtered list → current page → rows.
* **Search.** Filters as the user types, in the browser. The match is case- and accent-insensitive (`normalize('NFD')` + remove diacritics + lowercase) on `firstName + ' ' + lastName`, `dni` and `email`. The term is trimmed; an empty term shows all. Changing the term goes back to page 1.
* **Pagination.** 10 rows per page, in the browser. If a delete or a search leaves the current page empty, go to the last page that has rows.
* **Create.** "Nuevo cliente" opens the dialog empty; focus goes to "Nombre". "Guardar" sends `POST`. On `201`: close, `reload()`, polite status message "Cliente creado." (`aria-live="polite"`).
* **Edit.** The pencil opens the dialog with the row data (no extra GET). "Guardar" sends `PUT /{id}`. On `200`: close, `reload()`, "Cliente actualizado.".
* **Errors in the dialog.** On `400` or `409` the dialog stays open with the server message in its alert block, and the data the user typed is kept. On `404` (deleted elsewhere) close the dialog, `reload()`, and show the message in the status area.
* **Cancel.** "Cancelar", Escape or the backdrop closes the dialog without saving. Focus returns to the button that opened it.
* **Delete guard** (added by the `reservation` spec). The screen also loads `GET /v1/reservations` (`ReservationStore`) and counts reservations per `idClient` with `computed()`. When the count is > 0 the trash is `disabled` with a `title` and visually hidden text "Tiene {n} reservas; no se puede eliminar". If reservations cannot be loaded, delete stays enabled; the backend `409` still protects it.
* **Delete.** The trash highlights the row and opens the delete dialog; focus starts on "Cancelar". Only "Eliminar" sends `DELETE /{id}`. On `204`: close, `reload()`, "Cliente eliminado.". On `409` (has reservations): close and show the server message in the status area; the row stays.
* **Validation.** Mirrors the backend: names required, max 70; DNI required, exactly 8 digits; email required, valid format, max 100. Trim every field before validating and sending. The client form does **not** lowercase the email (the backend does it); the row shows what `GET` returns. "Guardar" is disabled while the form is invalid or a request is pending. Client messages reuse the backend copy (`messages.properties`), e.g. "El DNI debe tener exactamente 8 dígitos numéricos".

## Expected Files

Backend (existing; change only if the review finds a defect):

* `model/Client.java`, `dto/ClientDTO.java`, `repo/IClientRepo.java`
* `service/IClientService.java`, `service/impl/ClientServiceImpl.java`
* `controller/ClientController.java`

Frontend (relative to `src/app/`):

* `model/client.ts` — mirrors `ClientDTO`; `idClient?: number`.
* `services/client.service.ts` — `extends GenericService<Client>`, URL `${environment.HOST}/v1/clients`.
* `store/client.store.ts` — list `httpResource` with `$clients`, `$loading`, `$error`, `reload()`, like `CategoryStore` (`autoProvided: false`, provided at the route or component).
* `pages/forms/client.form.ts` — Signal Form (`@angular/forms/signals`) with the rules above.
* `pages/client/client.component.{ts,html,css}` — header, search, table, pagination, status area, dialog wiring.
* `pages/client/client-dialog/client-dialog.component.{ts,html,css}` — create/edit form inside a native `<dialog>`. Input: the client to edit or `null`; output: `closed(saved: boolean)`.
* `shared/components/confirm-dialog/confirm-dialog.component.ts` — from `category-crud`. Add an input `variant: 'primary' | 'danger'` (default `'primary'`) and an optional icon slot, so this screen gets the danger look without a second dialog component. Category keeps working unchanged.
* `layout/layout.component.html` — add the `Clientes` link (users icon) under "CATÁLOGO", after `Categorías`.
* `app.routes.ts` — child route `clients` with lazy `loadComponent`.
* `styles.css` — the new tokens and `.btn-d`, `.av`, `.mono`.

Reuse `ICRUD`, `CRUDImpl`, `IGenericRepo` in the backend and `GenericService` in the frontend. Do not modify shared abstractions beyond the `variant` input above. No UI library.

## Accessibility

* Pass AXE and WCAG AA (project rule).
* Search has a label (visually hidden), not just a placeholder.
* Both dialogs are modal (`showModal()`), labelled by their title, trap focus, close on Escape, and return focus to the button that opened them (or to the search field if that row no longer exists).
* Icon buttons carry the client's full name in their `aria-label`; SVGs and the avatar are `aria-hidden`.
* The page summary ("Mostrando … de …") is inside the polite live region so screen readers hear search results change.
* Touch targets: 36 px for icon buttons, 44 px for inputs and buttons.

## Acceptance Criteria

Legend: `[x]` = verified; `[ ]` = pending. Part 2 marks each one with how it was verified.

Backend:

* [ ] The five endpoints respond as described in the contract.
* [ ] Empty names, a DNI that is not 8 digits, or an invalid email are rejected with `400` and the `client.*` messages.
* [ ] A duplicate DNI or email (any case) is rejected with `409` on POST and on PUT; PUT keeping its own DNI and email is accepted.
* [ ] The email is stored and returned in lowercase.
* [ ] Deleting a client with reservations returns `409` with `client.delete.hasReservations`.
* [ ] A missing id returns `404` + `CustomErrorTemplate`.
* [ ] No backend file was changed for this feature.

Frontend:

* [ ] `/clients` renders inside the Proposal A layout with `Clientes` active in the sidebar.
* [ ] The table shows avatar initials, full name, DNI and email; loading, empty, no-match and error states render.
* [ ] Search filters by name, DNI or email, ignoring case and accents, and resets to page 1.
* [ ] Pagination shows 10 rows per page; the summary and page text are correct; prev/next disable at the ends.
* [ ] "Nuevo cliente" creates a client through the dialog; the list refreshes.
* [ ] The pencil edits a client through the dialog; the list refreshes.
* [ ] A `400` or `409` keeps the dialog open with the server message and the typed data.
* [ ] The trash is disabled for a client with reservations (after `reservation` is implemented).
* [ ] Delete highlights the row and asks for confirmation with the danger dialog; "Cancelar" does nothing, "Eliminar" removes the row; a `409` shows the reservations message.
* [ ] Client validation blocks invalid input with the backend messages.
* [ ] Category's delete confirmation still works after adding `variant` to `ConfirmDialogComponent`.
* [ ] The screen matches the board `A · Clientes` (layout, tokens, icons, copy, except the documented deviations).
* [ ] AXE reports no violations on `/clients`, with and without a dialog open.

Build:

* [ ] Backend compiles (`./mvnw clean compile`) and the context-load test passes (`./mvnw test`).
* [ ] Frontend builds (`npm run build`, AOT).

## Verification Plan

1. Backend: `./mvnw clean compile`, `./mvnw test`.
2. Start the backend and call each endpoint with `testdata/client.json`, including `400` (bad DNI, bad email), `404`, `409` (duplicate DNI, duplicate email in different case, client with reservations). Delete every row you create; do not leave test data in the shared database.
3. Frontend: `npm run build`; then `npm start` and exercise every criterion in a browser against the running backend, with at least 11 clients to see two pages, at desktop width and at ~400 px.
4. Record in Part 2 what was run, the result, and anything not exercised.

## Deviations from the Design

1. **"Cédula" → "DNI".** The board labels the column "Cédula" and shows 10-digit values. The backend validates a DNI of **exactly 8 digits** and all its messages say "DNI". The screen follows the backend: column, field, placeholder and search hint say "DNI". **Decided (2026-12-04):** the library registers an 8-digit DNI; the board's "Cédula" and its 10-digit sample values are not followed.
2. **Page buttons.** The board shows only "Página 1 de 1"; the spec adds previous/next buttons so more than one page is reachable.
3. **Create/edit dialog.** Not drawn on the board; built with the delete dialog's frame.

## Open Questions

1. ~~**Delete guard.**~~ Resolved in the `reservation` spec: delete is disabled for clients with reservations, counted in the frontend from `GET /v1/reservations` (see Behaviour). No backend change. The guard depends on `ReservationStore`, so it is implemented together with (or after) the `reservation` spec.

---

# Part 2 — Implementation

*Pending. Fill in after implementing: files changed, deviations from Part 1, and verification (what was run, what was not).*
