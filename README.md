# Simple Next.js, Java and PostgreSQL app

Requirements: Docker with Compose. No local Java, Maven or PostgreSQL installation is needed.

Start the app and automatically create the database and tables:

```sh
docker compose up --build
```

Open http://localhost:3000 once the services have started.

Compose starts PostgreSQL and creates the database automatically. Spring Data JPA creates the URL table on backend startup. Links persist across restarts; duplicate URLs reuse existing links.

Frontend edits reload automatically. Tailwind CSS is available.

```sh
docker compose down         # stop the app
docker compose down -v      # stop and delete the database and frontend volumes
```

Run backend tests: `docker compose run --rm backend-test`.

The database credentials in Compose are for local development only.
