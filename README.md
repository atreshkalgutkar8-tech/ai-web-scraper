# AI Web Scraper

A full-stack web application that extracts readable text from a public webpage and asks Google Gemini to produce a concise summary.

## Project Overview

The application has two parts:

- A Spring Boot backend that accepts a webpage URL, downloads and extracts page content with Jsoup, then requests a summary from the Gemini API.
- A React frontend that lets a user submit a URL and view the page title, extracted text, and AI-generated summary.

The backend and frontend run as separate local development servers. When `VITE_API_BASE_URL` is unset, the frontend's Vite development server forwards `/api` requests to the backend on port `8080`. For production, set the frontend base URL to the deployed backend and configure the backend's allowed frontend origin.

## Features

- Accepts a webpage URL through a form or the REST API.
- Supports HTTP and HTTPS URLs and rejects local or private network addresses.
- Extracts the page title and readable text while removing scripts, styles, navigation, headers, and footers.
- Limits the webpage download to 2 MB and extracted text to 100,000 characters.
- Sends up to 30,000 characters of extracted text to Gemini for a concise summary.
- Displays the title, extracted text, and summary in the frontend.
- Shows loading and readable error states.
- Keeps the Gemini API key on the backend, outside of frontend code.

## Technologies Used

### Backend

- Java 21 language target
- Spring Boot 4.2.0
- Spring Web MVC
- Spring Validation
- Jsoup 1.18.3
- Java HTTP Client for Gemini REST API requests

### Frontend

- React 19.3.1
- Vite 8.4.2
- JavaScript and JSX
- Plain CSS

## Project Architecture

```text
Browser
  +-- React frontend (http://localhost:5173)
       +-- Vite development proxy: /api -> http://localhost:8080
            +-- ScraperController (POST /api/scrape)
                 +-- WebScraperService (Jsoup page extraction)
                 +-- GeminiService (Gemini REST API summary)
```

## Project Folder Structure

```text
ai-web-scraper-1/
+-- frontend/
|   +-- index.html
|   +-- package.json
|   +-- .env.example
|   +-- vite.config.js
|   +-- src/
|       +-- App.jsx
|       +-- App.css
|       +-- styles.css
|       +-- main.jsx
|       +-- components/
|           +-- ResultPanel.jsx
|           +-- ScrapeForm.jsx
+-- src/
|   +-- main/
|   |   +-- java/com/scraper/aiwebscraper/
|   |   |   +-- AiWebScraper1Application.java
|   |   |   +-- controller/ScraperController.java
|   |   |   +-- dto/
|   |   |   |   +-- ScrapeRequest.java
|   |   |   |   +-- ScrapeResponse.java
|   |   |   +-- service/
|   |   |       +-- GeminiService.java
|   |   |       +-- WebScraperService.java
|   |   +-- resources/application.properties
|   +-- test/java/com/scraper/aiwebscraper/
|       +-- AiWebScraper1ApplicationTests.java
+-- .gitignore
+-- mvnw
+-- mvnw.cmd
+-- pom.xml
```

## Prerequisites

- JDK 21 or newer. The Maven project is configured with Java 21.
- Node.js 22.12 or newer for the Vite version used here.
- npm, which is included with Node.js.
- A Gemini API key from Google AI Studio.

## Backend Setup and Running Instructions

1. Open a terminal in the project root.
2. Configure `GEMINI_API_KEY` using the optional root `.env` file or a Windows environment variable, as described in [Gemini API Key Configuration](#gemini-api-key-configuration).
3. Start the Spring Boot backend from that same terminal:

   ```powershell
   .\mvnw.cmd spring-boot:run
   ```

   Alternatively, if Maven is installed and available on your `PATH`, run:

   ```powershell
   mvn spring-boot:run
   ```

The backend listens on `http://localhost:8080` by default.

You can also run `AiWebScraper1Application` from Spring Tools Suite or Eclipse. If you set the key in a terminal, the IDE will not inherit it unless the IDE was started from that terminal. For IDE launches, configure the environment variable in the run configuration or set it as a Windows user environment variable and restart the IDE.

## Frontend Setup and Running Instructions

1. Open a second terminal.
2. Change to the frontend directory:

   ```powershell
   cd frontend
   ```

3. Install the frontend dependencies:

   ```powershell
   npm install
   ```

4. Start the Vite development server:

   ```powershell
   npm run dev
   ```

Open `http://localhost:5173` in a browser. Keep the Spring Boot backend running on port `8080`; with `VITE_API_BASE_URL` unset, Vite forwards frontend `/api` requests to it during development. The frontend makes a `POST /api/scrape` request in both local and production configurations.

### Frontend and backend deployment configuration

For a Vercel frontend and Render backend:

- In Vercel, set `VITE_API_BASE_URL` to `https://ai-web-scraper-5w6r.onrender.com` for the Production environment (and Preview too, if previews should call the same backend). Redeploy the frontend after changing a Vite environment variable.
- In Render, set `FRONTEND_ORIGIN` to the exact origin of your deployed Vercel site, for example `https://your-project.vercel.app` (no path or trailing slash). The backend also allows `http://localhost:5173` and `http://127.0.0.1:5173` for local development.
- Keep `GEMINI_API_KEY` configured only on Render or in the backend's local environment. Never configure it in Vercel or in a `VITE_*` variable.

For local development, leave `VITE_API_BASE_URL` unset to use the Vite proxy. `frontend/.env.example` shows the production backend URL; copy it to `frontend/.env.local` only when you want the local frontend to call the deployed backend directly. Vite environment values are bundled into frontend assets, so only public configuration such as the backend URL belongs there.

## Gemini API Key Configuration

Create or view a key in [Google AI Studio](https://aistudio.google.com/api-keys). Treat it like a password. Do not place it in Java source, `application.properties`, frontend code, or a committed file.

### Option 1: Use a local `.env` file

Create a file named `.env` in the project root, in the same directory as `pom.xml`. You can copy `.env.example` and rename the copy to `.env`. Replace its placeholder with your own key:

```dotenv
GEMINI_API_KEY=your_actual_key_goes_here
```

The backend uses `dotenv-java` to read this file when it starts. Run Spring Boot with the project root as its working directory so the file can be found.

Never commit `.env` or share it. The root `.gitignore` ignores `.env` and `.env.*`, while allowing the placeholder-only `.env.example` to be committed.

### Option 2: Use a Windows environment variable

The backend checks the process environment first. If `GEMINI_API_KEY` is set there, it takes precedence over the value in `.env`. In PowerShell, set it before starting Spring Boot:

```powershell
$env:GEMINI_API_KEY = "YOUR_GEMINI_API_KEY"
```

Replace the placeholder locally with your own key; never paste the key into this README, source control, or a chat. Start the backend from the same PowerShell window so the process inherits the variable. The variable set this way applies only to that PowerShell session.

To configure it persistently on Windows, open **Environment Variables**, add a user variable named `GEMINI_API_KEY`, and enter the key as its value. Open a new terminal or restart your IDE after saving the variable.

## API Endpoint

### `POST /api/scrape`

Local URL:

```text
http://localhost:8080/api/scrape
```

Send JSON with a `url` field:

```json
{
  "url": "https://example.com"
}
```

A successful response has this structure:

```json
{
  "title": "Example Domain",
  "extractedText": "Example Domain This domain is for use in illustrative examples...",
  "summary": "- The page introduces Example Domain.\n- It says the domain is intended for illustrative examples."
}
```

The response text is illustrative; actual page content and the generated summary depend on the URL.

## Error Handling

The API returns a JSON error object with a readable `message` when a request fails. Common responses include:

| HTTP status | Meaning |
| --- | --- |
| `400 Bad Request` | Invalid JSON, an empty URL, or a URL that is invalid or points to a restricted address. |
| `422 Unprocessable Entity` | The page was fetched but no readable text was found. |
| `502 Bad Gateway` | The webpage could not be fetched or parsed, or Gemini could not generate a summary. |
| `504 Gateway Timeout` | The webpage did not respond before the scraper timeout. |

The frontend displays the API's error message when available and provides a connection hint for failed requests.

## Security Notes

- Keep `GEMINI_API_KEY` on the backend. Never add it to React code or a `VITE_*` variable, because frontend variables are included in browser-delivered code.
- Never commit API keys, `.env` files, or local secret-bearing configuration. The root `.gitignore` excludes `.env` and `.env.*` while allowing `.env.example`. The frontend does not read or receive `GEMINI_API_KEY`.
- The scraper allows HTTP and HTTPS only, checks resolved addresses for local/private targets, and does not follow redirects. Some pages may reject automated requests; this application does not bypass bot protection.
- DNS can change between address validation and connection. For a deployed service, restrict outbound network access as an additional safeguard.
- Review the target website's terms and applicable rules before scraping it.
