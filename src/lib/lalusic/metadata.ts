export type ParsedMetadata = {
  title?: string;
  artist?: string;
  album?: string;
  artwork?: Blob;
  duration?: number;
};

const decodeText = (bytes: Uint8Array, encoding: number): string => {
  try {
    if (encoding === 0) return new TextDecoder("iso-8859-1").decode(bytes);
    if (encoding === 1) return new TextDecoder("utf-16").decode(bytes);
    if (encoding === 2) return new TextDecoder("utf-16be").decode(bytes);
    return new TextDecoder("utf-8").decode(bytes);
  } catch {
    return "";
  }
};

const syncSafe = (bytes: Uint8Array, offset: number) =>
  ((bytes[offset] & 0x7f) << 21) |
  ((bytes[offset + 1] & 0x7f) << 14) |
  ((bytes[offset + 2] & 0x7f) << 7) |
  (bytes[offset + 3] & 0x7f);

const readNullTerminated = (bytes: Uint8Array, offset: number, encoding: number) => {
  if (encoding === 1 || encoding === 2) {
    for (let i = offset; i + 1 < bytes.length; i += 2) {
      if (bytes[i] === 0 && bytes[i + 1] === 0) return { value: decodeText(bytes.slice(offset, i), encoding), next: i + 2 };
    }
    return { value: decodeText(bytes.slice(offset), encoding), next: bytes.length };
  }
  for (let i = offset; i < bytes.length; i++) {
    if (bytes[i] === 0) return { value: decodeText(bytes.slice(offset, i), encoding), next: i + 1 };
  }
  return { value: decodeText(bytes.slice(offset), encoding), next: bytes.length };
};

function parseId3(buffer: ArrayBuffer): ParsedMetadata {
  const bytes = new Uint8Array(buffer);
  if (bytes.length < 10) return {};
  if (String.fromCharCode(bytes[0], bytes[1], bytes[2]) !== "ID3") return {};
  const version = bytes[3];
  const flags = bytes[5];
  const size = syncSafe(bytes, 6);
  let offset = 10;
  const meta: ParsedMetadata = {};

  if (flags & 0x40) {
    // extended header
    const extSize = version >= 4 ? syncSafe(bytes, offset) : (bytes[offset] << 24) | (bytes[offset + 1] << 16) | (bytes[offset + 2] << 8) | bytes[offset + 3];
    offset += extSize;
  }

  const end = Math.min(bytes.length, 10 + size);
  while (offset + 10 <= end) {
    const frameId = String.fromCharCode(bytes[offset], bytes[offset + 1], bytes[offset + 2], bytes[offset + 3]);
    if (!/^[A-Z0-9]{4}$/.test(frameId)) break;
    const frameSize = version >= 4 ? syncSafe(bytes, offset + 4) : (bytes[offset + 4] << 24) | (bytes[offset + 5] << 16) | (bytes[offset + 6] << 8) | bytes[offset + 7];
    offset += 10;
    if (frameSize <= 0 || offset + frameSize > end) break;
    const body = bytes.slice(offset, offset + frameSize);
    offset += frameSize;

    if (frameId === "TIT2" || frameId === "TPE1" || frameId === "TALB" || frameId === "TPE2") {
      const value = decodeText(body.slice(1), body[0]).replace(/\0+$/, "").trim();
      if (value) {
        if (frameId === "TIT2") meta.title = value;
        else if (frameId === "TPE1") meta.artist = value;
        else meta.album = value;
      }
    } else if (frameId === "APIC") {
      const encoding = body[0];
      const mimeResult = readNullTerminated(body, 1, 0);
      const type = body[mimeResult.next];
      const descResult = readNullTerminated(body, mimeResult.next + 1, encoding);
      const data = body.slice(descResult.next);
      if (data.length > 0) {
        meta.artwork = new Blob([new Uint8Array(data)], { type: type === 3 ? "image/png" : mimeResult.value || "image/jpeg" });
      }
    }
  }
  return meta;
}

function findBox(bytes: Uint8Array, start: number, end: number, path: string[]): Uint8Array | null {
  let offset = start;
  while (offset + 8 <= end) {
    const size =
      (bytes[offset] << 24) | (bytes[offset + 1] << 16) | (bytes[offset + 2] << 8) | bytes[offset + 3];
    const type = String.fromCharCode(bytes[offset + 4], bytes[offset + 5], bytes[offset + 6], bytes[offset + 7]);
    let headerSize = 8;
    let boxSize = size;
    if (size === 1) {
      boxSize =
        bytes[offset + 8] * 2 ** 32 +
        bytes[offset + 9] * 2 ** 24 +
        bytes[offset + 10] * 2 ** 16 +
        bytes[offset + 11] * 2 ** 8 +
        bytes[offset + 12];
      headerSize = 16;
    } else if (size === 0) {
      boxSize = end - offset;
    }
    if (boxSize < headerSize) break;
    if (type === path[0]) {
      if (path.length === 1) return bytes.slice(offset + headerSize, offset + boxSize);
      const result = findBox(bytes, offset + headerSize, offset + boxSize, path.slice(1));
      if (result) return result;
    }
    offset += boxSize;
  }
  return null;
}

function parseMp4(buffer: ArrayBuffer): ParsedMetadata {
  const bytes = new Uint8Array(buffer);
  const meta: ParsedMetadata = {};
  const ilst = findBox(bytes, 0, bytes.length, ["moov", "udta", "meta", "ilst"]);
  if (!ilst) return meta;

  let offset = 0;
  while (offset + 8 <= ilst.length) {
    const size = (ilst[offset] << 24) | (ilst[offset + 1] << 16) | (ilst[offset + 2] << 8) | ilst[offset + 3];
    const type = String.fromCharCode(ilst[offset + 4], ilst[offset + 5], ilst[offset + 6], ilst[offset + 7]);
    if (size < 8) break;
    const body = ilst.slice(offset + 8, offset + size);
    const dataBox = findBox(body, 0, body.length, ["data"]);
    if (dataBox && dataBox.length > 8) {
      const dataType = (dataBox[1] << 24) | (dataBox[2] << 16) | (dataBox[3] << 8) | dataBox[4];
      const payload = dataBox.slice(8);
      if (type === "©nam") meta.title = new TextDecoder("utf-8").decode(payload).replace(/\0+$/, "");
      else if (type === "©ART" || type === "aART") meta.artist = new TextDecoder("utf-8").decode(payload).replace(/\0+$/, "");
      else if (type === "©alb") meta.album = new TextDecoder("utf-8").decode(payload).replace(/\0+$/, "");
      else if (type === "covr") {
        const mime = dataType === 14 ? "image/png" : "image/jpeg";
        meta.artwork = new Blob([new Uint8Array(payload)], { type: mime });
      }
    }
    offset += size;
  }
  return meta;
}

export function parseFileName(name: string): { title: string; artist: string } {
  const base = name.replace(/\.[^.]+$/, "").replace(/_/g, " ").trim();
  const match = base.match(/^(.+?)\s+-\s+(.+)$/);
  if (match) {
    return { artist: match[1].trim(), title: match[2].trim() };
  }
  return { artist: "Unknown Artist", title: base };
}

export async function parseMetadata(file: File): Promise<ParsedMetadata> {
  const head = await file.slice(0, 512 * 1024).arrayBuffer();
  const bytes = new Uint8Array(head);
  const isMp4 = bytes[4] === 0x66 && bytes[5] === 0x74 && bytes[6] === 0x79 && bytes[7] === 0x70; // 'ftyp'
  const isId3 = String.fromCharCode(bytes[0], bytes[1], bytes[2]) === "ID3";

  if (isMp4) {
    return parseMp4(await file.arrayBuffer());
  }
  if (isId3) {
    return parseId3(head);
  }
  return {};
}
