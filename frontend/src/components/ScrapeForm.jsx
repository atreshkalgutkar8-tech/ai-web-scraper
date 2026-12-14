export default function ScrapeForm({ url, onUrlChange, onSubmit, loading }) {
  function handleSubmit(event) {
    event.preventDefault()
    onSubmit(url)
  }

  return (
    <form className="scrape-form" onSubmit={handleSubmit}>
      <label className="field-label" htmlFor="webpage-url">WEBPAGE URL</label>
      <div className="url-field">
        <svg viewBox="0 0 20 20" aria-hidden="true">
          <circle cx="10" cy="10" r="7.25" />
          <path d="M2.9 10h14.2M10 2.8c1.9 2 2.8 4.4 2.8 7.2s-.9 5.2-2.8 7.2c-1.9-2-2.8-4.4-2.8-7.2S8.1 4.8 10 2.8Z" />
        </svg>
        <input
          id="webpage-url"
          type="url"
          name="url"
          value={url}
          onChange={(event) => onUrlChange(event.target.value)}
          placeholder="https://example.com/article"
          autoComplete="url"
          required
          disabled={loading}
          aria-describedby="url-help"
        />
      </div>
      <p id="url-help" className="field-help">Enter the full link, including https://</p>
      <button className="submit-button" type="submit" disabled={loading || !url.trim()}>
        {loading ? (
          <>
            <span className="button-spinner" aria-hidden="true" /> Summarizing
          </>
        ) : (
          <>
            Summarize
            <svg viewBox="0 0 20 20" aria-hidden="true">
              <path d="M4 10h11M10 5l5 5-5 5" />
            </svg>
          </>
        )}
      </button>
    </form>
  )
}
