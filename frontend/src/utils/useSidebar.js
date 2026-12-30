import { useCallback, useEffect, useState } from 'react'

const MIN_WIDTH = 212
const MAX_WIDTH = 320
const DEFAULT_WIDTH = 248
const COLLAPSE_THRESHOLD = 148

function readStoredWidth() {
  try {
    const raw = Number(localStorage.getItem('tnb.sidebar.width'))
    if (Number.isFinite(raw) && raw >= MIN_WIDTH && raw <= MAX_WIDTH) return raw
  } catch {
    // ignore storage errors
  }
  return DEFAULT_WIDTH
}

function readStoredCollapsed() {
  try {
    return localStorage.getItem('tnb.sidebar.collapsed') === 'true'
  } catch {
    return false
  }
}

export function useSidebar() {
  const [collapsed, setCollapsed] = useState(readStoredCollapsed)
  const [width, setWidth] = useState(readStoredWidth)
  const [dragging, setDragging] = useState(false)
  const [mobileOpen, setMobileOpen] = useState(false)

  useEffect(() => {
    try {
      localStorage.setItem('tnb.sidebar.collapsed', String(collapsed))
      localStorage.setItem('tnb.sidebar.width', String(width))
    } catch {
      // ignore
    }
  }, [collapsed, width])

  const toggleDesktop = useCallback(() => {
    setCollapsed((v) => !v)
  }, [])

  const startResize = useCallback((event) => {
    event.preventDefault()
    setDragging(true)
    const onMove = (moveEvent) => {
      const nextX = moveEvent.clientX
      if (nextX < COLLAPSE_THRESHOLD) {
        setCollapsed(true)
      } else {
        setCollapsed(false)
        setWidth(Math.max(MIN_WIDTH, Math.min(MAX_WIDTH, Math.round(nextX))))
      }
    }
    const onUp = () => {
      setDragging(false)
      window.removeEventListener('pointermove', onMove)
      window.removeEventListener('pointerup', onUp)
    }
    window.addEventListener('pointermove', onMove)
    window.addEventListener('pointerup', onUp)
  }, [])

  return {
    collapsed,
    width,
    dragging,
    mobileOpen,
    setMobileOpen,
    toggleDesktop,
    startResize,
  }
}
