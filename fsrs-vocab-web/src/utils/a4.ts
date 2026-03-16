export type Rect = { x: number; y: number; w: number; h: number }

export const intersects = (a: Rect, b: Rect, padding = 6) => {
  return !(
    a.x + a.w + padding < b.x ||
    a.x > b.x + b.w + padding ||
    a.y + a.h + padding < b.y ||
    a.y > b.y + b.h + padding
  )
}

export const findPosition = (
  bounds: { width: number; height: number },
  size: { w: number; h: number },
  placed: Rect[],
  maxAttempts = 120
): Rect | null => {
  const maxX = Math.max(0, bounds.width - size.w)
  const maxY = Math.max(0, bounds.height - size.h)
  for (let i = 0; i < maxAttempts; i += 1) {
    const x = Math.random() * maxX
    const y = Math.random() * maxY
    const rect: Rect = { x, y, w: size.w, h: size.h }
    if (!placed.some((p) => intersects(p, rect))) {
      return rect
    }
  }
  return null
}

export const packRects = (
  bounds: { width: number; height: number },
  sizes: { w: number; h: number }[],
  maxAttempts = 120
) => {
  const placed: Rect[] = []
  for (const size of sizes) {
    const rect = findPosition(bounds, size, placed, maxAttempts)
    if (rect) {
      placed.push(rect)
    } else {
      // fallback: place at bottom-right without overlap guarantee
      placed.push({
        x: Math.max(0, bounds.width - size.w),
        y: Math.max(0, bounds.height - size.h),
        w: size.w,
        h: size.h
      })
    }
  }
  return placed
}
