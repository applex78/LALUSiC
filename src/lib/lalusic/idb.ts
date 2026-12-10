const DB_NAME = "lalusic";
const DB_VERSION = 2;

export const STORES = {
  songs: "songs",
  playlists: "playlists",
  history: "history",
  settings: "settings",
  blobs: "blobs",
  audius: "audiusSongs",
} as const;

let dbPromise: Promise<IDBDatabase> | null = null;

function openDb(): Promise<IDBDatabase> {
  if (typeof indexedDB === "undefined") {
    return Promise.reject(new Error("IndexedDB is not available in this browser."));
  }
  if (!dbPromise) {
    dbPromise = new Promise((resolve, reject) => {
      const request = indexedDB.open(DB_NAME, DB_VERSION);
      request.onupgradeneeded = () => {
        const db = request.result;
        if (!db.objectStoreNames.contains(STORES.songs)) {
          db.createObjectStore(STORES.songs, { keyPath: "id" });
        }
        if (!db.objectStoreNames.contains(STORES.playlists)) {
          db.createObjectStore(STORES.playlists, { keyPath: "id" });
        }
        if (!db.objectStoreNames.contains(STORES.history)) {
          const store = db.createObjectStore(STORES.history, { keyPath: "id" });
          store.createIndex("playedAt", "playedAt");
        }
        if (!db.objectStoreNames.contains(STORES.settings)) {
          db.createObjectStore(STORES.settings);
        }
        if (!db.objectStoreNames.contains(STORES.blobs)) {
          db.createObjectStore(STORES.blobs);
        }
        if (!db.objectStoreNames.contains(STORES.audius)) {
          db.createObjectStore(STORES.audius, { keyPath: "id" });
        }
      };
      request.onsuccess = () => resolve(request.result);
      request.onerror = () => reject(request.error);
    });
  }
  return dbPromise;
}

async function tx<T>(
  store: string,
  mode: IDBTransactionMode,
  run: (store: IDBObjectStore) => IDBRequest<T> | void
): Promise<T | undefined> {
  const db = await openDb();
  return new Promise((resolve, reject) => {
    const transaction = db.transaction(store, mode);
    const objectStore = transaction.objectStore(store);
    let result: T | undefined;
    const request = run(objectStore);
    if (request) {
      request.onsuccess = () => {
        result = request.result;
      };
    }
    transaction.oncomplete = () => resolve(result);
    transaction.onerror = () => reject(transaction.error);
    transaction.onabort = () => reject(transaction.error);
  });
}

export const idb = {
  async getAll<T>(store: string): Promise<T[]> {
    return ((await tx<T[]>(store, "readonly", (s) => s.getAll() as IDBRequest<T[]>)) ?? []) as T[];
  },
  async get<T>(store: string, key: IDBValidKey): Promise<T | undefined> {
    return await tx<T>(store, "readonly", (s) => s.get(key) as IDBRequest<T>);
  },
  async put(store: string, value: unknown, key?: IDBValidKey): Promise<void> {
    await tx(store, "readwrite", (s) => s.put(value, key));
  },
  async delete(store: string, key: IDBValidKey): Promise<void> {
    await tx(store, "readwrite", (s) => s.delete(key));
  },
  async clear(store: string): Promise<void> {
    await tx(store, "readwrite", (s) => s.clear());
  },
};
