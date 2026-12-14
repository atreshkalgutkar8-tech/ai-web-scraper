package com.scraper.aiwebscraper.dto;

import jakarta.validation.constraints.NotBlank;

/** Request body for starting a webpage scrape. */
public record ScrapeRequest(
        @NotBlank(message = "The webpage URL must not be empty")
        String url) {
}
