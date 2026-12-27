import { onBeforeUnmount, onMounted, watch, type Ref } from 'vue'

/**
 * Runs a low-resolution canvas animation at a fixed frame rate. It rests while the canvas is off screen,
 * and shows a single still when motion is reduced or `animate` is off.
 */
export function usePixelLoop(
  canvas: Ref<HTMLCanvasElement | undefined>,
  options: { width: number; height: number; fps: number; animate?: () => boolean; step: (seconds: number) => void; draw: (image: ImageData, still: boolean) => void },
) {
  const interval = 1000 / options.fps
  let context: CanvasRenderingContext2D | null = null
  let image: ImageData | undefined
  let observer: IntersectionObserver | undefined
  let request: number | undefined
  let visible = true
  let last = 0

  function render(still: boolean) {
    if (!context || !image) return
    options.draw(image, still)
    context.putImageData(image, 0, 0)
  }
  function tick(now: number) {
    request = requestAnimationFrame(tick)
    // A little slack, so a 60 Hz screen doesn't skip every other frame.
    if (now - last < interval - 3) return
    options.step(Math.min(now - last, 100) / 1000)
    last = now
    render(false)
  }
  function update() {
    const allowed = (options.animate?.() ?? true) && !window.matchMedia('(prefers-reduced-motion: reduce)').matches
    if (allowed && visible) request ??= requestAnimationFrame(tick)
    else if (request !== undefined) {
      cancelAnimationFrame(request)
      request = undefined
    }
    if (!allowed) render(true)
  }

  function resize(width: number, height: number) {
    if (!canvas.value || !context || (canvas.value.width === width && canvas.value.height === height)) return
    canvas.value.width = width
    canvas.value.height = height
    image = context.createImageData(width, height)
    render(request === undefined)
  }

  onMounted(() => {
    context = canvas.value!.getContext('2d')
    image = context?.createImageData(options.width, options.height)
    render(false)
    update()
    observer = new IntersectionObserver((entries) => {
      visible = !!entries.at(-1)?.isIntersecting
      update()
    })
    observer.observe(canvas.value!)
  })
  if (options.animate) watch(options.animate, update)
  onBeforeUnmount(() => {
    if (request !== undefined) cancelAnimationFrame(request)
    observer?.disconnect()
  })
  /** `redraw`: for a scene that changed while it stands still. */
  return { resize, redraw: () => request === undefined && render(true) }
}
