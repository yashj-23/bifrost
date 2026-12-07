// Identity, level 2 (APP-GUIDE §6a): one glass folder per area with its identity photos peeking out, an "Other"
// folder for identities whose area is archived, then the dashed New identity folder. A folder opens its first identity.
import { useState } from 'react'
import { identitiesByArea } from '../../domain/identities'
import { navKey, type L3 } from '../../nav/routes'
import { pop, prepare, push } from '../../nav/Stack'
import { useApp } from '../../store/store'
import { GlassFolder } from '../../ui/GlassFolder'
import { Icon, iconOf } from '../../ui/Icon'
import { TopBar } from '../../ui/TopBar'
import { NewIdentitySheet } from './NewIdentitySheet'
import './identity.css'

export const OTHER_COLOR = '#94A3B8'
const PICS_MAX = 3

function open(route: L3) {
  return { nav: navKey(route), onPrepare: () => prepare(route), onOpen: (from: HTMLElement) => push(route, from) }
}

export function IdentitySection() {
  const data = useApp((s) => s.data)
  const groups = identitiesByArea(data)
  const [adding, setAdding] = useState(false)

  return (
    <>
      <TopBar title="Identity" small="Who I'm becoming" onBack={pop} />
      <p className="intro">One folder per area. Some areas have two identities.</p>
      <div className="folders">
        {groups.map(({ area, identities }) => (
          <GlassFolder
            key={area?.id ?? 'other'}
            color={area?.color ?? OTHER_COLOR}
            icon={iconOf(area?.icon ?? 'star')}
            name={area?.name ?? 'Other'}
            count={identities.length === 1 ? '1 identity' : `${identities.length} identities`}
            line={identities.map((i) => i.name).join(' · ')}
            pics={identities.slice(0, PICS_MAX).map((i) => ({ color: i.color, photoId: i.photoId }))}
            {...open({ p: 'identity', id: identities[0]!.id })}
          />
        ))}
        <button type="button" className="fd new" onClick={() => setAdding(true)}>
          <span className="body">
            <span className="front">
              <Icon name="plus" />
            </span>
          </span>
          <b>New identity</b>
        </button>
      </div>
      <NewIdentitySheet open={adding} onClose={() => setAdding(false)} />
    </>
  )
}
