import { NextRequest } from "next/server";
import {
  AUDIUS_API,
  AUDIUS_APP_NAME,
  normalizeAudiusTrack,
  type RawAudiusTrack,
} from "@/lib/lalusic/audius";

export const dynamic = "force-dynamic";

export async function GET(request: NextRequest) {
  const parsed = Number(request.nextUrl.searchParams.get("limit") ?? 20);
  const limit = Number.isFinite(parsed) ? Math.min(50, Math.max(1, Math.trunc(parsed))) : 20;

  const endpoint = `${AUDIUS_API}/v1/tracks/trending?app_name=${encodeURIComponent(
    AUDIUS_APP_NAME
  )}&limit=${limit}`;

  try {
    const response = await fetch(endpoint, {
      headers: { accept: "application/json" },
      next: { revalidate: 300 },
    });

    if (!response.ok) {
      return Response.json(
        { error: "The online catalogue is temporarily unavailable.", tracks: [], query: "" },
        { status: 502 }
      );
    }

    const payload = (await response.json()) as { data?: RawAudiusTrack[] };
    const tracks = (payload.data ?? [])
      .map((track) => normalizeAudiusTrack(track))
      .filter((track): track is NonNullable<typeof track> => track !== null);

    return Response.json({ tracks, query: "" }, { headers: { "Cache-Control": "public, max-age=300" } });
  } catch {
    return Response.json(
      { error: "Could not reach Audius. Check your connection and try again.", tracks: [], query: "" },
      { status: 502 }
    );
  }
}
