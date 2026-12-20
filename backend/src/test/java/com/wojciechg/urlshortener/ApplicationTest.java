package com.wojciechg.urlshortener;

import java.net.URI;
import java.util.Optional;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class ApplicationTest {
    private final JdbcTemplate database = mock(JdbcTemplate.class);
    private final ShortenedUrlRepository urls = mock(ShortenedUrlRepository.class);
    private final Application application = new Application(database, urls);

    @BeforeEach
    void setUpRequest() {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setScheme("http");
        request.setServerName("localhost");
        request.setServerPort(3000);
        RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(request));
    }

    @AfterEach
    void clearRequest() {
        RequestContextHolder.resetRequestAttributes();
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {" ", "\t\n"})
    void rejectsMissingOrBlankUrl(String url) {
        var response = application.shortenUrl(new Application.ShortenRequest(url));

        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
        assertEquals("A URL is required", response.getBody());
        verifyNoInteractions(database, urls);
    }

    @ParameterizedTest
    @ValueSource(strings = {"http://bad host", "https://"})
    void rejectsMalformedUrl(String url) {
        var response = application.shortenUrl(new Application.ShortenRequest(url));

        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
        assertEquals("A valid URL is required", response.getBody());
        verifyNoInteractions(database, urls);
    }

    @ParameterizedTest
    @ValueSource(strings = {"ftp://example.com", "mailto:test@example.com", "example.com", "https:///path"})
    void rejectsUnsupportedOrHostlessUrl(String url) {
        var response = application.shortenUrl(new Application.ShortenRequest(url));

        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
        assertEquals("An HTTP or HTTPS URL is required", response.getBody());
        verifyNoInteractions(database, urls);
    }

    @ParameterizedTest
    @ValueSource(strings = {"http://example.com/path", "https://example.com/path", "HTTPS://example.com/path"})
    void createsShortUrlForValidAddress(String url) {
        ShortenedUrl saved = mock(ShortenedUrl.class);
        when(saved.getId()).thenReturn(36L);
        when(urls.findFirstByUrlOrderByIdAsc(url)).thenReturn(Optional.empty());
        when(urls.save(any(ShortenedUrl.class))).thenReturn(saved);

        var response = application.shortenUrl(new Application.ShortenRequest(url));

        assertEquals(HttpStatus.CREATED, response.getStatusCode());
        assertEquals("http://localhost:3000/r/10", response.getBody());
        ArgumentCaptor<ShortenedUrl> captured = ArgumentCaptor.forClass(ShortenedUrl.class);
        verify(urls).save(captured.capture());
        assertEquals(url, captured.getValue().getUrl());
    }

    @Test
    void reusesExistingShortUrl() {
        String url = "https://example.com";
        ShortenedUrl existing = mock(ShortenedUrl.class);
        when(existing.getId()).thenReturn(35L);
        when(urls.findFirstByUrlOrderByIdAsc(url)).thenReturn(Optional.of(existing));

        var response = application.shortenUrl(new Application.ShortenRequest(url));

        assertEquals(HttpStatus.CREATED, response.getStatusCode());
        assertEquals("http://localhost:3000/r/z", response.getBody());
        verify(urls, never()).save(any(ShortenedUrl.class));
    }

    @Test
    void redirectsKnownCodeToOriginalUrl() {
        ShortenedUrl saved = mock(ShortenedUrl.class);
        when(saved.getUrl()).thenReturn("https://example.com/path?value=1");
        when(urls.findById(36L)).thenReturn(Optional.of(saved));

        var response = application.redirect("10");

        assertEquals(HttpStatus.FOUND, response.getStatusCode());
        assertEquals(URI.create("https://example.com/path?value=1"), response.getHeaders().getLocation());
    }

    @ParameterizedTest
    @ValueSource(strings = {"!", "0", "-1", "01", "A", "zzzzzzzzzzzzzzzzzzzz"})
    void returnsNotFoundForInvalidCode(String code) {
        var response = application.redirect(code);

        assertEquals(HttpStatus.NOT_FOUND, response.getStatusCode());
        assertNull(response.getHeaders().getLocation());
        verifyNoInteractions(urls);
    }

    @Test
    void returnsNotFoundForUnknownCode() {
        when(urls.findById(35L)).thenReturn(Optional.empty());

        var response = application.redirect("z");

        assertEquals(HttpStatus.NOT_FOUND, response.getStatusCode());
        assertNull(response.getHeaders().getLocation());
        verify(urls).findById(35L);
    }
}
