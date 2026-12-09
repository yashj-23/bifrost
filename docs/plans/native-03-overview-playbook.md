# N3 Overview + Playbook Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:executing-plans (inline) with superpowers:test-driven-development. Steps use checkbox (`- [ ]`) syntax.

**Goal:** Overview and Playbook work fully. This is DESIGN §1.3 and §1.7:
- priorities
- notes
- own folders at any depth
- cards
- the long-press folder menu
- Play cards
- today's card on Home

**Architecture:**
- Screens live in `screens/cards/`.
- The rules come from N0 Task 7 (`Overview.kt`, `Folders.kt`, `Playbook.kt`).
- One shared `CardsPage(folderId)` serves Notes, own Overview folders and Playbook folders, as on the web.
- New sheets: `OverviewAdd`, `FolderNew(section, parentId?)`, `FolderEdit(id)`, `FolderMenu(id)`, `CardEdit(id)`.
- `Player` is a full-screen layer above the stack, not a new level.

**Tech Stack:** as in N0.

**Spec:**
- [DESIGN.md](../native/DESIGN.md) §1.3 and §1.7.
- Behaviour and copy: `src/screens/cards/*`, `src/screens/player/Player.tsx`, `src/ui/GlassFolder.tsx`, `src/ui/frost.ts`.
- TECH-DESIGN §8.3 (without the "Before you start" pins, which are cut).

## Global Constraints

- Everything in N0's Global Constraints applies.
- **Built-in folders:** Priorities and Notes can't be deleted or renamed.
- **Folders inside folders:**
  - They nest at any depth, and each folder page is pushed as `Page.Folder(id)` on top of the last.
  - Deleting a folder takes its whole tree (folders and cards), with Undo "Folder deleted".
  - Deleting a folder that has cards asks first (copy from `FolderSheet.tsx`).
- **Cards page:** "Write a new card…" / "Write a note…" sits on top (280).
  - Tap a card to edit or delete it (Undo "Card deleted").
  - A folder that holds only folders hides the card box.
- **Priorities:**
  - frosted rows over each area's glow; #1 is big
  - tap a row to remove it
  - "move up"
  - add from the areas that are not ranked yet
  - Each line is ≤ 100.
- **Play cards:**
  - the folder's cards and its sub-folders' cards, depth first, fixed when it opens
  - Next or a swipe left moves on; a swipe right goes back; Close or back ends it
- **Daily plan:** `planDays(state, today, 7)` runs in `onDayCheck` (N0). Home shows `todaysCards(today)[0]`.
- **Frost speed rule:** the folder's frost is a blur of its own papers only (`Frost` from the spike), never of the page.

## Review Focus

1. **Deleting a folder 3 levels deep while its child page is open below.** The open pages for the deleted tree pop, and Undo brings back the folder, its sub-folders and its cards in their order. Test in Task 3: `delete deep folder pops and undo restores tree`.
2. **Play cards on a folder with no cards in its tree.** Play is hidden in the menu (`treeCards` empty). Test in Task 4: `no cards no play`.
3. **A card in today's plan gets deleted.** The Home card moves to the next planned card or "Add your first card"; the plan is not re-rolled. Test in Task 5: `deleted planned card dropped`.
4. **Ranking every area.** The add list is empty and the add button is hidden. Test in Task 2: `all areas ranked hides add`.
5. **A long note (280 graphemes, several lines).** Lists show only the main line, ellipsised, and the edit sheet shows all of it. Test in Task 3: `long note shows main line`.

---

### Task 1: Overview section and Add

**Files:**
- Create: `screens/cards/OverviewSection.kt`, `screens/cards/FolderTile.kt`
- Test: `OverviewSectionTest.kt`

**Interfaces:**
- `@Composable fun OverviewSection(store, nav)`
  - It shows the Priorities folder, the Notes folder and own folders (`topFolders(s, overview)`), each a `GlassFolder`.
  - Priorities opens `Page.Priorities`; Notes opens `Page.Notes`; the others open `Page.Folder(id)`.
- `FolderTile(folder, count, onOpen, onMenu)`: a long press calls `onMenu`.
- `Sheet.OverviewAdd`:
  - It offers "A folder or a note".
  - New folder opens `FolderNew(overview, null)`.
  - New note writes into Notes, with the toast "Note saved".
- [ ] **Step 1: Tests.**
  - `shows priorities notes and own folders`
  - `add note goes into notes`
  - `long press opens folder menu`
- [ ] **Steps 2–5:** fail → implement → pass → commit. `feat(native): overview section`

### Task 2: Priorities page

**Files:**
- Create: `screens/cards/PrioritiesPage.kt`
- Test: `PrioritiesPageTest.kt`

**Interfaces:**
- `@Composable fun PrioritiesPage(store, nav)`
  - Rows are drawn with `Frost` over the area's colour pool. Each row is cached; only the list order animates (`animateItem`).
- [ ] **Step 1: Tests.**
  - `move up swaps ranks`
  - `remove with undo`
  - `add from remaining areas`
  - Review Focus: `all areas ranked hides add`
- [ ] **Steps 2–5:** fail → implement → pass → commit. `feat(native): priorities page`

### Task 3: Cards page, folder sheets, nested folders

**Files:**
- Create: `screens/cards/CardsPage.kt`, `screens/cards/CardSheet.kt`, `screens/cards/FolderSheet.kt`
- Test: `CardsPageTest.kt`, `NestedFoldersTest.kt` (port of `src/screens/cards/Nested.test.tsx`)

**Interfaces:**
- `@Composable fun CardsPage(store, nav, folderId)`
  - The sub-folders are shown first as `FolderTile`s, then the card box, then the cards.
  - `Page.Notes` renders `CardsPage(notesFolderId)`.
- `Sheet.CardEdit(id)`: the text (280), Save and Delete.
- `Sheet.FolderNew(section, parentId?)`: name and colour. Toast: "Folder added".
- `Sheet.FolderEdit(id)`: rename, recolour, delete.
- When a delete removes routes that are open, `Nav.popWhile { it is Page.Folder && it.id in removedIds }`.
- [ ] **Step 1: Tests.**
  - `add card on top`
  - `edit card`
  - `delete card undo`
  - `folder with only folders hides card box`
  - the port of the web nested cases
  - Review Focus: `delete deep folder pops and undo restores tree`, `long note shows main line`
- [ ] **Steps 2–5:** fail → implement → pass → commit. `feat(native): cards page and nested folders`

### Task 4: Folder menu and Play cards

**Files:**
- Create: `screens/cards/FolderMenuSheet.kt`, `screens/player/Player.kt`
- Modify: `app/UiState.kt` (adds `player`), `nav/Nav.kt` (back closes the player first)
- Test: `PlayerTest.kt`

**Interfaces:**
- `Sheet.FolderMenu(id)`: "New folder inside", "Play cards" (only if `treeCards` isn't empty) and "Edit".
- `UiState.player: List<String>?` (card ids).
  - `Player` draws full screen above the stack.
  - Back sets it to null first, before the sheet and stack rules.
- [ ] **Step 1: Tests.**
  - `play order is depth first`
  - `swipe left next right back`
  - `back closes player`
  - Review Focus: `no cards no play`
- [ ] **Steps 2–5:** fail → implement → pass → commit. `feat(native): folder menu and play cards`

### Task 5: Playbook section and today's card on Home

**Files:**
- Create: `screens/cards/PlaybookSection.kt`
- Modify: `screens/home/HomeCards.kt` (the Playbook card taps through to Playbook)
- Test: `PlaybookTest.kt`

**Interfaces:**
- `@Composable fun PlaybookSection(store, nav)`: the folders from `topFolders(s, playbook)` plus "New folder".
- [ ] **Step 1: Tests.**
  - `seed playbook folders shown`
  - `home shows today's planned card`
  - Review Focus: `deleted planned card dropped`
- [ ] **Steps 2–4:** fail → implement → pass.
- [ ] **Step 5 (phone):**
  - Probe Overview, Playbook, folder, nested folder and Player open/close.
  - Playbook opens must stay ≤ the spike's 78–111 ms lost.
  - Record in `docs/perf/m13.md`.
- [ ] **Step 6:** Commit. `feat(native): playbook section and today's card (N3 done)`
- [ ] **Step 7:** Send Yash the APK: "Overview and Playbook work. Try nested folders and Play cards."
