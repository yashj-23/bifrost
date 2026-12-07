// Slice C Task 4: photos are shrunk to 512 px JPEGs before they are stored.
import { PhotoError, resizePhoto } from './photo'

let drawn: { w: number; h: number } | null
let canvasSize: { w: number; h: number }

function stub(width: number, height: number, fail = false) {
  drawn = null
  vi.stubGlobal('createImageBitmap', vi.fn(async () => {
    if (fail) throw new DOMException('bad', 'InvalidStateError')
    return { width, height, close: vi.fn() }
  }))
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
})

test('decode failure throws PhotoError', async () => {
  stub(0, 0, true)
  await expect(resizePhoto(new Blob(['heic']))).rejects.toBeInstanceOf(PhotoError)
  stub(0, 0)
  await expect(resizePhoto(new Blob(['empty']))).rejects.toBeInstanceOf(PhotoError)
})
