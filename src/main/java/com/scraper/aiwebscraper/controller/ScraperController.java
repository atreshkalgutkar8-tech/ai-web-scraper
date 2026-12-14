package com.scraper.aiwebscraper.controller;

import java.io.IOException;
import java.net.SocketTimeoutException;

import com.scraper.aiwebscraper.dto.ScrapeRequest;
import com.scraper.aiwebscraper.dto.ScrapeResponse;
import com.scraper.aiwebscraper.service.GeminiService;
import com.scraper.aiwebscraper.service.GeminiService.GeminiServiceException;
import com.scraper.aiwebscraper.service.WebScraperService;
import com.scraper.aiwebscraper.service.WebScraperService.ScrapedPage;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** HTTP API for scraping public webpages. */
@RestController
@RequestMapping("/api")
public class ScraperController {

    private final WebScraperService webScraperService;
    private final GeminiService geminiService;

    public ScraperController(WebScraperService webScraperService, GeminiService geminiService) {
        this.webScraperService = webScraperService;
        this.geminiService = geminiService;
    }

    @PostMapping("/scrape")
    public ResponseEntity<?> scrape(@Valid @RequestBody ScrapeRequest request)
            throws IOException {
        ScrapedPage page = webScraperService.scrape(request.url());
        if (page.text().isBlank()) {
            return ResponseEntity.status(HttpStatus.UNPROCESSABLE_ENTITY)
                    .body(new ApiError("No readable text was found on the webpage"));
        }
        String summary = geminiService.summarize(page.text());

        ScrapeResponse response = new ScrapeResponse(page.title(), page.text(), summary);
        return ResponseEntity.ok(response);
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiError> handleValidationError(MethodArgumentNotValidException exception) {
        FieldError fieldError = exception.getBindingResult().getFieldError("url");
        String message = fieldError == null
                ? "The request is invalid"
                : fieldError.getDefaultMessage();
        return ResponseEntity.badRequest().body(new ApiError(message));
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ApiError> handleInvalidJson() {
        return ResponseEntity.badRequest().body(new ApiError("Request body must be valid JSON with a URL"));
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<ApiError> handleInvalidUrl() {
        return ResponseEntity.badRequest()
                .body(new ApiError("The URL is invalid or points to a restricted address"));
    }

    @ExceptionHandler(SocketTimeoutException.class)
    public ResponseEntity<ApiError> handleTimeout() {
        return ResponseEntity.status(HttpStatus.GATEWAY_TIMEOUT)
                .body(new ApiError("The webpage did not respond before the timeout"));
    }

    @ExceptionHandler(IOException.class)
    public ResponseEntity<ApiError> handleScrapingError() {
        return ResponseEntity.status(HttpStatus.BAD_GATEWAY)
                .body(new ApiError("The webpage could not be fetched or parsed"));
    }

    @ExceptionHandler(GeminiServiceException.class)
    public ResponseEntity<ApiError> handleGeminiError() {
        return ResponseEntity.status(HttpStatus.BAD_GATEWAY)
                .body(new ApiError("The AI summary could not be generated. Check Gemini configuration and try again."));
    }

    /** Consistent JSON shape for errors returned by this endpoint. */
    public record ApiError(String message) {
    }
}
