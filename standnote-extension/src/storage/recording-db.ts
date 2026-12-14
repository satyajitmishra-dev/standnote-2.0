export type LocalRecordingStatus = 'RECORDING' | 'FINALIZED' | 'INTERRUPTED' | 'UPLOADED';

export interface LocalRecordingMetadata {
  recordingId: string;
  meetingId: string;
  organizationId: string;
  meetingTitle: string;
  mimeType: string;
  status: LocalRecordingStatus;
  chunkCount: number;
  totalBytes: number;
  startedAt: number;
  updatedAt: number;
}

export interface AudioChunkRecord {
  key: string;
  recordingId: string;
  sequenceNumber: number;
  blob: Blob;
  sizeBytes: number;
  createdAt: number;
}

const DB_NAME = 'standnote_recordings_db';
const DB_VERSION = 1;
const STORE_RECORDINGS = 'recordings';
const STORE_CHUNKS = 'chunks';
const DEFAULT_RETENTION_MS = 7 * 24 * 60 * 60 * 1000; // 7 days

export class StorageQuotaError extends Error {
  constructor() {
    super('Your browser storage is full. Free up space before recording again.');
    this.name = 'StorageQuotaError';
  }
}

function openDatabase(): Promise<IDBDatabase> {
  return new Promise((resolve, reject) => {
    const request = indexedDB.open(DB_NAME, DB_VERSION);

    request.onupgradeneeded = () => {
      const db = request.result;
      if (!db.objectStoreNames.contains(STORE_RECORDINGS)) {
        const recStore = db.createObjectStore(STORE_RECORDINGS, {
          keyPath: 'recordingId',
        });
        recStore.createIndex('updatedAt', 'updatedAt', { unique: false });
      }
      if (!db.objectStoreNames.contains(STORE_CHUNKS)) {
        const chunkStore = db.createObjectStore(STORE_CHUNKS, { keyPath: 'key' });
        chunkStore.createIndex('recordingId', 'recordingId', { unique: false });
      }
    };

    request.onsuccess = () => resolve(request.result);
    request.onerror = () =>
      reject(request.error ?? new Error('Failed to open IndexedDB.'));
  });
}

function wrapQuotaError(err: unknown): Error {
  if (
    err instanceof DOMException &&
    (err.name === 'QuotaExceededError' || err.code === 22)
  ) {
    return new StorageQuotaError();
  }
  return err instanceof Error ? err : new Error('IndexedDB operation failed.');
}

export const recordingDb = {
  async initRecording(meta: LocalRecordingMetadata): Promise<void> {
    const db = await openDatabase();
    return new Promise((resolve, reject) => {
      const tx = db.transaction(STORE_RECORDINGS, 'readwrite');
      tx.objectStore(STORE_RECORDINGS).put(meta);
      tx.oncomplete = () => {
        db.close();
        resolve();
      };
      tx.onerror = () => {
        db.close();
        reject(wrapQuotaError(tx.error));
      };
    });
  },

  async appendChunk(
    recordingId: string,
    sequenceNumber: number,
    blob: Blob
  ): Promise<void> {
    const db = await openDatabase();
    return new Promise((resolve, reject) => {
      const tx = db.transaction([STORE_CHUNKS, STORE_RECORDINGS], 'readwrite');
      const chunkStore = tx.objectStore(STORE_CHUNKS);
      const recStore = tx.objectStore(STORE_RECORDINGS);

      const chunkRecord: AudioChunkRecord = {
        key: `${recordingId}:${String(sequenceNumber).padStart(8, '0')}`,
        recordingId,
        sequenceNumber,
        blob,
        sizeBytes: blob.size,
        createdAt: Date.now(),
      };
      chunkStore.put(chunkRecord);

      const getReq = recStore.get(recordingId);
      getReq.onsuccess = () => {
        const existing = getReq.result as LocalRecordingMetadata | undefined;
        if (existing) {
          existing.chunkCount += 1;
          existing.totalBytes += blob.size;
          existing.updatedAt = Date.now();
          recStore.put(existing);
        }
      };

      tx.oncomplete = () => {
        db.close();
        resolve();
      };
      tx.onerror = () => {
        db.close();
        reject(wrapQuotaError(tx.error));
      };
    });
  },

  async updateStatus(
    recordingId: string,
    status: LocalRecordingStatus
  ): Promise<LocalRecordingMetadata | null> {
    const db = await openDatabase();
    return new Promise((resolve, reject) => {
      const tx = db.transaction(STORE_RECORDINGS, 'readwrite');
      const store = tx.objectStore(STORE_RECORDINGS);
      const getReq = store.get(recordingId);
      let updated: LocalRecordingMetadata | null = null;

      getReq.onsuccess = () => {
        const existing = getReq.result as LocalRecordingMetadata | undefined;
        if (existing) {
          existing.status = status;
          existing.updatedAt = Date.now();
          updated = existing;
          store.put(existing);
        }
      };

      tx.oncomplete = () => {
        db.close();
        resolve(updated);
      };
      tx.onerror = () => {
        db.close();
        reject(wrapQuotaError(tx.error));
      };
    });
  },

  async getMetadata(recordingId: string): Promise<LocalRecordingMetadata | null> {
    const db = await openDatabase();
    return new Promise((resolve, reject) => {
      const tx = db.transaction(STORE_RECORDINGS, 'readonly');
      const req = tx.objectStore(STORE_RECORDINGS).get(recordingId);
      req.onsuccess = () => {
        db.close();
        resolve((req.result as LocalRecordingMetadata | undefined) ?? null);
      };
      req.onerror = () => {
        db.close();
        reject(req.error ?? new Error('Failed to read recording metadata.'));
      };
    });
  },

  /**
   * Reassembles ordered MediaRecorder chunks into a single media container Blob.
   * Individual chunks are not standalone playable files; sequence order starting
   * at 0 (the initialization segment) is preserved.
   */
  async assembleRecordingBlob(recordingId: string): Promise<{
    blob: Blob;
    metadata: LocalRecordingMetadata;
  } | null> {
    const metadata = await this.getMetadata(recordingId);
    if (!metadata) {
      return null;
    }

    const db = await openDatabase();
    const chunks = await new Promise<AudioChunkRecord[]>((resolve, reject) => {
      const tx = db.transaction(STORE_CHUNKS, 'readonly');
      const index = tx.objectStore(STORE_CHUNKS).index('recordingId');
      const req = index.getAll(recordingId);
      req.onsuccess = () => {
        db.close();
        resolve((req.result as AudioChunkRecord[]) ?? []);
      };
      req.onerror = () => {
        db.close();
        reject(req.error ?? new Error('Failed to read recording chunks.'));
      };
    });

    chunks.sort((a, b) => a.sequenceNumber - b.sequenceNumber);
    const blob = new Blob(
      chunks.map((c) => c.blob),
      { type: metadata.mimeType || 'audio/webm' }
    );
    return { blob, metadata };
  },

  async deleteRecording(recordingId: string): Promise<void> {
    const db = await openDatabase();
    return new Promise((resolve, reject) => {
      const tx = db.transaction([STORE_CHUNKS, STORE_RECORDINGS], 'readwrite');
      const chunkStore = tx.objectStore(STORE_CHUNKS);
      const index = chunkStore.index('recordingId');
      const keyReq = index.getAllKeys(recordingId);

      keyReq.onsuccess = () => {
        const keys = keyReq.result ?? [];
        for (const key of keys) {
          chunkStore.delete(key);
        }
        tx.objectStore(STORE_RECORDINGS).delete(recordingId);
      };

      tx.oncomplete = () => {
        db.close();
        resolve();
      };
      tx.onerror = () => {
        db.close();
        reject(tx.error ?? new Error('Failed to delete recording from IndexedDB.'));
      };
    });
  },

  async cleanupExpiredRecordings(
    maxAgeMs: number = DEFAULT_RETENTION_MS
  ): Promise<number> {
    const db = await openDatabase();
    const cutoff = Date.now() - maxAgeMs;
    const allMeta = await new Promise<LocalRecordingMetadata[]>((resolve, reject) => {
      const tx = db.transaction(STORE_RECORDINGS, 'readonly');
      const req = tx.objectStore(STORE_RECORDINGS).getAll();
      req.onsuccess = () => {
        db.close();
        resolve((req.result as LocalRecordingMetadata[]) ?? []);
      };
      req.onerror = () => {
        db.close();
        reject(req.error ?? new Error('Failed to list recordings.'));
      };
    });

    let deletedCount = 0;
    for (const item of allMeta) {
      if (item.status === 'UPLOADED' || item.updatedAt < cutoff) {
        await this.deleteRecording(item.recordingId);
        deletedCount += 1;
      }
    }
    return deletedCount;
  },
};
