// Identity photos (plan 03 Task 4): blobs in the `photos` store, keyed by id, referenced by Identity.photoId.
// A replaced photo's blob stays until gcPhotos finds no state and no snapshot using it.
// Before the db is open (tests, a failed load) photos live in memory only.
import { useEffect, useState } from 'react'
import { newId } from '../domain/ids'
import type { Id } from '../domain/types'
import type { Db } from './db'

let db: Db | null = null
const memory = new Map<Id, Blob>()

/** App hands the open db over once it has one. */
export function setPhotoDb(d: Db | null): void {
  db = d
}

export async function savePhoto(blob: Blob): Promise<Id> {
  const id = newId()
  if (db) await db.put('photos', blob, id)
  else memory.set(id, blob)
  return id
}

export async function loadPhoto(id: Id): Promise<Blob | null> {
  if (db) return (await db.get('photos', id)) ?? null
  return memory.get(id) ?? null
}

/** An object URL for the photo, made when it loads and revoked when the id changes or the component goes. */
export function usePhotoUrl(photoId: Id | null): string | null {
  const [shown, setShown] = useState<{ id: Id; url: string } | null>(null)
  useEffect(() => {
    if (photoId === null) return
    let url: string | null = null
    let live = true
    void loadPhoto(photoId).then((blob) => {
      if (!live || !blob) return
      url = URL.createObjectURL(blob)
      setShown({ id: photoId, url })
    })
    return () => {
      live = false
      if (url) URL.revokeObjectURL(url)
    }
  }, [photoId])
  return shown && shown.id === photoId ? shown.url : null
}
