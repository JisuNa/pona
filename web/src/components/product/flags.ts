// Simplified 20x20 flags as inline SVG; the 20px size and round crop come from the <img> classes.
const svg = (body: string) => `data:image/svg+xml,${encodeURIComponent(`<svg xmlns="http://www.w3.org/2000/svg" width="20" height="20" viewBox="0 0 20 20">${body}</svg>`)}`

export const FLAGS: Record<string, { src: string; alt: string }> = {
  FR: { src: svg('<path fill="#fff" d="M0 0h20v20H0z"/><path fill="#0055a4" d="M0 0h7v20H0z"/><path fill="#ef4135" d="M13 0h7v20h-7z"/>'), alt: 'France' },
  KR: { src: svg('<path fill="#fff" d="M0 0h20v20H0z"/><path fill="#cd2e3a" d="M5 10a5 5 0 0 1 10 0z"/><path fill="#0047a0" d="M5 10a5 5 0 0 0 10 0z"/>'), alt: 'Korea' },
  US: { src: svg('<path fill="#fff" d="M0 0h20v20H0z"/><path stroke="#b22234" stroke-width="3" d="M0 1.5h20M0 7.5h20M0 13.5h20M0 19.5h20"/><path fill="#3c3b6e" d="M0 0h10v9H0z"/>'), alt: 'United States' },
}
