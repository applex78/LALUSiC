import { NextRequest } from "next/server";
import {
  AUDIUS_API,
  AUDIUS_APP_NAME,
  normalizeAudiusTrack,
  type RawAudiusTrack,
} from "@/lib/lalusic/audius";

export const dynamic = "force-dynamic";

function resolveLimit(value: string | null) {
  const parsed = Number(value ?? 20);
  if (!Number.isFinite(parsed)) return 20;
  return Math.min(50, Math.max(1, Math.trunc(parsed)));
}

export async function GET(request: NextRequest) {
  const query = request.nextUrl.searchParams.get("query")?.trim() ?? "";
  const limit = resolveLimit(request.nextUrl.searchParams.get("limit"));

  if (!query) {
    return Response.json({ tracks: [], query: "" });
  }

  const endpoint = `${AUDIUS_API}/v1/tracks/search?query=${encodeURIComponent(
    query
  )}&app_name=${encodeURIComponent(AUDIUS_APP_NAME)}&limit=${limit}`;

  try {
    const response = await fetch(endpoint, {
      headers: { accept: "application/json" },
      next: { revalidate: 60 },
    });

    if (!response.ok) {
      return Response.json(
        { error: "Online search is temporarily unavailable.", tracks: [], query },
        { status: 502 }
      );
    }

    const payload = (await response.json()) as { data?: RawAudiusTrack[] };
    const tracks = (payload.data ?? [])
      .map((track) => normalizeAudiusTrack(track))
      .filter((track): track is NonNullable<typeof track> => track !== null);

    return Response.json({ tracks, query }, { headers: { "Cache-Control": "public, max-age=60" } });
  } catch {
    return Response.json(
      { error: "Could not reach Audius. Check your connection and try again.", tracks: [], query },
      { status: 502 }
    );
  }
}
