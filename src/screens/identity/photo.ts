// Photos are shrunk before they are stored (plan 03 Task 4): longest side 512 px, JPEG at quality 0.85.
// The size is read from the file's header first, so the phone decodes straight to 512 px: a 50 MP camera photo
// at full size would need about 200 MB. HEIC, a broken file or anything the WebView can't decode throws PhotoError.

export class PhotoError extends Error {
  constructor() {
    super("Couldn't read that photo")
    this.name = 'PhotoError'
  }
}

export const PHOTO_ERROR_TOAST = "Couldn't read that photo. Try another one."

/** Width and height from the image header (an <img> load reads the header; it decodes pixels only when drawn). */
function sizeOf(file: Blob): Promise<{ w: number; h: number }> {
  const url = URL.createObjectURL(file)
  return new Promise<{ w: number; h: number }>((resolve, reject) => {
    const img = new Image()
    img.onload = () => resolve({ w: img.naturalWidth, h: img.naturalHeight })
    img.onerror = () => reject(new PhotoError())
    img.src = url
  }).finally(() => URL.revokeObjectURL(url))
}

export async function resizePhoto(file: Blob, max = 512): Promise<Blob> {
  const { w: W, h: H } = await sizeOf(file)
  if (!W || !H) throw new PhotoError()
  const k = Math.min(1, max / Math.max(W, H))
  const w = Math.max(1, Math.round(W * k))
  const h = Math.max(1, Math.round(H * k))
  let bmp: ImageBitmap
  try {
    bmp = await createImageBitmap(file, { resizeWidth: w, resizeHeight: h, resizeQuality: 'high' })
  } catch {
    throw new PhotoError()
  }
  try {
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
