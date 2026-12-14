function EmptyState() {
  return (
    <div className="empty-state">
      <div className="empty-illustration" aria-hidden="true">
        <div className="paper paper-back" />
        <div className="paper paper-front">
          <span className="paper-line paper-line-long" />
          <span className="paper-line" />
          <span className="paper-line paper-line-short" />
        </div>
        <span className="sparkle sparkle-one">✳</span>
        <span className="sparkle sparkle-two">✦</span>
      </div>
      <p className="empty-label">YOUR SUMMARY WILL APPEAR HERE</p>
      <h2>A clearer view<br />starts with a link.</h2>
      <p className="empty-copy">Add a webpage to see its main ideas, without the noise.</p>
    </div>
  )
}

function LoadingState() {
  return (
    <div className="loading-state" role="status" aria-live="polite">
      <div className="loading-orbit" aria-hidden="true"><span /><span /><span /></div>
      <p className="loading-title">Reading the page</p>
      <p className="loading-copy">Extracting the useful bits and shaping your summary…</p>
      <div className="loading-bars" aria-hidden="true"><span /><span /><span /><span /></div>
    </div>
  )
}

function ErrorState({ message }) {
  return (
    <div className="error-state" role="alert">
      <div className="error-icon" aria-hidden="true">!</div>
      <p className="empty-label">SCRAPE NOT COMPLETED</p>
      <h2>We couldn’t read that page.</h2>
      <p className="error-message">{message}</p>
      <p className="error-hint">Check the URL and make sure the Spring Boot API is running.</p>
    </div>
  )
}

function SummaryResult({ result }) {
  async function copySummary() {
    try {
      await navigator.clipboard.writeText(result.summary)
    } catch {
      // Copy is a convenience; the summary remains selectable if clipboard access is blocked.
    }
  }

  return (
    <div className="result-content">
      <div className="result-topline">
        <div className="result-status"><span className="status-dot" /> SUMMARY READY</div>
        <button className="copy-button" type="button" onClick={copySummary} aria-label="Copy summary">
          <svg viewBox="0 0 20 20" aria-hidden="true">
            <rect x="7" y="6" width="9" height="11" rx="1.5" />
            <path d="M12.5 6V4.5A1.5 1.5 0 0 0 11 3H5.5A1.5 1.5 0 0 0 4 4.5v7A1.5 1.5 0 0 0 5.5 13H7" />
          </svg>
          Copy summary
        </button>
      </div>
      <div className="page-title-block">
        <p className="section-label">PAGE TITLE</p>
        <h2>{result.title || 'Untitled webpage'}</h2>
        <a className="source-link" href={result.sourceUrl} target="_blank" rel="noreferrer">
          {result.sourceUrl}
          <svg viewBox="0 0 16 16" aria-hidden="true"><path d="M6 3h7v7M13 3 6.5 9.5" /><path d="M11 9v3a1 1 0 0 1-1 1H4a1 1 0 0 1-1-1V6a1 1 0 0 1 1-1h3" /></svg>
        </a>
      </div>

      <section className="summary-block" aria-labelledby="summary-heading">
        <div className="summary-heading-row">
          <div className="summary-icon" aria-hidden="true">✳</div>
          <div>
            <p className="section-label">THE SHORT VERSION</p>
            <h3 id="summary-heading">AI summary</h3>
          </div>
        </div>
        <div className="summary-text">{result.summary}</div>
        <div className="summary-caption"><span /> Generated from the extracted webpage text</div>
      </section>

      <section className="extracted-block" aria-labelledby="extracted-heading">
        <div className="extracted-heading-row">
          <div>
            <p className="section-label">SOURCE MATERIAL</p>
            <h3 id="extracted-heading">Extracted text</h3>
          </div>
          <span className="text-count">{result.extractedText.length.toLocaleString()} characters</span>
        </div>
        <div className="extracted-text">{result.extractedText}</div>
      </section>
    </div>
  )
}

export default function ResultPanel({ result, error, loading }) {
  return (
    <section className={`result-card${result ? ' has-result' : ''}`} aria-label="Scrape result">
      {loading ? <LoadingState /> : error ? <ErrorState message={error} /> : result ? <SummaryResult result={result} /> : <EmptyState />}
    </section>
  )
}
