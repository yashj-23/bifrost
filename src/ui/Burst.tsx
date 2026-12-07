// Confetti burst (prototype burst()): 16 pieces fly out with transform + opacity only, then remove themselves.
import './Burst.css'

const E = 'cubic-bezier(.22,1,.36,1)'
const PIECES = 16

function reducedMotion(): boolean {
  return typeof matchMedia === 'function' && matchMedia('(prefers-reduced-motion: reduce)').matches
}

export function burst(el: Element, color: string): void {
  if (reducedMotion() || typeof el.animate !== 'function') return
  const r = el.getBoundingClientRect()
  const x = r.left + r.width / 2
  const y = r.top + r.height / 2
  for (let i = 0; i < PIECES; i++) {
    const b = document.createElement('i')
    b.className = 'burst'
    b.style.cssText = `left:${x}px;top:${y}px;background:${i % 3 ? color : '#FFC93C'}`
    document.body.append(b)
    const a = (Math.PI * 2 * i) / PIECES
    const d = 50 + Math.random() * 50
    b.animate(
      [
        { transform: 'translate(-50%,-50%)', opacity: 1 },
        { transform: `translate(${Math.cos(a) * d - 4}px,${Math.sin(a) * d - 4}px) rotate(${Math.random() * 300}deg) scale(.4)`, opacity: 0 },
      ],
      { duration: 800, easing: E },
    ).onfinish = () => b.remove()
  }
}
