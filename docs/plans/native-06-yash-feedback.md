# N6: Yash's feedback after N5 (2026-12-11)

PR #6 (N5) merged as 19604aa. "web" check passed; "android" was skipped.

1. **Folders look out of balance.** The taller frosted folder is square now, but the papers and photo circles behind
   it look small inside it, so the whole tile reads as lopsided. Make the folder a bit smaller and the papers/photos
   bigger, so the folder and what is inside it are in proportion and symmetric with each other.
2. **Folder close ring touches the folder.** The ring that plays round the folder on close now sits edge to edge on
   the folder. Leave a small, even gap between the ring and the folder.
3. **Home rows hide their edges.** On Home, the Identity row (the green, red, blue, yellow rings) and the To-do row
   (area boxes, e.g. the left edge of Study, the right edge of Friends) fade to black at the left and right edges, so
   the items there are half hidden. Remove that dark fade and show the "there is more" hint in a cleaner way.
   Cause: `FourRow` in `screens/home/HomeCards.kt` masks both edges when a row has more than 4 items.

## Yash's answer to the board (2026-12-11)
None of F1–F3 or E1–E3. Keep the folder's current look (papers, ball, corners, row spacing); just make the folder
smaller so the close ring has a gap like F3. Home rows: only remove the dark edges, nothing else.
