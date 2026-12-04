# Book CRUD

| | |
| --- | --- |
| **Status** | Implemented and verified — frontend build, API writes and the full screen flow on temporary books. Pending: two pages, loading/empty/error and "no active categories" states, AXE, and the delete-of-a-reserved-book `409` (code review only) |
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

Errors, all with body `CustomErrorTemplate { datetime, message, details }`:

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

* [x] The five endpoints respond as described in the contract.
* [x] Blank title, author or ISBN, a too long field, or a missing `available` / `idCategory` is rejected with `400` and the `book.*` messages.
* [x] A non-existent `idCategory` returns `404` with `book.category.notFound`.
* [x] A duplicate ISBN (any case, surrounding spaces ignored) returns `409` on POST and on PUT; PUT keeping its own ISBN is accepted.
* [ ] Deleting a book that appears in a reservation returns `409` with `book.delete.hasReservations`. — code review only (see Part 2).
* [x] A missing book id returns `404` + `CustomErrorTemplate`.
* [x] No backend file was changed for this feature.

Frontend:

* [x] `/` redirects to `/books`, which renders inside the Proposal A layout with `Libros` active and first in the sidebar.
* [ ] The table shows title, author, ISBN, category name, state chip and actions; loading, empty, no-match and error states render. — table and no-match verified; loading, empty and error **not exercised**.
* [x] Search by title, author or ISBN (with or without hyphens) works, ignoring case and accents.
* [x] The category filter combines with the search; it lists inactive categories marked "(inactiva)".
* [ ] Pagination with 10/20 rows per page; summary text and prev/next are correct. — one page only (5–7 books): summary and disabled arrows verified; two pages and switching to 20 **not exercised**.
* [x] "Nuevo libro" creates a book; the category select offers only active categories.
* [x] Editing a book whose category is inactive shows that category marked "(inactiva)" and saves without changing it.
* [x] Editing changes the "Disponible" chip when the checkbox changes.
* [x] `400`, ISBN `409` and category `404` keep the dialog open with the server message and the typed data. — ISBN `409` on screen; `400` and category `404` by HTTP and by code (the screen cannot send them with valid input).
* [ ] Delete asks for confirmation (danger dialog); a `409` shows the reservations message and the row stays. — confirmation verified; the `409` path not exercised.
* [x] After creating or deleting a book, the `Libros` count on `/categories` is correct when that screen is opened.
* [x] The screen matches the board `A · Libros` (layout, tokens, icons, copy).
* [ ] AXE reports no violations on `/books`, with and without a dialog open. — no scan run.

Build:

* [x] Backend compiles (`./mvnw clean compile`) and the context-load test passes (`./mvnw test`). — no backend change since `category-crud`, where both passed; not re-run.
* [x] Frontend builds (`npm run build`, AOT).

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

## Files

Frontend (relative to `libraryapp-frontend/src/`):

* `app/pages/forms/book.form.ts` (new): Signal Form; `validate()` on the trimmed text (150 / 100 / 17) and the category, with the `book.*` copy; `maxLength(isbn, 17)`. `idCategory` is the `<select>` value as text (`''` = none); it is sent as a number. `available` starts `true` on create.
* `app/pages/book/book.component.{ts,html,css}` (new): header, search, category filter, table with state chip, row highlight while editing or deleting, pager with rows per page, polite status area, both dialogs. Provides `BookStore` and `CategoryStore` per screen.
* `app/pages/book/book-dialog/book-dialog.component.{ts,html,css}` (new): create/edit form on the shared frame; reads the categories from the screen's `CategoryStore`.
* `app/shared/components/form-dialog/form-dialog.component.ts` (new): shared frame for create/edit dialogs: native modal `<dialog>`, title + hint "Los campos marcados con * son obligatorios.", "Cerrar" button, projected form; Escape, "Cerrar" and backdrop click close it; `wide` input for 520 px.
* `app/pages/client/client-dialog/client-dialog.component.{ts,html,css}` (modified): moved onto `FormDialogComponent` (gains the hint and the "Cerrar" button); behaviour unchanged.
* `app/shared/components/pager/pager.component.ts` (modified): optional `pageSizeOptions` input with a "Filas por página" select; `pageSize` is now a `model()` and changing it goes back to page 1. Clients does not pass options and looks the same.
* `app/app.routes.ts` (modified): lazy child `books` (title "Libros · Biblioteca"); `''` now redirects to `books`.
* `app/layout/layout.component.html` (modified): `Libros` (book icon) first under "CATÁLOGO".
* `styles.css` (modified): tokens `--chip-ok-bg`, `--chip-off-bg`; `.chip`, `.chip.ok`, `.chip.no`. (`--row-active` already existed from `client-crud`.)
* `model/book.ts`, `services/book.service.ts`, `store/book.store.ts`, `store/category.store.ts`: unchanged.

Backend: no file changed.

## Deviations from Part 1

1. **Shared dialog frame.** As Part 1 asked, the frame was extracted into `shared/components/form-dialog/` and both Clients and Books use it. Clients now also shows the hint and the "Cerrar" button.
2. **Dialog API.** Same as `client-crud`: `open(book | null)` and an output `closed(BookDialogResult)` (`created | updated | cancelled | missing`), instead of inputs and `closed(saved: boolean)`. The category options come from the screen's `CategoryStore` (injected), not from an input.
3. **Book `404` vs category `404`.** Both are `404`. A message starting with "ID NOT FOUND" (from `CRUDImpl.findById`) means the book is gone: close + status. Any other `404` is the missing category: the dialog stays open and `CategoryStore` reloads.
4. **Pager.** Reuses `client-crud`'s pager, extended with "Filas por página". It also keeps "Página x de y" between the arrows, which the Books board does not draw, so both screens look the same.
5. **"Sin dato".** `aria-label` on a plain `<span>` is not allowed by AXE (`aria-prohibited-attr`), so the cell has `—` hidden from screen readers plus visually hidden text "Sin dato".
6. **ISBN cell does not wrap** (`white-space: nowrap`); on narrow screens the table scrolls inside its card. Found in the browser: it broke at the hyphens.
7. **Row order.** Rows are sorted by title (`localeCompare('es')`), as Categories and Clients sort by name.
8. **When field errors show.** `touched && dirty`, as in the other screens.

## Verification

Builds (run in this session):

* Frontend `ng build` (production, AOT) → success, no warnings. `book-component` lazy chunk 18.6 kB.
* Backend: no file changed since `category-crud`, where `./mvnw clean compile` and `./mvnw test` passed; not re-run.

Frontend in a browser, read only (5 books, 6 categories, one of them inactive):

* `/` redirects to `/books`, title "Libros · Biblioteca"; `Libros` is first in the sidebar and active.
* Table: title, author, ISBN, category name, "No disponible" chip (all 5 books are reserved), pencil and trash.
* Filter: "Todas las categorías" + the 6 categories by name, "Divulgación Científica (inactiva)".
* Search: "ORBITA" → "Órbita Cero" (case and accents); "marta" → by author; "9780000000033" → "Órbita Cero" (ISBN without hyphens); "000002-2" → by ISBN with hyphens; "zzz" → "Ningún libro coincide con los filtros.".
* Filter + search: category 4 → 2 books, "Mostrando 1–2 de 2 libros"; + "sombra" → 1; + "orbita" → no match. Back to all → "1–5 de 5".
* Edit dialog ("Órbita Cero"): 520 px, title "Editar libro" + hint, focus on "Título", fields prefilled, category "Ciencia Ficción" selected, options = the 5 active categories (no inactive one), "Disponible" unchecked, button "Guardar cambios", row highlighted. Clearing the title shows "El título es obligatorio" and disables the button. "Cerrar" and Escape close it; focus returns to the pencil and the highlight goes away.
* Create dialog: "Nuevo libro", empty, category on the placeholder "Selecciona una categoría", only active categories, "Disponible" checked, "Guardar" disabled. "Cancelar" returns focus to "Nuevo libro".
* Clients after the frame change: "Editar cliente" with the hint, labelled by its title, focus on "Nombre", 440 px; "Cerrar" returns focus to the pencil.
* 400 px: no page overflow; the table scrolls in its card; the dialog's ISBN/Categoría grid drops to one column.
* Console: no new errors.

Writes, with the user's approval, on temporary books (ISBN `999-QA-TEMP-1` and `999-QA-TEMP-2`), all deleted; afterwards `GET /v1/books` returned exactly the 5 original books, unchanged:

* HTTP: `POST` with `idBook: 1` and ISBN `"  999-QA-TEMP-1 "` → `201` + `Location: …/v1/books/6`, ISBN stored trimmed, book 1 unchanged. Blank title/author, 18-char ISBN, null `available`/`idCategory` → `400` with the five `book.*` messages. `idCategory: 999999` → `404` "No existe la categoría con id: 999999" (POST and PUT). Same ISBN in lowercase with spaces → `409` "Ya existe un libro con el ISBN: …". `PUT` keeping its own ISBN with `available: false` → `200`. `PUT` with another book's ISBN → `409`. `PUT /999999` → `404` "ID NOT FOUND: 999999". `DELETE` → `204`; again → `404`.
* Screen, create: an existing ISBN → the dialog stays open with the `409` message and the typed data; with ISBN `999-QA-TEMP-1` → "Libro creado.", row with "Ciencia Ficción" and "Disponible", summary "1–7 de 7", focus back on "Nuevo libro".
* Screen, edit: unchecking "Disponible" → "Libro actualizado.", chip "No disponible", focus back on the pencil. A book created by HTTP in the inactive "Divulgación Científica" opens with "Divulgación Científica (inactiva)" selected (the only inactive option); renaming it → `200` and `GET` still shows `idCategory: 6`.
* `/categories` after that: "Ciencia Ficción" 4, "Divulgación Científica" 1, matching the books on screen.
* Screen, delete: the trash highlights the row and opens the `alertdialog` «¿Eliminar «Libro QA Temporal»?» with focus on "Cancelar"; Enter on "Cancelar" deletes nothing and returns focus to the trash; "Eliminar" → "Libro eliminado.", row gone, focus on the search field.
* Console: only the expected `409` responses.

Not exercised in this session:

* **Delete of a book that is in a reservation (`409 book.delete.hasReservations`).** Testing it means sending `DELETE` to a real book; the session's safety check blocked it. Covered by code review of `BookServiceImpl.delete` (checks `reservationDetailRepo.existsByBookIdBook` before deleting).
* Category `404` and `400` from the screen: valid input never produces them; covered by HTTP and by the dialog's error handling code.
* Two pages and 20 rows per page (needs 11+ books).
* "No hay categorías activas", loading, empty and load-error states.
* AXE: no automated scan (axe-core is not installed). Labels (the category select is labelled "Categoría *"), focus order and dialog semantics were checked by hand.
