# Book CRUD

| | |
| --- | --- |
| **Status** | Draft — specification only, not implemented |
| **Date** | 2026-12-04 |
| **Scope** | `libraryapp-backend` + `libraryapp-frontend` |
| **Reference** | Backend: existing `Book` vertical (`BookController`, `BookServiceImpl`, `bookMapper`). Frontend: `category-crud` (layout, tokens, Book model/service/store, `CategoryStore`) and `client-crud` (search + pagination, dialogs, `ConfirmDialogComponent` `danger` variant). Design: **Propuesta A · Barra lateral**, board `A · Libros` (`project/Main.dc.html` in the artifact "Biblioteca — Propuestas de diseño"). |

> Part 1 is the specification. Part 2 is written after the implementation and records what was implemented and verified.

---

# Part 1 — Specification

## Goal

A complete CRUD for `Book`: the REST endpoints that already exist in the backend, and a management screen in the frontend that follows Proposal A (white sidebar, search and category filter, paginated table, edit dialog, no Angular Material).

## Starting Point

The backend vertical already exists and is the contract this screen consumes. This spec does **not** rewrite it.

The frontend pieces this screen needs come from earlier specs. **If they are not implemented yet, create them exactly as those specs describe**, not a variant:

* From `category-crud`: layout shell, CSS tokens, `model/book.ts`, `services/book.service.ts`, `store/book.store.ts`, `CategoryStore`.
* From `client-crud`: the search + browser pagination pattern, the create/edit dialog frame, `ConfirmDialogComponent` with `variant: 'danger'`, and the `--danger*` tokens.

## Scope

In scope:

* Backend: review the existing vertical against this spec; **no backend change**.
* Frontend screen `Libros`: header with "Nuevo libro", search, category filter, table with pagination and rows-per-page, create/edit dialog, delete confirmation, server error display.
* Sidebar entry `Libros` (first under "CATÁLOGO") and lazy route `/books`. **`/` redirects to `/books`**: Libros is the home of the app (decided 2026-12-04; the board treats it as the main screen, `Main.dc.html`).
* The category select of the form offers **only active categories**. This closes Open Question 2 of `category-crud`.

Out of scope:

* Which reservations include a book. Delete relies on the backend `409`.
* Server-side search, filter or pagination.
* Sorting by column (the design shows no sort controls).
* Reservation screens, i18n, authentication, bulk operations, covers or images.

## Data Model

| Entity field | Type | Rules | DTO field |
| --- | --- | --- | --- |
| `idBook` | `Integer` | identity, generated | `idBook` |
| `title` | `String` | required (not blank), max 150 | `title` |
| `author` | `String` | required (not blank), max 100 | `author` |
| `isbn` | `String` | required (not blank), max 17, unique (case-insensitive), **trimmed** by the backend | `isbn` |
| `available` | `Boolean` | required | `available` |
| `category` | `Category` (`@ManyToOne`, `fk_book_category`) | required, must exist | `idCategory` (`Integer`) |

`bookMapper` maps `idCategory ↔ book.category.idCategory`. The DTO carries only the id: the **category name is resolved in the frontend** from `CategoryStore`.

`available` is also written by the reservation flow: registering a reservation sets the reserved books to `false` (`bookRepo.reserveIfAvailable`). This screen is where a librarian sets a returned book back to "Disponible".

The frontend `Book` model (from `category-crud`) mirrors the DTO: `idBook?`, `title`, `author`, `isbn`, `available`, `idCategory`.

## Contract

```
GET    /v1/books        -> 200 OK + BookDTO[]
GET    /v1/books/{id}   -> 200 OK + BookDTO
POST   /v1/books        -> 201 Created + Location header, empty body
PUT    /v1/books/{id}   -> 200 OK + BookDTO
DELETE /v1/books/{id}   -> 204 No Content
```

Consumed read only (owned by `category-crud`):

```
GET    /v1/categories   -> 200 OK + CategoryDTO[]
```

Errors, all with body `CustomErrorTemplate { datetime, message, path }`:

| Case | Status | `message` (from `messages.properties`) |
| --- | --- | --- |
| Bean validation fails | `400` | `field: message, ...` (`book.title.*`, `book.author.*`, `book.isbn.*`, `book.available.required`, `book.idCategory.required`) |
| Malformed JSON, non-numeric id | `400` | `error.malformedBody` / `error.typeMismatch` |
| Missing book id (GET by id, PUT, DELETE) | `404` | `ID NOT FOUND: {id}` |
| `idCategory` does not exist (POST, PUT) | **`404`** | `book.category.notFound` — "No existe la categoría con id: {id}" |
| Duplicate ISBN on POST or PUT | `409` | `book.isbn.duplicate` — "Ya existe un libro con el ISBN: {isbn}" |
| DELETE of a book that appears in reservations | `409` | `book.delete.hasReservations` |

Rules the backend already implements and must keep:

* A POST ignores any `idBook` in the body.
* PUT order: book `404` → ISBN `409` → category `404`.
* The ISBN is trimmed before the uniqueness check and before saving. Its format (ISBN-10/13, hyphens) is **not** validated.
* The backend does **not** reject an inactive category. Keeping inactive categories out of new books is a frontend rule (see Behaviour).
* PUT sends the **full** DTO.

## Design — Proposal A

Source: board `A · Libros`. Reuse the layout and tokens; copy the inline SVG icons (plus, search, pencil, trash, chevrons, close) from the board.

**Header**

* Left: `h1` "Libros" and subtitle "Registra, edita y elimina los libros del catálogo." (14 px, `#5B6474`).
* Right: primary button "Nuevo libro" with the plus icon. The header wraps on narrow screens.

**Toolbar** (flex, wraps, gap 12 px)

* Search (`flex: 1 1 320px`): `type="search"`, search icon inside on the left, placeholder "Buscar por título, autor o ISBN", visually hidden label "Buscar libro".
* Category filter (`flex: 0 1 220px`): a `<select>` with "Todas las categorías" first, then **every** category (active and inactive) sorted by name; inactive ones end in " (inactiva)". Visually hidden label "Filtrar por categoría".

**Table card** (border `#E5EAF2`, radius 14 px, horizontal scroll on overflow)

* Columns: `Título` (600), `Autor`, `ISBN` (tabular numbers, `#3B4658`), `Categoría` (name from `CategoryStore`), `Estado`, `Acciones` (right-aligned).
* `Estado` chip (26 px, radius 999 px, 12 px, 600): "Disponible" → background `#E8F0FF`, `#1D4ED8`; "No disponible" → background `#F1F3F6`, `#5B6474`.
* `Categoría` when the name cannot be resolved (categories still loading, or failed): `—` with `aria-label="Sin dato"`.
* `Acciones`: pencil and trash icon buttons (36 px), `aria-label="Editar {title}"` / `"Eliminar {title}"`.
* The row being edited is highlighted: background `#F5F8FF`, pencil with background `#EEF3FF` and colour `#1D4ED8`. The row being deleted uses the danger highlight from `client-crud` (`#FFF6F5`, trash `#FDE8E6` / `#B42318`).
* Footer (13 px, `#5B6474`, wraps): "Mostrando {from}–{to} de {total} libros" on the left; on the right "Filas por página" + a 36 px `<select>` (10, 20; default 10; `aria-label="Filas por página"`) + "Página anterior" / "Página siguiente" icon buttons (disabled at the ends).
* States: loading, "Cargando libros…"; empty list, "Todavía no hay libros."; no matches, "Ningún libro coincide con los filtros."; load error, message + "Reintentar" (`BookStore.reload()`).

**Create/edit dialog** (as drawn on the board; native `<dialog>`, `showModal()`)

* Frame: max width **520 px**, radius 16 px, padding 28 px, gap 20 px, shadow `0 24px 48px rgba(15,23,42,.18)`, backdrop `rgba(15,23,42,.32)`.
* Head: title "Nuevo libro" / "Editar libro" (20 px, 700) with the hint "Los campos marcados con * son obligatorios." (13 px, `#5B6474`); a close icon button (`aria-label="Cerrar"`) on the right.
* Fields: `Título *`, `Autor *`, then a two-column grid (one column under ~440 px): `ISBN *` (`maxlength="17"`, placeholder "978-…") and `Categoría *` (select).
* Checkbox "Disponible para reservar" (20 px, accent `#1D4ED8`). Checked by default on create.
* Field errors under each field (`aria-describedby`); server error above the buttons (`role="alert"`).
* Buttons right-aligned: "Cancelar" (secondary) and "Guardar" on create / "Guardar cambios" on edit (primary).

**Delete dialog**

Not drawn on the `Libros` board. Use `ConfirmDialogComponent` with `variant: 'danger'`, the same as `client-crud`: title "¿Eliminar «{title}»?", text "Esta acción no se puede deshacer. Si el libro aparece en reservas, el sistema no permitirá eliminarlo.", buttons "Cancelar" / "Eliminar".

**New tokens** (add to `styles.css`)

| Token | Value |
| --- | --- |
| `--chip-ok-bg` | `#E8F0FF` (with `--primary` text) |
| `--chip-off-bg` | `#F1F3F6` (with `--muted` text) |
| `--row-active` | `#F5F8FF` |

## Behaviour

* **Data.** `BookStore` loads `GET /v1/books`; `CategoryStore` loads `GET /v1/categories`. Both load in parallel. The component derives with `computed()`: a map `idCategory → Category`, then filtered list → current page → rows.
* **Search.** As the user types, in the browser; case- and accent-insensitive (same normalisation as `client-crud`) on `title`, `author` and `isbn`. For the ISBN, also compare with hyphens and spaces removed, so "9788437604947" finds "978-84-376-0494-7". Changing the term goes back to page 1.
* **Category filter.** Combines with the search (AND). "Todas las categorías" disables it. Changing it goes back to page 1.
* **Pagination.** 10 or 20 rows per page (default 10). Changing the page size goes back to page 1. If a delete or a filter leaves the current page empty, go to the last page that has rows.
* **Category options in the form.**
  * Create: only categories with `enabledCategory === true`, sorted by name. No option is pre-selected; the select starts on a disabled placeholder "Selecciona una categoría".
  * Edit: the active categories **plus the book's current category if it is inactive**, labelled "{name} (inactiva)". This keeps an existing book editable without forcing a category change. The book cannot be moved *to* another inactive category.
  * No active categories at all: the select is disabled with the text "No hay categorías activas" and a link "Ir a Categorías" (`/categories`); "Guardar" stays disabled.
* **Create.** "Nuevo libro" opens the dialog empty; focus on "Título". "Guardar" sends `POST`. On `201`: close, `BookStore.reload()`, polite status "Libro creado.".
* **Edit.** The pencil opens the dialog with the row data (no extra GET) and highlights the row. "Guardar cambios" sends `PUT /{id}`. On `200`: close, `reload()`, "Libro actualizado.".
* **Errors in the dialog.** `400`, ISBN `409` and category `404`: the dialog stays open with the server message and the typed data. On category `404` also `CategoryStore.reload()` so the select drops the missing category. On book `404` (deleted elsewhere): close, `reload()`, message in the status area.
* **Cancel.** "Cancelar", the close button, Escape or the backdrop closes without saving; focus returns to the opener.
* **Delete.** The trash opens the danger dialog; focus on "Cancelar". Only "Eliminar" sends `DELETE /{id}`. On `204`: close, `reload()`, "Libro eliminado.". On `409` (in reservations): close and show the server message in the status area; the row stays.
* **Category counts.** After create, edit or delete, the `Libros` count on the Categories screen changes. That screen reloads `BookStore` when it is entered (`category-crud` loads the books when the screen loads), so no cross-screen event is needed. If `BookStore` is provided at root, `category-crud` must call `reload()` on entry; if it is provided per route, a fresh instance already reloads.
* **Validation.** Mirrors the backend: title required, max 150; author required, max 100; ISBN required, max 17; category required; available boolean. Trim text fields before validating and sending. Client messages reuse the backend copy (`book.*` in `messages.properties`). "Guardar" is disabled while the form is invalid or a request is pending.

## Expected Files

Backend (existing; change only if the review finds a defect):

* `model/Book.java`, `dto/BookDTO.java`, `repo/IBookRepo.java`
* `service/IBookService.java`, `service/impl/BookServiceImpl.java`
* `controller/BookController.java`, `config/MapperConfig.java` (`bookMapper`)

Frontend (relative to `src/app/`):

* `model/book.ts`, `services/book.service.ts`, `store/book.store.ts` — from `category-crud`; unchanged unless a defect is found.
* `pages/forms/book.form.ts` — Signal Form (`@angular/forms/signals`) with the rules above.
* `pages/book/book.component.{ts,html,css}` — header, toolbar, table, pagination, status area, dialog wiring.
* `pages/book/book-dialog/book-dialog.component.{ts,html,css}` — create/edit form in a native `<dialog>`. Inputs: the book to edit or `null`, and the category options; output `closed(saved: boolean)`.
* `layout/layout.component.html` — add `Libros` (book icon) as the **first** link under "CATÁLOGO".
* `app.routes.ts` — child route `books` with lazy `loadComponent`; change the `''` redirect from `categories` to `books`.
* `styles.css` — the new tokens and `.chip`, `.ok`, `.no`.

Reuse `ICRUD`, `CRUDImpl`, `IGenericRepo`, `GenericService`, `ConfirmDialogComponent`. Do not modify shared abstractions. No UI library.

If `client-crud` was implemented with its dialog frame inside `client-dialog`, **do not copy it a second time**: extract the shared frame (`<dialog>` + head + close button + footer slot) into `shared/components/form-dialog/` and use it from both. Record it in Part 2.

## Accessibility

* Pass AXE and WCAG AA. Chip colours: `#1D4ED8` on `#E8F0FF` ≈ 5.9:1, `#5B6474` on `#F1F3F6` ≈ 5.4:1.
* The state chip is text, not colour alone.
* Search and filter have visually hidden labels.
* Dialogs are modal, labelled by their title, close on Escape, and return focus to the opener (or the search field if the row is gone).
* Icon buttons include the book title in their `aria-label`; SVGs are `aria-hidden`.
* The page summary is inside the polite live region.
* Touch targets: 36 px for icon buttons and the page-size select, 44 px for inputs and buttons.

## Acceptance Criteria

Legend: `[x]` = verified; `[ ]` = pending. Part 2 marks each one with how it was verified.

Backend:

* [ ] The five endpoints respond as described in the contract.
* [ ] Blank title, author or ISBN, a too long field, or a missing `available` / `idCategory` is rejected with `400` and the `book.*` messages.
* [ ] A non-existent `idCategory` returns `404` with `book.category.notFound`.
* [ ] A duplicate ISBN (any case, surrounding spaces ignored) returns `409` on POST and on PUT; PUT keeping its own ISBN is accepted.
* [ ] Deleting a book that appears in a reservation returns `409` with `book.delete.hasReservations`.
* [ ] A missing book id returns `404` + `CustomErrorTemplate`.
* [ ] No backend file was changed for this feature.

Frontend:

* [ ] `/` redirects to `/books`, which renders inside the Proposal A layout with `Libros` active and first in the sidebar.
* [ ] The table shows title, author, ISBN, category name, state chip and actions; loading, empty, no-match and error states render.
* [ ] Search by title, author or ISBN (with or without hyphens) works, ignoring case and accents.
* [ ] The category filter combines with the search; it lists inactive categories marked "(inactiva)".
* [ ] Pagination with 10/20 rows per page; summary text and prev/next are correct.
* [ ] "Nuevo libro" creates a book; the category select offers only active categories.
* [ ] Editing a book whose category is inactive shows that category marked "(inactiva)" and saves without changing it.
* [ ] Editing changes the "Disponible" chip when the checkbox changes.
* [ ] `400`, ISBN `409` and category `404` keep the dialog open with the server message and the typed data.
* [ ] Delete asks for confirmation (danger dialog); a `409` shows the reservations message and the row stays.
* [ ] After creating or deleting a book, the `Libros` count on `/categories` is correct when that screen is opened.
* [ ] The screen matches the board `A · Libros` (layout, tokens, icons, copy).
* [ ] AXE reports no violations on `/books`, with and without a dialog open.

Build:

* [ ] Backend compiles (`./mvnw clean compile`) and the context-load test passes (`./mvnw test`).
* [ ] Frontend builds (`npm run build`, AOT).

## Verification Plan

1. Backend: `./mvnw clean compile`, `./mvnw test`.
2. Start the backend. Create categories from `testdata/category.json` (one inactive) and books from `testdata/book.json` (replace the `{{category[n].idCategory}}` placeholders with the real ids). Call each endpoint, including `400`, `404` (book and category), `409` (duplicate ISBN with spaces/case changes). The "book in a reservation" `409` needs a reservation: create one with `testdata/reservation.json`, check the `409`, then delete the reservation. Delete every row you create.
3. Frontend: `npm run build`; then `npm start` and exercise every criterion in a browser against the running backend, with at least 11 books to see two pages, at desktop width and at ~400 px.
4. Record in Part 2 what was run, the result, and anything not exercised.

## Deviations from the Design

1. **Delete dialog.** Not drawn on `A · Libros`; uses the danger dialog from `A · Clientes`.
2. **Category options.** The board's selects show plain names. The spec marks inactive categories "(inactiva)" in the filter and in edit mode, and leaves them out of create.
3. **"Guardar" on create.** The board shows only edit ("Guardar cambios"); create uses "Guardar".

## Open Questions

1. **ISBN format.** The backend accepts any text up to 17 characters. Validating ISBN-10/13 (with check digit) would need a backend change in its own spec; this screen does not add a stricter client rule than the backend.

---

# Part 2 — Implementation

*Pending. Fill in after implementing: files changed, deviations from Part 1, and verification (what was run, what was not).*
