"use client";

import { useState } from "react";

export default function Home() {
  const [url, setUrl] = useState<string>("");
  const [shortUrl, setShortUrl] = useState<string>("");
  const [error, setError] = useState("");
  const [loading, setLoading] = useState(false);

  const submit = async () => {
    if (loading) return;
    setLoading(true);
    setError("");
    setShortUrl("");
    try {
      const response = await fetch("/api/shortenUrl", {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify({ url }),
      });
      const result = await response.text();
      if (!response.ok) {
        setError(result || `Request failed (${response.status})`);
        return;
      }
      const path = new URL(result).pathname;
      setShortUrl(new URL(path, window.location.origin).href);
      setUrl("");
    } catch (error) {
      console.error("Could not shorten URL:", error);
      setError("Could not shorten the URL. Please try again.");
    } finally {
      setLoading(false);
    }
  };

  return (
    <main className="w-full min-h-screen flex flex-col items-center justify-start">
      <div className="flex flex-col items-center gap-3 mt-64">
        <h2 className="text-4xl text-gray-800 font-bold">URL Shortener</h2>
        <div className="w-64 flex gap-1 justify-between items-center border border-gray-300 rounded-xl mb-5">
          <input
            type="text"
            placeholder="Enter URL"
            value={url}
            onChange={(e) => setUrl(e.target.value)}
            className="py-1 px-2 grow rounded-xl focus:outline-none"
            onKeyDown={(e) => {
              if (e.key === "Enter") submit();
            }}
          />
          <button
            className="cursor-pointer py-1 px-2 text-gray-800"
            onClick={submit}
            disabled={loading}
            aria-label="Shorten URL"
          >
            ⤷
          </button>
        </div>
        <div className="min-h-8 w-64 flex flex-col items-center gap-1">
          <h2 className="text-gray-700">Your shortened URL:</h2>
          <div className="w-full flex justify-between items-center gap-2 rounded-xl bg-gray-100 px-2 py-1">
            {(!shortUrl && !error) && <code className="text-gray-500 text-xs">No URL yet</code>}
            {error && <code className="text-gray-500 text-xs">{error}</code>}
            {shortUrl && <>
              <code className="text-gray-500 text-xs">{shortUrl}</code>
              <button
                onClick={() => navigator.clipboard.writeText(shortUrl)}
                className="cursor-pointer -translate-y-1px"
              >
                🗐
              </button>
            </>}
          </div>
        </div>
      </div>
      <footer className="w-full h-28 flex flex-col justify-center items-center mt-auto shrink-0">
        <p className="text-gray-600 text-sm">© 2026 URL Shortener</p>
        <p className="text-gray-400 text-xs">Wojciech Glid</p>
      </footer>
    </main>
  );
}
