package com.scraper.aiwebscraper.dto;

/** Response returned after a webpage has been scraped and summarized. */
public record ScrapeResponse(String title, String extractedText, String summary) {
}
