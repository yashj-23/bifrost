// v0.7.0: folders inside folders, to any depth.
import { addCard, addFolder, removeFolderWithUndo } from './overview'
import { childFolders, folderPath, topFolders } from './folders'
import { playbookCards } from './playbook'
import { createSeed } from './seed'
import type { AppState } from './types'

const NOW = new Date(2026, 11, 8, 10)
const byName = (s: AppState, n: string) => s.folders.find((f) => f.name === n)!

/** Knowledge → Physics → Mechanics, with a card in each of Physics and Mechanics. */
function nested() {
  let s = createSeed(NOW)
  const knowledge = byName(s, 'Knowledge')
  s = addFolder(s, 'overview', 'Physics', '#ff0000', knowledge.id)
  s = addFolder(s, 'overview', 'Mechanics', '#00ff00', byName(s, 'Physics').id)
  s = addCard(s, byName(s, 'Physics').id, 'F = m a', NOW)
  s = addCard(s, byName(s, 'Mechanics').id, 'v = u + a t', NOW)
  return { s, knowledge }
}

test('a folder inside a folder takes its section from the parent and goes last among its siblings', () => {
  const { s, knowledge } = nested()
  const physics = byName(s, 'Physics')
  expect(physics).toMatchObject({ parentId: knowledge.id, section: 'playbook', kind: 'cards' })
  const s2 = addFolder(s, 'playbook', 'Chemistry', '#0000ff', knowledge.id)
  expect(childFolders(s2, knowledge.id).map((f) => f.name)).toEqual(['Physics', 'Chemistry'])
  expect(addFolder(s, 'playbook', 'Lost', '#000000', 'missing-id')).toBe(s)
})

test('sections list only their top folders', () => {
  const { s } = nested()
  expect(topFolders(s, 'playbook').map((f) => f.name)).toEqual(['Environment', 'Past mistakes', 'Knowledge', 'Rules'])
})

test('folderPath runs from the top folder down', () => {
  const { s } = nested()
  expect(folderPath(s, byName(s, 'Mechanics').id).map((f) => f.name)).toEqual(['Knowledge', 'Physics', 'Mechanics'])
})

test('deleting a folder takes everything inside it; Undo brings it all back', () => {
  const { s, knowledge } = nested()
  const { state, undo } = removeFolderWithUndo(s, knowledge.id)
  for (const n of ['Knowledge', 'Physics', 'Mechanics']) expect(state.folders.some((f) => f.name === n)).toBe(false)
  expect(state.cards.some((c) => c.text === 'F = m a' || c.text === 'v = u + a t')).toBe(false)
  const back = undo(state)
  expect(back.folders).toHaveLength(s.folders.length)
  expect(back.cards).toHaveLength(s.cards.length)
})

test('the Playbook plan sees cards in sub-folders, right after their parent', () => {
  const { s } = nested()
  const texts = playbookCards(s).map((c) => c.text)
  const i = texts.indexOf('F = m a')
  expect(texts[i + 1]).toBe('v = u + a t')
  expect(texts[i - 1]).toBe(s.cards.filter((c) => c.folderId === byName(s, 'Knowledge').id).sort((a, b) => a.order - b.order).at(-1)!.text)
})
