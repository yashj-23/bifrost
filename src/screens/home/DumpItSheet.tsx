// "Dump it", from the Home + button: the brain dump's input in a sheet. It closes after one item.
import { useApp } from '../../store/store'
import { Sheet } from '../../ui/Sheet'
import { DumpInput } from '../todo/DumpInput'
import '../todo/todo.css'

export function DumpItSheet({ open, onClose }: { open: boolean; onClose: () => void }) {
  return (
    <Sheet open={open} onClose={onClose} title="Dump it" accent="#3B82F6">
      {open && (
        <DumpInput
          onAdded={() => {
            useApp.getState().toast('In your brain dump')
            onClose()
          }}
        />
      )}
    </Sheet>
  )
}
