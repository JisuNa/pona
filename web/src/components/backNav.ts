'use client'

// Path the last browser back/forward landed on, while its page renders. Live links are full page loads, so the browser
// restores the old page as it was; the clone restores the parts that matter (scroll position) itself.
// Cleared by Layout once the page's effects have run, and by any click: a popstate that only changed the query or hash
// must not make the next ordinary navigation look like Back.
let backPath: string | null = null
export const clearBackNav = () => {
  backPath = null
}
if (typeof window !== 'undefined') {
  window.addEventListener('popstate', () => (backPath = location.pathname))
  document.addEventListener('click', clearBackNav, true)
}

export const isBackNav = (path: string) => backPath === path
