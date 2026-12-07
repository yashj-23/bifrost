// The Brain dump side of To-do (APP-GUIDE §5d): get it out fast, then Sort it one item at a time.
import { useState } from 'react'
import { TYPES } from '../../domain/dump'
import { useDump } from '../../store/selectors'
import { cssVars } from '../../ui/cssVars'
import { Icon } from '../../ui/Icon'
import { DumpInput } from './DumpInput'
import { SortSheet } from './SortSheet'

export function DumpPane() {
  const dump = useDump()
  const [sorting, setSorting] = useState(false)
  const n = dump.length

  return (
    <>
      <p className="intro">Anything that pops into your head. Get it out, sort it later.</p>
      <div className="sec" style={{ paddingTop: 12 }}>
        <DumpInput />
        {n > 0 && (
          <button type="button" className="sortbtn" onClick={() => setSorting(true)}>
            <Icon name="sort" />
            <span>
              <b>Sort it</b>
              <small>
                {n} {n === 1 ? 'item' : 'items'} · about {Math.ceil(n / 2)} min
              </small>
            </span>
          </button>
        )}
        <div className="drows">
          {dump.map((d) => (
            <div key={d.id} className="drow">
              <span className="tyb" style={cssVars({ '--a': TYPES[d.type] })}>
                {d.type}
              </span>
              <span>{d.text}</span>
            </div>
          ))}
          {n === 0 && <p className="intro" style={{ textAlign: 'center', padding: 30 }}>Empty. Your head is clear.</p>}
        </div>
        <div style={{ height: 30 }} />
      </div>
      <SortSheet open={sorting} onClose={() => setSorting(false)} />
    </>
  )
}
