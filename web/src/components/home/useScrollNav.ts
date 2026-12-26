import { useEffect, useState, type RefObject } from 'react'

// Tracks whether a horizontal scroller is at its start/end, like the theme's updateNav().
export default function useScrollNav(ref: RefObject<HTMLElement | null>) {
  const [state, setState] = useState({ atStart: true, atEnd: false })
  useEffect(() => {
    const el = ref.current!
    const update = () => setState({ atStart: el.scrollLeft <= 0, atEnd: el.scrollLeft + el.clientWidth >= el.scrollWidth - 1 })
    update()
    el.addEventListener('scroll', update, { passive: true })
    const ro = new ResizeObserver(update)
    ro.observe(el)
    return () => {
      el.removeEventListener('scroll', update)
      ro.disconnect()
    }
  }, [ref])
  return state
}
