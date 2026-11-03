"use client";

import { useEffect, useState } from "react";

export default function Home() {
  const [message, setMessage] = useState("Loading...");

  useEffect(() => {
    const controller = new AbortController();

    async function loadMessage() {
      try {
        const response = await fetch("/api/hello", { signal: controller.signal });
        if (!response.ok) {
          throw new Error(`Backend returned ${response.status}`);
        }
        setMessage(await response.text());
      } catch (error) {
        if (!controller.signal.aborted) {
          console.error("Could not load the backend message:", error);
          setMessage("Could not load the backend message. Check the service logs.");
        }
      }
    }

    void loadMessage();
    return () => controller.abort();
  }, []);

  return (
    <main>
      <h1>Simple app</h1>
      <p>{message}</p>
    </main>
  );
}
