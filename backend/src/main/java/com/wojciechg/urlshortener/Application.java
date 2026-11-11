package com.wojciechg.urlshortener;

import java.net.URI;
import java.util.Objects;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

@SpringBootApplication
@RestController
public class Application {
    private final JdbcTemplate jdbcTemplate;

    public Application(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
        jdbcTemplate.execute("""
                CREATE TABLE IF NOT EXISTS shortened_urls (
                    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
                    url TEXT NOT NULL
                )
                """);
    }

    public static void main(String[] args) {
        SpringApplication.run(Application.class, args);
    }

    @GetMapping("/api/hello")
    public String hello() {
        return jdbcTemplate.queryForObject("SELECT 'Hello from Java!'", String.class);
    }

    record ShortenRequest(String url) {}

    @PostMapping("/api/shortenUrl")
    @Transactional
    public ResponseEntity<String> shortenUrl(@RequestBody ShortenRequest request) {
        if (request.url() == null || request.url().isBlank()) {
            return ResponseEntity.badRequest().body("A URL is required");
        }
        URI url;
        try {
            url = URI.create(request.url());
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body("A valid URL is required");
        }
        String scheme = url.getScheme();
        if (url.getHost() == null
                || !("http".equalsIgnoreCase(scheme) || "https".equalsIgnoreCase(scheme))) {
            return ResponseEntity.badRequest().body("An HTTP or HTTPS URL is required");
        }

        String originalUrl = url.toString();

        jdbcTemplate.query(
                "SELECT pg_advisory_xact_lock(hashtextextended(?, 0))",
                result -> null, originalUrl);
        Long id = jdbcTemplate.query(
                "SELECT id FROM shortened_urls WHERE url = ? ORDER BY id LIMIT 1",
                result -> result.next() ? result.getLong("id") : null, originalUrl);
        if (id == null) {
            id = jdbcTemplate.queryForObject(
                    "INSERT INTO shortened_urls (url) VALUES (?) RETURNING id",
                    Long.class, originalUrl);
        }
        String code = Long.toString(Objects.requireNonNull(id, "Database did not return an ID"), 36);
        String shortUrl = ServletUriComponentsBuilder.fromCurrentContextPath()
                .path("/r/{code}")
                .buildAndExpand(code)
                .toUriString();
        return ResponseEntity.status(HttpStatus.CREATED).body(shortUrl);
    }

    @GetMapping("/r/{code}")
    public ResponseEntity<Void> redirect(@PathVariable("code") String code) {
        long id;
        try {
            id = Long.parseLong(code, 36);
        } catch (NumberFormatException e) {
            return ResponseEntity.notFound().build();
        }
        if (id <= 0 || !Long.toString(id, 36).equals(code)) {
            return ResponseEntity.notFound().build();
        }
        String url = jdbcTemplate.query(
                "SELECT url FROM shortened_urls WHERE id = ?",
                result -> result.next() ? result.getString("url") : null, id);
        if (url == null) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.status(HttpStatus.FOUND).location(URI.create(url)).build();
    }
}
