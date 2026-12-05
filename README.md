# LibraryApp

Sistema de reservas de libros de una biblioteca. Permite gestionar categorías, libros y clientes, y registrar reservas de uno o más libros.

| Carpeta | Contenido |
| --- | --- |
| [`libraryapp-backend`](libraryapp-backend) | API REST con Spring Boot 4.2 (Java 25, Maven, Spring Data JPA, PostgreSQL) |
| [`libraryapp-frontend`](libraryapp-frontend) | Aplicación web con Angular 22 |

## Requisitos

* **JDK 25**. No hace falta instalar Maven: el proyecto incluye el wrapper `mvnw`.
* **Node.js 24 LTS** con npm. Está probado con la 24.16.
* **PostgreSQL** local o un proyecto de **Supabase**.

## 1. Base de datos

El backend crea las tablas al arrancar (`spring.jpa.hibernate.ddl-auto: update`), así que solo necesitas una base de datos vacía y sus credenciales.

### Opción A: PostgreSQL local

```bash
createdb -U postgres libraryapp
```

También puedes crearla desde `psql` o pgAdmin con `CREATE DATABASE libraryapp;`.

### Opción B: Supabase

1. Crea un proyecto en Supabase.
2. Copia los datos de conexión desde **Connect**: host, puerto, base de datos, usuario y contraseña.
3. Escribe la URL en formato JDBC, por ejemplo `jdbc:postgresql://<host>:5432/postgres?sslmode=require`.

### Credenciales: archivo `.env`

El backend lee la conexión de tres variables: `DB_URL`, `DB_USERNAME` y `DB_PASSWORD`. Las toma del archivo `libraryapp-backend/.env` o, si existen, de variables de entorno.

```bash
cd libraryapp-backend
cp .env.example .env
```

Edita `.env` con tus valores:

```properties
DB_URL=jdbc:postgresql://localhost:5432/libraryapp
DB_USERNAME=postgres
DB_PASSWORD=tu_clave
```

`.env` está en `.gitignore`: **no lo subas nunca al repositorio**.

### Esquema (opcional)

Si prefieres crear las tablas a mano, ejecuta el script `libraryapp-backend/.agents/features/dbentity/resources/sql_output/schema-backup.sql` en la base. Contiene las 5 tablas: `category`, `book`, `client`, `reservation` y `reservation_detail`.

## 2. Backend

Ejecuta estos comandos desde la carpeta `libraryapp-backend`, porque el archivo `.env` se busca en la carpeta desde la que se arranca:

```bash
cd libraryapp-backend
./mvnw spring-boot:run
```

En Windows usa `mvnw.cmd spring-boot:run`.

La API queda en **http://localhost:8080**:

| Recurso | Endpoints |
| --- | --- |
| Categorías | `GET/POST /v1/categories`, `GET/PUT/DELETE /v1/categories/{id}` |
| Libros | `GET/POST /v1/books`, `GET/PUT/DELETE /v1/books/{id}` |
| Clientes | `GET/POST /v1/clients`, `GET/PUT/DELETE /v1/clients/{id}` |
| Reservas | `GET/POST /v1/reservations`, `GET/PUT/DELETE /v1/reservations/{id}` |
| Reservas de un cliente | `GET /v1/reservations/client/{idClient}` |

Otros comandos:

```bash
./mvnw test          # tests (no necesitan base de datos, salvo LibraryappBackendApplicationTests)
./mvnw clean package # genera target/libraryapp-backend-0.0.1-SNAPSHOT.jar
```

### Datos de prueba (opcional)

En `libraryapp-backend/testdata/` hay datos de ejemplo en JSON: 3 categorías, 5 libros, 3 clientes y 3 reservas. Se cargan con el backend en marcha, en este orden: `category.json`, `book.json`, `client.json` y `reservation.json`. Cada elemento se envía como `POST` a su endpoint, por ejemplo:

```bash
curl -i -X POST http://localhost:8080/v1/categories \
  -H "Content-Type: application/json" \
  -d '{"nameCategory":"Novela Histórica","descriptionCategory":"Novelas ambientadas en épocas y sucesos del pasado.","enabledCategory":true}'
```

Los marcadores del tipo `{{category[0].idCategory}}` se sustituyen por el id que devolvió el `POST` correspondiente, que es el final de la cabecera `Location`. En una base vacía los ids empiezan en 1, así que `category[0]` es el 1, `category[1]` el 2, y así sucesivamente.

## 3. Frontend

```bash
cd libraryapp-frontend
npm install
npm start
```

Abre **http://localhost:4200**.

* El frontend llama al backend en `http://localhost:8080`, valor definido en `src/environments/environment.development.ts`. Para la build de producción se usa `src/environments/environment.ts`.
* El backend solo acepta peticiones desde `http://localhost:4200` (CORS en `libraryapp-backend/src/main/java/com/mitocode/util/CORS.java`). Si cambias el puerto del frontend, cambia también ese valor.

Otros comandos:

```bash
npm run build   # build de producción en dist/libraryapp-frontend
```

## Orden de arranque

1. Base de datos accesible y `libraryapp-backend/.env` configurado.
2. Backend: `cd libraryapp-backend && ./mvnw spring-boot:run` (puerto 8080).
3. Frontend: `cd libraryapp-frontend && npm start` (puerto 4200).

## Agentes de IA

El proyecto incluye agentes para Claude Code en `.claude/agents/`. Son enlaces a sus definiciones, que están en `.agents/subagents/` y en `libraryapp-backend/.agents/subagents/`.

| Agente | Uso |
| --- | --- |
| `writer-full-stack-code` | Implementa una funcionalidad completa (backend y frontend) a partir de su spec en `.agents/features/` |
| `spring-vertical-builder` | Crea o amplía las capas de una entidad del backend |
| `writer-backend-code` | Escribe código del backend |
| `spring-api-reviewer` | Revisa cambios del backend (solo lectura) |
| `spring-test-data-generator` | Genera los JSON de `testdata/` |
