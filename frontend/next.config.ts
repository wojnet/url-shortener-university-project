import type { NextConfig } from "next";

const nextConfig: NextConfig = {
  async rewrites() {
    return [
      {
        source: "/api/hello",
        destination: `${process.env.BACKEND_URL ?? "http://localhost:8080"}/api/hello`,
      },
      {
        source: "/api/shortenUrl",
        destination: `${process.env.BACKEND_URL ?? "http://localhost:8080"}/api/shortenUrl`,
      },
      {
        source: "/r/:code",
        destination: `${process.env.BACKEND_URL ?? "http://localhost:8080"}/r/:code`,
      },
    ];
  },
};

export default nextConfig;
