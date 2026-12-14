import { useState } from 'react'
import ScrapeForm from './components/ScrapeForm.jsx'
import ResultPanel from './components/ResultPanel.jsx'
import './App.css'

const API_BASE_URL = (import.meta.env.VITE_API_BASE_URL || '').replace(/\/+$/, '')
const API_PATH = `${API_BASE_URL}/api/scrape`

export default function App() {
  const [url, setUrl] = useState('')
  const [result, setResult] = useState(null)
  const [error, setError] = useState('')
  const [loading, setLoading] = useState(false)

  async function handleScrape(submittedUrl) {
    setLoading(true)
    setError('')
    setResult(null)

    try {
      const response = await fetch(API_PATH, {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({ url: submittedUrl.trim() }),
      })

      const data = await response.json().catch(() => null)
      if (!response.ok) {
        throw new Error(data?.message || `The request failed with status ${response.status}.`)
      }
      if (!data || typeof data.title !== 'string'
          || typeof data.extractedText !== 'string'
          || typeof data.summary !== 'string') {
        throw new Error('The API returned an unexpected response. Please try again.')
      }

      setResult({ ...data, sourceUrl: submittedUrl.trim() })
    } catch (requestError) {
      setError(requestError.message || 'Could not connect to the scraper API. Please try again.')
    } finally {
      setLoading(false)
    }
  }

  return (
    <div className="app-shell">
      <header className="topbar">
        <a className="brand" href="#top" aria-label="AI Web Scraper home">
          <span className="brand-mark" aria-hidden="true">
            <span />
            <span />
            <span />
            <span />
          </span>
          <span>AI <strong>Web Scraper</strong></span>
        </a>
        <div className="topbar-note"><span className="status-dot" /> Research, made readable</div>
      </header>

      <main id="top" className="main-content">
        <section className="intro" aria-labelledby="page-title">
          <div className="eyebrow"><span className="eyebrow-line" /> YOUR WEB RESEARCH ASSISTANT</div>
          <h1 id="page-title">The web is vast.<br /><span>Get to the point.</span></h1>
          <p className="intro-copy">
            Turn a webpage into a clean, useful summary. Paste a link and let AI do the reading.
          </p>
        </section>

        <section className="workspace" aria-label="Webpage scraper">
          <aside className="input-card">
            <div className="card-kicker"><span className="step-number">01</span> ADD A WEBPAGE</div>
            <h2>Start with a link</h2>
            <p className="card-description">We’ll extract the readable content and summarize the key ideas.</p>
            <ScrapeForm
              url={url}
              onUrlChange={setUrl}
              onSubmit={handleScrape}
              loading={loading}
            />
            <div className="privacy-note">
              <svg viewBox="0 0 20 20" aria-hidden="true">
                <path d="M10 2.5 16 5v4.4c0 3.5-2.4 6.5-6 8.1-3.6-1.6-6-4.6-6-8.1V5l6-2.5Z" />
                <path d="m7.4 9.8 1.7 1.7 3.6-3.7" />
              </svg>
              Public webpages only. Private and local addresses are blocked.
            </div>
            <div className="input-decoration" aria-hidden="true">READ<br />LESS.<br /><span>KNOW</span><br />MORE.</div>
          </aside>

          <ResultPanel result={result} error={error} loading={loading} />
        </section>

        <footer className="page-footer">
          <span>AI WEB SCRAPER <span className="footer-separator">/</span> WEB RESEARCH, SIMPLIFIED</span>
          <span className="footer-built">Built for curious minds <span aria-hidden="true">✳</span></span>
        </footer>
      </main>
    </div>
  )
}
