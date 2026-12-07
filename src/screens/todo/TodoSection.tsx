// To-do, level 2 (APP-GUIDE §5a): the Areas ⇄ Brain dump switch. The choice is saved in settings.todoTab.
import { pop } from '../../nav/Stack'
import { useApp } from '../../store/store'
import { useFeedback } from '../../ui/feedbackContext'
import { Segmented } from '../../ui/Segmented'
import { TopBar } from '../../ui/TopBar'
import { AreasGrid } from './AreasGrid'
import { DumpPane } from './DumpPane'
import './todo.css'

type Tab = 'areas' | 'dump'

export function TodoSection() {
  const tab = useApp((s) => s.data.settings.todoTab)
  const count = useApp((s) => s.data.dump.length)
  const act = useApp((s) => s.act)
  const feedback = useFeedback()

  function choose(t: Tab) {
    if (t === tab) return
    feedback.play('tap')
    act((s) => ({ ...s, settings: { ...s.settings, todoTab: t } }))
  }

  return (
    <>
      <TopBar title="To-do" small="Today" onBack={pop} />
      <Segmented
        options={[
          { value: 'areas', label: 'Areas' },
          { value: 'dump', label: count ? `Brain dump · ${count}` : 'Brain dump' },
        ]}
        value={tab}
        onChange={choose}
      />
      {tab === 'areas' ? <AreasGrid /> : <DumpPane />}
    </>
  )
}
