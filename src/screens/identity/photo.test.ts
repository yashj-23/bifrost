// Slice C Task 4: photos are shrunk to 512 px JPEGs before they are stored, and decoded already shrunk.
import { PhotoError, resizePhoto } from './photo'

let drawn: { w: number; h: number } | null
let canvasSize: { w: number; h: number }
let decodeOptions: ImageBitmapOptions | undefined

/** A photo of width × height: its header reads fine unless `bad`, and decoding fails when `fail`. */
function stub(width: number, height: number, { fail = false, bad = false } = {}) {
  drawn = null
  decodeOptions = undefined
  vi.stubGlobal('URL', Object.assign(URL, { createObjectURL: () => 'blob:x', revokeObjectURL: () => {} }))
  vi.stubGlobal(
    'Image',
    class {
      naturalWidth = 0
      naturalHeight = 0
      onload: (() => void) | null = null
      onerror: (() => void) | null = null
      set src(_: string) {
        queueMicrotask(() => {
          if (bad) return this.onerror?.()
          this.naturalWidth = width
          this.naturalHeight = height
          this.onload?.()
        })
      }
    },
  )
  vi.stubGlobal(
    'createImageBitmap',
    vi.fn(async (_b: Blob, o?: ImageBitmapOptions) => {
      if (fail) throw new DOMException('bad', 'InvalidStateError')
      decodeOptions = o
      return { width: o?.resizeWidth ?? width, height: o?.resizeHeight ?? height, close: vi.fn() }
    }),
  )
  const real = document.createElement.bind(document)
  vi.spyOn(document, 'createElement').mockImplementation(((tag: string) => {
    if (tag !== 'canvas') return real(tag)
    const c = {
      width: 0,
      height: 0,
      getContext: () => ({ drawImage: (_b: unknown, _x: number, _y: number, w: number, h: number) => (drawn = { w, h }) }),
      toBlob: (cb: (b: Blob | null) => void, type: string, q: number) => {
        canvasSize = { w: c.width, h: c.height }
        cb(new Blob([`${type} ${q}`], { type }))
      },
    }
    return c as unknown as HTMLCanvasElement
  }) as typeof document.createElement)
}

afterEach(() => {
  vi.unstubAllGlobals()
  vi.restoreAllMocks()
})

test('resize keeps aspect, longest side 512, JPEG at 0.85', async () => {
  stub(2000, 1000)
  const out = await resizePhoto(new Blob(['x']))
  expect(canvasSize).toEqual({ w: 512, h: 256 })
  expect(drawn).toEqual({ w: 512, h: 256 })
  expect(out.type).toBe('image/jpeg')
  expect(await out.text()).toBe('image/jpeg 0.85')
  stub(900, 3000)
  await resizePhoto(new Blob(['x']))
  expect(canvasSize).toEqual({ w: 154, h: 512 })
})

test('small images are not upscaled', async () => {
  stub(300, 200)
  await resizePhoto(new Blob(['x']))
  expect(canvasSize).toEqual({ w: 300, h: 200 })
  expect(decodeOptions).toMatchObject({ resizeWidth: 300, resizeHeight: 200 })
})

test('decode failure throws PhotoError', async () => {
  stub(10, 10, { bad: true }) // HEIC the WebView can't read: even the header fails
  await expect(resizePhoto(new Blob(['heic']))).rejects.toBeInstanceOf(PhotoError)
  stub(10, 10, { fail: true })
  await expect(resizePhoto(new Blob(['x']))).rejects.toBeInstanceOf(PhotoError)
  stub(0, 0)
  await expect(resizePhoto(new Blob(['empty']))).rejects.toBeInstanceOf(PhotoError)
})

test('a huge camera photo is decoded already shrunk, never at full size', async () => {
  stub(8160, 6120) // 50 MP
  await resizePhoto(new Blob(['x']))
  expect(decodeOptions).toMatchObject({ resizeWidth: 512, resizeHeight: 384, resizeQuality: 'high' })
  expect(canvasSize).toEqual({ w: 512, h: 384 })
})
