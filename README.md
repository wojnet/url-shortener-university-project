# Simple Next.js, Java and PostgreSQL app

Requirements: Docker with Compose.

```sh
docker compose up --build
```

Open http://localhost:3000. Edit files in `frontend` to see changes automatically. Tailwind CSS utilities are available in the frontend.

Shortened URLs are stored in PostgreSQL and survive restarts. Submitting the same URL again returns its existing short link.

```sh
docker compose down         # stop the app
docker compose down -v      # stop and delete the database and frontend volumes
```

The database credentials in Compose are for local development only.
