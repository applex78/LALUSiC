import { AUDIUS_API, AUDIUS_APP_NAME } from "@/lib/lalusic/audius";

export const dynamic = "force-dynamic";

export async function GET(
  request: Request,
  { params }: { params: Promise<{ id: string }> }
) {
  const { id } = await params;
  if (!id || !/^[A-Za-z0-9]+$/.test(id)) {
    return new Response("Invalid track id", { status: 400 });
  }

  const range = request.headers.get("range");
  const upstreamUrl = `${AUDIUS_API}/v1/tracks/${encodeURIComponent(
    id
  )}/stream?app_name=${encodeURIComponent(AUDIUS_APP_NAME)}`;

  try {
    let upstream = await fetch(upstreamUrl, { redirect: "manual" });

    if (upstream.status >= 300 && upstream.status < 400) {
      const location = upstream.headers.get("location");
      if (!location) {
        return new Response("Stream unavailable", { status: 502 });
      }
      upstream = await fetch(location, {
        headers: range ? { range } : {},
        redirect: "follow",
      });
    }

    if (!upstream.ok || !upstream.body) {
      return new Response("Stream unavailable", { status: 502 });
    }

    const headers = new Headers();
    headers.set("Content-Type", upstream.headers.get("content-type") ?? "audio/mpeg");
    headers.set("Accept-Ranges", upstream.headers.get("accept-ranges") ?? "bytes");
    const contentLength = upstream.headers.get("content-length");
    if (contentLength) headers.set("Content-Length", contentLength);
    const contentRange = upstream.headers.get("content-range");
    if (contentRange) headers.set("Content-Range", contentRange);
    headers.set("Cache-Control", "public, max-age=3600");

    return new Response(upstream.body, {
      status: upstream.status,
      headers,
    });
  } catch {
    return new Response("Could not reach the Audius creator node", { status: 502 });
  }
}
