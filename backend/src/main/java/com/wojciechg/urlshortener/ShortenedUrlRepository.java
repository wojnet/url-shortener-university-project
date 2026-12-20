package com.wojciechg.urlshortener;

import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ShortenedUrlRepository extends JpaRepository<ShortenedUrl, Long> {
    Optional<ShortenedUrl> findFirstByUrlOrderByIdAsc(String url);
}
