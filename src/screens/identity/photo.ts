// Photos are shrunk before they are stored (plan 03 Task 4): longest side 512 px, JPEG at quality 0.85.
// HEIC, a broken file or anything the WebView can't decode throws PhotoError.

export class PhotoError extends Error {
  constructor() {
    super("Couldn't read that photo")
    this.name = 'PhotoError'
  }
}

export const PHOTO_ERROR_TOAST = "Couldn't read that photo. Try another one."

export async function resizePhoto(file: Blob, max = 512): Promise<Blob> {
  let bmp: ImageBitmap
  try {
    bmp = await createImageBitmap(file)
  } catch {
    throw new PhotoError()
  }
  try {
    if (!bmp.width || !bmp.height) throw new PhotoError()
    const k = Math.min(1, max / Math.max(bmp.width, bmp.height))
    const w = Math.max(1, Math.round(bmp.width * k))
    const h = Math.max(1, Math.round(bmp.height * k))
    const canvas = document.createElement('canvas')
    canvas.width = w
    canvas.height = h
    const ctx = canvas.getContext('2d')
    if (!ctx) throw new PhotoError()
    ctx.drawImage(bmp, 0, 0, w, h)
    const blob = await new Promise<Blob | null>((res) => canvas.toBlob(res, 'image/jpeg', 0.85))
    if (!blob) throw new PhotoError()
    return blob
  } finally {
    bmp.close()
  }
}
