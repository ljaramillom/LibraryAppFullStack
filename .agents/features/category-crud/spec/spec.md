# Category CRUD

| | |
| --- | --- |
| **Status** | Implemented and verified — builds, backend tests, API writes on a temporary row and the full screen flow in a browser. Pending: loading/empty/error states, AXE, and the delete-with-books `409` |
| **Date** | 2026-12-04 |
| **Scope** | `libraryapp-backend` + `libraryapp-frontend` |
| **Reference** | Backend: existing `Category` vertical (`CategoryController`, `CategoryServiceImpl`, `categoryMapper`), and `GET /v1/books` (read only, for the book count). Design: **Propuesta A · Barra lateral**, board `A · Categorías` (`project/A-Categorias.dc.html` in the artifact "Biblioteca — Propuestas de diseño"). |

> Part 1 is the specification. Part 2 is written after the implementation and records what was implemented and verified.

---

# Part 1 — Specification

## Goal

A complete CRUD for `Category`: REST endpoints in the backend and a management screen in the frontend that follows the minimalist design of Proposal A (white sidebar, one table, an inline side form, no Angular Material).

## Starting Point

The backend vertical already exists and is the contract this screen consumes. This spec does **not** rewrite it; it only lists what must stay true and the gaps the screen needs.

The frontend has only the scaffolding: `model/category.ts`, `services/category.service.ts` (+ `GenericService`), `store/category.store.ts`, and a placeholder `pages/category/category.component.*` that renders "category.component works!" and is mounted directly in `app.html`. `app.routes.ts` is empty. There is no UI library: Proposal A is built with plain CSS.

## Scope

In scope:

* Backend: review the existing vertical against this spec; **no backend change** (no new endpoint, no new DTO field).
* `Libros` column: number of books per category, **computed in the frontend** from `GET /v1/books` (see "Book Count").
* Frontend read-only Book plumbing: `model/book.ts`, `services/book.service.ts`, `store/book.store.ts`. They are the base of the future Books CRUD.
* Frontend layout shell: the Proposal A sidebar with the brand and the `Categorías` entry, plus a `<router-outlet>`.
* Frontend screen `Categorías`: table, inline create/edit form, inline enable/disable switch, delete with confirmation, server error display.
* Route `/categories`, lazy loaded. Until `book-crud` is implemented, `''` redirects to `/categories`; the home of the app is `/books` (decided 2026-12-04, see `book-crud`).

Out of scope:

* The Books screen (list, create, edit, delete of books). It gets its own spec and reuses the Book model, service and store created here.
* A backend count of books per category (DTO field or grouped query). Not needed while the catalog is small; see "Book Count".
* Filter, pagination and sorting. Proposal A shows none and the table is small. Add them in a later spec if the list grows.
* The other sidebar entries (`Libros`, `Clientes`, `Nueva reserva`, `Reservas`). Each one is added by its own spec.
* i18n of the UI, authentication, bulk operations.

## Data Model

| Entity field | Type | Rules | DTO field |
| --- | --- | --- | --- |
| `idCategory` | `Integer` | identity, generated | `idCategory` |
| `name` | `String` | required, 3–50, **unique (case-insensitive)** | `nameCategory` |
| `description` | `String` | required, 15–150 | `descriptionCategory` |
| `enabled` | `Boolean` | required | `enabledCategory` |

The DTO names differ from the entity names. The explicit `categoryMapper` bean in `MapperConfig` maps them in both directions; do not replace it with the default mapper.

The frontend `Category` model mirrors the DTO. `idCategory` is absent on create.

## Contract

```
GET    /v1/categories        -> 200 OK + CategoryDTO[]
GET    /v1/categories/{id}   -> 200 OK + CategoryDTO
POST   /v1/categories        -> 201 Created + Location header, empty body
PUT    /v1/categories/{id}   -> 200 OK + CategoryDTO
DELETE /v1/categories/{id}   -> 204 No Content
```

Errors, all with body `CustomErrorTemplate { datetime, message, details }` (`details` = `uri=/v1/...`):

| Case | Status | `message` |
| --- | --- | --- |
| Bean validation fails | `400` | `field: message, ...` from `{name.size}` / `{description.size}` / `@NotNull` |
| Malformed JSON, non-numeric id | `400` | `error.malformedBody` / `error.typeMismatch` |
| Missing id (GET by id, PUT, DELETE) | `404` | `ID NOT FOUND: {id}` |
| Duplicate name on POST or PUT | `409` | `Ya existe una categoría con el nombre: {name}` |
| DELETE of a category with books | `409` | `category.delete.hasBooks` |

Consumed read only (owned by the future Books spec, not changed here):

```
GET    /v1/books             -> 200 OK + BookDTO[]   (each with idCategory)
```

Rules the backend already implements and must keep:

* A POST ignores any `idCategory` in the body (it never turns into an update).
* PUT checks the `404` before the `409`.
* PUT sends the **full** DTO; there is no PATCH. The table switch uses PUT too.

## Design — Proposal A

Source: board `A · Categorías`. Reproduce the layout and tokens; copy the inline SVG icons from the board.

**Layout**

* Page: white background, Inter (400/500/600/700), loaded from Google Fonts in `index.html`.
* Sidebar (`aside`, ~220 px, right border `#E5EAF2`): brand mark (32 px blue square with book icon) + "Biblioteca"; section label "CATÁLOGO" (11 px, uppercase, `#5B6474`); nav link `Categorías` with tag icon. The active link uses `routerLinkActive`: background `#EEF3FF`, text `#1D4ED8`, weight 600.
* Main (`padding: 36px 40px`, gap 24 px):
  * `h1` "Categorías" (28 px, 700) and the subtitle "Agrupan los libros del catálogo. Una categoría inactiva no aparece al registrar libros." (14 px, `#5B6474`).
  * Two columns that wrap on narrow screens (flex-wrap, `2 1 480px` / `1 1 300px`): the table card on the left, the form card on the right.

**Table card** (border `#E5EAF2`, radius 14 px, horizontal scroll on overflow)

* Columns: `Nombre` (600), `Descripción` (`#3B4658`), `Libros`, `Estado`, `Acciones` (right-aligned).
* `Libros`: a pill (`.count`: 24 px high, radius 999 px, background `#F1F3F6`, `#3B4658`, 12 px, 600) with the number of books. While the books are loading or if they failed, show `—` with `aria-label="Sin dato"`.
* Header cells: 12 px, uppercase, letter-spacing .04em, `#5B6474`, background `#F8FAFD`.
* `Estado`: a checkbox with `role="switch"`, accent `#1D4ED8`, label "Activa" / "Inactiva". Rows of inactive categories render in `#5B6474`.
* `Acciones`: two 36 px icon buttons (pencil, trash) with `aria-label="Editar {name}"` / `"Eliminar {name}"`; hover background `#EEF3FF`, colour `#1D4ED8`.
* States: while loading, one row "Cargando categorías…"; empty list, one row "Todavía no hay categorías."; load error, one row with the message and a "Reintentar" button that calls `CategoryStore.reload()`.

**Form card** (border `#E5EAF2`, radius 14 px, padding 24 px, background `#FBFCFE`)

* Title "Nueva categoría" and hint "Pulsa el lápiz de una fila para editarla aquí." In edit mode the title is "Editar categoría" and the hint names the category being edited.
* Fields: `Nombre *` (text, placeholder "Ej. Filosofía"), `Descripción *` (textarea, 96 px, placeholder "Breve descripción de la categoría"), switch "Categoría activa" (checked by default).
* Inputs: 44 px, border `#D5DEEC`, radius 10 px, focus outline 2 px `#1D4ED8`.
* Buttons: "Limpiar" (secondary: white, blue text, border `#D5DEEC`) and "Guardar" (primary: `#1D4ED8`, white). Both 44 px, side by side.
* Field errors appear under each field, linked with `aria-describedby`. The server error (400/409) appears above the buttons in a `role="alert"` block.

**Delete confirmation**

The board does not draw it. Use a native `<dialog>` (opened with `showModal()`) styled with the same tokens: title "Eliminar categoría", text "¿Eliminar «{name}»? Esta acción no se puede deshacer.", buttons "Cancelar" (secondary) and "Eliminar" (primary). Focus starts on "Cancelar"; Escape cancels.

**Tokens** (define once as CSS custom properties in `styles.css`)

| Token | Value |
| --- | --- |
| `--primary` | `#1D4ED8` (hover `#1E40AF`) |
| `--primary-soft` | `#EEF3FF` |
| `--text` | `#0F172A` |
| `--text-2` | `#3B4658` |
| `--muted` | `#5B6474` |
| `--border` | `#E5EAF2` |
| `--input-border` | `#D5DEEC` |
| `--surface-alt` | `#F8FAFD` / `#FBFCFE` |
| `--radius` | 10 px (controls), 14 px (cards) |

## Book Count

The count comes from the books list, not from the backend:

* `BookStore` (`httpResource`, same shape as `CategoryStore`) loads `GET /v1/books` with `defaultValue: []`.
* The category screen derives a `computed()` map `idCategory → number of books` from `$books()`. A category with no books gets `0`.
* The books are loaded independently of the categories: a books error does not block the table; it only shows `—` in `Libros` and keeps delete enabled (the backend `409` still protects it).
* The count is current when the screen loads. This screen does not change books, but `book-crud` does: provide `BookStore` at the route or component level (`autoProvided: false`) so each visit to `/categories` gets a fresh load, or call `reload()` on entry if it is provided at root.

Trade-off accepted: the screen downloads every book to count them. That is fine for a library of this size. If the catalog grows to thousands of books, replace it with a backend count (a read-only DTO field filled by a grouped query) in its own spec.

## Behaviour

* **List.** `CategoryStore` (`httpResource`) loads `GET /v1/categories`. The table renders `$categories()`, with the `Libros` value from the book count.
* **Create.** Form empty → "Guardar" sends `POST`. On `201`: reset the form, `reload()` the store, show a polite status message "Categoría creada." (`aria-live="polite"`).
* **Edit.** The pencil loads the row into the form (from the row data; no extra GET) and switches to edit mode. "Guardar" sends `PUT /{id}`. On `200`: reset to create mode, `reload()`, "Categoría actualizada.". "Limpiar" in edit mode cancels the edit.
* **Toggle.** The table switch sends `PUT /{id}` with the full DTO and `enabledCategory` flipped. The switch is disabled while the request runs. On error the row reverts (via `reload()`) and the message shows in the status area.
* **Delete guard.** When the count is greater than `0`, the trash button is disabled (`disabled`, not just styled) and has a `title` and visually hidden text "Tiene {n} libros; no se puede eliminar". When the count is unknown (`—`), it stays enabled.
* **Delete.** The trash opens the confirmation dialog. Only "Eliminar" sends `DELETE /{id}`. On `204`: `reload()`, "Categoría eliminada."; if the deleted row was in the form, reset it. On `409` (has books) show the server message.
* **Validation.** The form mirrors the backend: `nameCategory` required, 3–50; `descriptionCategory` required, 15–150; `enabledCategory` boolean. Trim before validating. "Guardar" is disabled while the form is invalid or a request is pending. The backend stays the authority (`400`/`409` messages are shown as they come).

## Expected Files

Backend (existing; change only if the review finds a defect):

* `model/Category.java`, `dto/CategoryDTO.java`, `repo/ICategoryRepo.java`
* `service/ICategoryService.java`, `service/impl/CategoryServiceImpl.java`
* `controller/CategoryController.java`, `config/MapperConfig.java` (`categoryMapper`)
* `repo/CategoryRepoImpl.java` is an empty leftover of the stub. Delete it if nothing references it.

Frontend (relative to `src/app/`):

* `model/category.ts` — make `idCategory` optional (`idCategory?: number`); use an `interface` or keep the class, but it must compile under `strict`.
* `services/category.service.ts` — existing, unchanged.
* `store/category.store.ts` — existing; provide it at the route or component level (`autoProvided: false`).
* `model/book.ts` — new; mirrors `BookDTO`: `idBook?`, `title`, `author`, `isbn`, `available`, `idCategory`.
* `services/book.service.ts` — new; `extends GenericService<Book>`, URL `${environment.HOST}/v1/books`.
* `store/book.store.ts` — new; list `httpResource` with `$books`, `$loading`, `$error` and `reload()`, like `CategoryStore`. Only the list is used here.
* `pages/forms/category.form.ts` — Signal Form (`@angular/forms/signals`) with the rules above.
* `pages/category/category.component.{ts,html,css}` — table + form + dialog wiring. Remove the `ngOnInit` with `console.log`.
* `shared/components/confirm-dialog/confirm-dialog.component.ts` — native `<dialog>`, inputs `title`, `message`, `confirmLabel`; output `closed(boolean)`. Reusable by the next screens.
* `layout/layout.component.{ts,html,css}` — Proposal A sidebar + `<router-outlet>`.
* `app.routes.ts` — `''` → `LayoutComponent` with children `categories` (lazy `loadComponent`) and `''` redirect to `categories` (temporary: `book-crud` changes it to `books`).
* `app.html` — `<router-outlet />` instead of `<app-category>`; `app.ts` drops the `CategoryComponent` import.
* `styles.css` — tokens and base styles (`.btn`, `.ib`, `.inp`, `.field`, `.sw`, table).
* `index.html` — `lang="es"`, title "Biblioteca", Inter font link.
* `app.config.ts` — keep `provideHttpClient()`; add `withComponentInputBinding()` only if it is used.

Reuse `ICRUD`, `CRUDImpl`, `IGenericRepo` in the backend and `GenericService` in the frontend. Do not modify shared abstractions. Do not add Angular Material or any other UI library: Proposal A is plain CSS.

## Accessibility

* Pass AXE and WCAG AA (project rule). The design's colours already meet AA on white (`#5B6474` ≈ 6.0:1, `#1D4ED8` = 6.7:1).
* Every icon button has an `aria-label` with the category name; the SVGs are `aria-hidden`.
* Switches are `<input type="checkbox" role="switch">` inside a `<label>`.
* Touch targets: at least 36 px for icon buttons, 44 px for inputs and buttons.
* After saving or cancelling an edit, focus returns to the "Nombre" field; after closing the dialog, to the trash button that opened it (or to the table if the row is gone).

## Acceptance Criteria

Legend: `[x]` = verified; `[ ]` = pending. Part 2 marks each one with how it was verified.

Backend:

* [x] The five endpoints respond as described in the contract.
* [x] An empty, too short or too long name or description is rejected with `400`.
* [x] A duplicate name (any case) is rejected with `409` on POST and on PUT; PUT keeping its own name is accepted.
* [ ] Deleting a category with books returns `409` with the `category.delete.hasBooks` message. — code review only (see Part 2).
* [x] A missing id returns `404` + `CustomErrorTemplate`.
* [x] `GET` returns `nameCategory`, `descriptionCategory` and `enabledCategory` populated.

Frontend:

* [x] `/categories` renders inside the Proposal A layout with `Categorías` active in the sidebar.
* [ ] The table lists the categories with name, description, book count, state switch and actions; loading, empty and error states render. — table verified; the three states **not exercised**.
* [ ] `Libros` matches the number of books with that `idCategory` in `GET /v1/books`; it is `0` for a category without books and `—` if the books request fails. — counts and `0` verified; `—` on failure **not exercised**.
* [x] The trash is disabled for a category with books and enabled for one with `0`.
* [x] No backend file was changed for this feature. — except deleting the unused `CategoryRepoImpl`, as Part 1 asked.
* [x] Creating from the side form adds the row; the form resets.
* [x] The pencil loads the row into the form; saving updates the row; "Limpiar" cancels the edit.
* [x] The table switch enables/disables a category and the row style changes.
* [x] Delete asks for confirmation; "Cancelar" does nothing, "Eliminar" removes the row.
* [x] `400` and `409` messages from the server are shown in the form or status area.
* [x] Client validation blocks invalid input with messages that match the backend limits.
* [x] The screen matches the board `A · Categorías` (layout, tokens, icons, copy).
* [ ] AXE reports no violations on `/categories`. — no scan run.

Build:

* [x] Backend compiles (`./mvnw clean compile`) and the context-load test passes (`./mvnw test`).
* [x] Frontend builds (`npm run build`, AOT).

## Verification Plan

1. Backend: `./mvnw clean compile`, `./mvnw test`.
2. Start the backend and call each endpoint (curl or HTTP client) with `testdata/category.json`, including the `400`, `404` and `409` cases. Compare the `Libros` values on screen with `GET /v1/books`. Do not leave test rows in the shared database: delete what you create.
3. Frontend: `npm run build`; then `npm start` and exercise every criterion in a browser against the running backend, at desktop width and at ~400 px (the columns must wrap).
4. Record in Part 2 what was run, the result, and anything not exercised.

## Open Questions

1. ~~**Inactive categories in the book form.**~~ Resolved in `book-crud`: the book form offers only active categories (frontend filter on `enabledCategory`), plus the book's current category when editing.

---

# Part 2 — Implementation

## Files

Frontend (relative to `libraryapp-frontend/src/`):

* `index.html` (modified): `lang="es"`, title "Biblioteca", Inter from Google Fonts.
* `styles.css` (rewritten): Proposal A tokens as CSS custom properties, plus `.btn`, `.ib`, `.field`, `.inp`, `.sw`, table, `.count`, `.alert`, `.status`, `dialog.dlg`, `.visually-hidden`.
* `app/app.ts` (modified): inline `<router-outlet />`; `app.html` and `app.css` deleted.
* `app/app.routes.ts` (modified): `LayoutComponent` with lazy child `categories` (title "Categorías · Biblioteca"), `''` → `categories`, `**` → `''`.
* `app/layout/layout.component.{ts,html,css}` (new): sidebar with brand, "CATÁLOGO" and the `Categorías` link (`routerLinkActive="on"`, `aria-current="page"`).
* `app/model/category.ts` (modified): `interface`, `idCategory?`.
* `app/model/book.ts`, `app/services/book.service.ts`, `app/store/book.store.ts` (new): read-only Book plumbing, `BookStore` with `autoProvided: false`.
* `app/shared/http-error.ts` (new): `errorMessage(err)` reads `message` from `CustomErrorTemplate`; status `0` → "No se pudo conectar con el servidor."
* `app/shared/components/confirm-dialog/confirm-dialog.component.ts` (new): native `<dialog>`, inputs `title`, `message`, `confirmLabel`, `cancelLabel`; `open()`; output `closed(boolean)`. Focus starts on "Cancelar"; Escape counts as cancel.
* `app/pages/forms/category.form.ts` (new): Signal Form with `validate()` rules on the trimmed text (3–50, 15–150) and the backend copy.
* `app/pages/category/category.component.{ts,html,css}` (rewritten): table, book count, delete guard, inline switch, side form, confirm dialog, polite status area. Provides `CategoryStore` and `BookStore` per screen.
* `services/category.service.ts`, `services/generic.service.ts`, `store/category.store.ts`: unchanged.

Backend:

* `repo/CategoryRepoImpl.java` (deleted): empty `@Repository` left from the stub, referenced nowhere (as Part 1 allows). No other backend file changed.

Root:

* `.claude/launch.json` (new): `backend` (`./mvnw spring-boot:run`, port 8080) and `frontend` (`ng serve`, port 4200) for local previews.

## Deviations from Part 1

1. **Error body.** Part 1 said `CustomErrorTemplate { …, path }`; the record has `details`. Part 1 corrected above.
2. **`app.html` / `app.css`.** Deleted instead of edited: the root component only hosts `<router-outlet />`, so the template is inline.
3. **When field errors show.** Only after the user has typed in the field and left it (`touched && dirty`). With `touched` alone, "Limpiar" (which moves focus back to "Nombre") showed "El nombre es obligatorio" on an empty form as soon as focus left it. Found in the browser and fixed.
4. **Row order.** Rows are sorted by name (`localeCompare('es')`); the backend returns them in no fixed order and an edited row would otherwise jump.
5. **Switch label.** The table switch has `aria-label="Categoría {name} activa"`; the visible "Activa"/"Inactiva" text is `aria-hidden` so screen readers do not hear the state twice.
6. **Toggle feedback.** A successful toggle also writes "{name}: activada/desactivada." in the status area.
7. **Delete guard label.** For a category with books the disabled trash carries the reason in its `aria-label` ("Eliminar {name} (tiene n libros; no se puede eliminar)") and a `title`, instead of a separate hidden span (an `aria-label` would override it).
8. **Backend criterion.** "No backend file was changed" holds except for deleting the unused `CategoryRepoImpl`, which Part 1 itself requested.

## Verification

Builds and tests (run in this session):

* Backend `./mvnw clean compile` → success. `./mvnw test` → `Tests run: 33, Failures: 0, Errors: 0`, BUILD SUCCESS.
* Frontend `ng build` (production, AOT) → success, no warnings. Initial 282 kB; `category-component` lazy chunk 69 kB.

Backend at runtime (read only, against the configured database):

* `GET /v1/categories` → `200`, all three DTO fields populated (6 categories).
* `GET /v1/categories/1` → `200`. `GET /v1/categories/999999` → `404` `ID NOT FOUND: 999999`. `GET /v1/categories/abc` → `400` "El parámetro id tiene un valor no válido".
* `GET /v1/books` → 5 books: 3 in category 5, 2 in category 4.

Frontend in a browser (`ng serve` against the running backend), no data written:

* `/` redirects to `/categories`; the layout matches the board with `Categorías` active.
* Table: 6 rows; `Libros` shows 3 and 2 for categories 5 and 4 and 0 for the rest, matching `GET /v1/books`; their trash buttons are disabled, the others enabled; the inactive category renders in the muted colour.
* Pencil on "Ensayo" fills the form, title "Editar categoría", the row is highlighted. Typing "En" shows "El nombre debe tener entre 3 y 50 caracteres." and disables "Guardar". "Limpiar" returns to "Nueva categoría" with no error showing.
* Trash on "Poesía" opens the dialog «¿Eliminar «Poesía»? …»; Escape closes it, nothing is deleted (still 6 rows) and focus returns to "Eliminar Poesía".
* 1280 px: two columns as on the board. 400 px: the form drops below the table, the page has no horizontal overflow and the table scrolls inside its card.
* No console errors.

Writes, with the user's approval, on temporary rows in the shared database (both deleted; afterwards the 6 existing categories had the same ids, names, state and descriptions as before):

* HTTP, temporary category "Prueba QA Temporal" (id 7): `POST` with `idCategory: 1` in the body → `201` + `Location: …/v1/categories/7` (id 1 unchanged, so the POST did not become an update). Name "ab" / description "corta" → `400` with both size messages. `POST` "prueba qa temporal" → `409` "Ya existe una categoría con el nombre: prueba qa temporal". `PUT /7` keeping its own name → `200` + DTO. `PUT /7` with "ensayo" → `409`. `DELETE /7` → `204`; again → `404` `ID NOT FOUND: 7`.
* Screen, temporary category "Prueba QA Pantalla" (id 8): create from the side form → row added, form reset, focus on "Nombre", status "Categoría creada.". Pencil + new name + "Guardar" → row renamed, form back to create mode, "Categoría actualizada.". Edit with name "Ensayo" → the form stays in edit mode with the `role="alert"` "Ya existe una categoría con el nombre: Ensayo" and keeps the typed data. Table switch → `PUT`, row turns muted, label "Inactiva", status "…: desactivada.". Trash → dialog «¿Eliminar «…»?», focus on "Cancelar"; "Eliminar" → `204`, row gone, "Categoría eliminada.", focus on the table card. Enter in an empty, invalid form does not send anything.

Finding (not fixed, outside this spec): a request whose `Content-Type` the backend cannot read answers `500` (the generic `Exception` handler) instead of `415`. The screen always sends JSON, so it is not affected; a test client with a malformed header sees `500`.

Not exercised in this session:

* **Delete of a category with books (`409 category.delete.hasBooks`).** The screen never sends it (the trash is disabled for those rows), and testing it by HTTP means sending `DELETE` to a real category, which the session's permission policy blocked. Covered only by code review of `CategoryServiceImpl.delete`.
* "Cargando…", empty and load-error states (would need a slow, empty or stopped backend).
* AXE: no automated scan was run (axe-core is not installed in the project). Contrast, labels, focus order and dialog semantics were checked by hand only.

Acceptance criteria status: verified — the five endpoints; `400`; duplicate `409` on POST and PUT and PUT keeping its own name; `404`; populated DTO; `/categories` in the layout; `Libros` count; trash guard; create; edit and "Limpiar"; the switch; delete with confirmation; server `409` shown in the form; client validation; layout matches the board; both builds. Pending — delete-with-books `409` (code review only), the loading/empty/error states, and AXE.
