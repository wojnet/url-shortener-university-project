package com.wojciechg.urlshortener;

import java.net.URI;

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
    private final ShortenedUrlRepository urls;

    public Application(JdbcTemplate jdbcTemplate, ShortenedUrlRepository urls) {
        this.jdbcTemplate = jdbcTemplate;
        this.urls = urls;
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
        ShortenedUrl saved = urls.findFirstByUrlOrderByIdAsc(originalUrl)
                .orElseGet(() -> urls.save(new ShortenedUrl(originalUrl)));
        String code = Long.toString(saved.getId(), 36);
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
        return urls.findById(id)
                .map(saved -> ResponseEntity.status(HttpStatus.FOUND)
                        .location(URI.create(saved.getUrl())).<Void>build())
                .orElseGet(() -> ResponseEntity.notFound().build());
    }
}
