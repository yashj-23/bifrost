// The Areas side of To-do: a glass folder per area in priority order ("#rank · done/total" and NEXT), then
// Routines, then the dashed New area folder.
import { useState } from 'react'
import { navKey, type L3 } from '../../nav/routes'
import { prepare, push } from '../../nav/Stack'
import { useAreaFolders, useRoutinesToday } from '../../store/selectors'
import { GlassFolder } from '../../ui/GlassFolder'
import { Icon, iconOf } from '../../ui/Icon'
import { NewAreaSheet } from './NewAreaSheet'

export const ROUTINES_COLOR = '#22C55E'

function open(route: L3) {
  return { nav: navKey(route), onPrepare: () => prepare(route), onOpen: (from: HTMLElement) => push(route, from) }
}

export function AreasGrid() {
  const folders = useAreaFolders()
  const routines = useRoutinesToday()
  const [adding, setAdding] = useState(false)

  return (
    <>
      <p className="intro">Sorted by your priorities. Each area shows only its next step.</p>
      <div className="folders">
        {folders.map(({ area, rank, progress, line }) => (
          <GlassFolder
            key={area.id}
            color={area.color}
            icon={iconOf(area.icon)}
            name={area.name}
            count={`${rank ? `#${rank} · ` : ''}${progress.done}/${progress.total}`}
            line={line}
            {...open({ p: 'area', id: area.id })}
          />
        ))}
        <GlassFolder
          color={ROUTINES_COLOR}
          icon="rep"
          name="Routines"
          count={`${routines.progress.done}/${routines.progress.total}`}
          line="Every day, no matter what"
          {...open({ p: 'routines' })}
        />
        <button type="button" className="fd new" onClick={() => setAdding(true)}>
          <span className="body">
            <span className="front">
              <Icon name="plus" />
            </span>
          </span>
          <b>New area</b>
        </button>
      </div>
      <NewAreaSheet open={adding} onClose={() => setAdding(false)} />
    </>
  )
}
