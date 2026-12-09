const DB_NAME = 'woodimension-web'
const STORE_NAME = 'local-data'

let dbPromise: Promise<IDBDatabase> | null = null

function openDatabase(): Promise<IDBDatabase> {
  if (!dbPromise) {
    dbPromise = new Promise<IDBDatabase>((resolve, reject) => {
      const request = indexedDB.open(DB_NAME, 1)
      request.onupgradeneeded = () => request.result.createObjectStore(STORE_NAME)
      request.onsuccess = () => {
        const db = request.result
        db.onclose = () => { dbPromise = null }
        resolve(db)
      }
      request.onerror = () => reject(request.error)
    }).catch((error) => { dbPromise = null; throw error })
  }
  return dbPromise
}

export async function loadLocal<T>(key: string, fallback: T): Promise<T> {
  try {
    const db = await openDatabase()
    return await new Promise<T>((resolve, reject) => {
      const request = db.transaction(STORE_NAME, 'readonly').objectStore(STORE_NAME).get(key)
      request.onsuccess = () => resolve((request.result as T | undefined) ?? fallback)
      request.onerror = () => reject(request.error)
    })
  } catch {
    return fallback
  }
}

export async function saveLocal<T>(key: string, value: T): Promise<boolean> {
  try {
    const db = await openDatabase()
    await new Promise<void>((resolve, reject) => {
      const tx = db.transaction(STORE_NAME, 'readwrite')
      tx.objectStore(STORE_NAME).put(value, key)
      tx.oncomplete = () => resolve()
      tx.onerror = () => reject(tx.error)
    })
    return true
  } catch {
    return false
  }
}

export async function deleteLocal(key: string): Promise<boolean> {
  try {
    const db = await openDatabase()
    await new Promise<void>((resolve, reject) => {
      const tx = db.transaction(STORE_NAME, 'readwrite')
      tx.objectStore(STORE_NAME).delete(key)
      tx.oncomplete = () => resolve()
      tx.onerror = () => reject(tx.error)
    })
    return true
  } catch {
    return false
  }
}

/** The stored keys that start with [prefix] (string keys only). */
export async function localKeys(prefix: string): Promise<string[]> {
  try {
    const db = await openDatabase()
    return await new Promise<string[]>((resolve, reject) => {
      const request = db.transaction(STORE_NAME, 'readonly').objectStore(STORE_NAME).getAllKeys()
      request.onsuccess = () => resolve((request.result as IDBValidKey[]).filter((k): k is string => typeof k === 'string' && k.startsWith(prefix)))
      request.onerror = () => reject(request.error)
    })
  } catch {
    return []
  }
}

/** Small preferences live in localStorage; every access is guarded because private modes can throw. */
export function readPref<T>(key: string, fallback: T): T {
  try {
    const raw = localStorage.getItem(`woodimension.${key}`)
    return raw === null ? fallback : (JSON.parse(raw) as T)
  } catch {
    return fallback
  }
}
export function writePref<T>(key: string, value: T) {
  try { localStorage.setItem(`woodimension.${key}`, JSON.stringify(value)) } catch { /* storage blocked */ }
}

export type PersistState = 'persisted' | 'not-persisted' | 'unsupported'

/**
 * Asks the browser not to clear this site's data automatically. Safari otherwise removes storage
 * for sites that haven't been opened for about a week, unless the app is on the home screen.
 */
export async function requestPersistence(): Promise<PersistState> {
  try {
    if (!navigator.storage?.persist) return 'unsupported'
    if (await navigator.storage.persisted()) return 'persisted'
    return (await navigator.storage.persist()) ? 'persisted' : 'not-persisted'
  } catch {
    return 'unsupported'
  }
}
export async function persistenceState(): Promise<PersistState> {
  try {
    if (!navigator.storage?.persisted) return 'unsupported'
    return (await navigator.storage.persisted()) ? 'persisted' : 'not-persisted'
  } catch {
    return 'unsupported'
  }
}

/** Downloads a text file. The object URL is kept briefly so Safari and Firefox can start the download. */
export function downloadText(filename: string, text: string, type = 'application/json') {
  const url = URL.createObjectURL(new Blob([text], { type }))
  const a = document.createElement('a')
  a.href = url
  a.download = filename
  a.rel = 'noopener'
  a.style.display = 'none'
  document.body.appendChild(a)
  a.click()
  setTimeout(() => { a.remove(); URL.revokeObjectURL(url) }, 30_000)
}
