// The 20-colour picker (prototype swatches()): round glowing buttons, the chosen one ringed.
import { PALETTE } from '../domain/palette'
import { cssVars } from './cssVars'
import './Swatches.css'

export interface SwatchesProps {
  value: string
  onPick: (color: string) => void
}

export function Swatches({ value, onPick }: SwatchesProps) {
  const cur = value.toUpperCase()
  return (
    <div className="sw">
      {PALETTE.map((c) => (
        <button
          key={c}
          type="button"
          className="swb"
          style={cssVars({ '--s': c })}
          aria-pressed={c.toUpperCase() === cur}
          aria-label={`Colour ${c}`}
          onClick={() => onPick(c)}
        />
      ))}
    </div>
  )
}
