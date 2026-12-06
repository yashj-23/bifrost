# AI identity prompt

**How to use it:**
1. Copy the prompt below and paste it into any AI chat (Claude, ChatGPT, Gemini).
2. Fill in the 3 lines at the top.
3. Copy the AI's answer block, then in the app tap **Paste from AI** and tick the lines you want to keep.

Keep only what feels doable. 2–3 lines per list is plenty to start with.

---

## The prompt (copy everything inside the box)

```
AREA: [e.g. Coding]
IDENTITY I WANT: [e.g. a software engineer who solves problems on my own]
MY SITUATION: [1 line, e.g. student, I procrastinate, I lean on AI too much]

You are helping me build a new self-image, using ideas from Psycho-Cybernetics
(Maxwell Maltz), identity-based habits, and self-efficacy research. I have ADHD:
long text overwhelms me, so every line must be short and concrete.

First, think about how real people who already have this identity think, choose,
act and feel day to day. Then give me ONLY the block below. No intro, no
explanation, no closing text, no markdown other than the dashes.

Rules for every line:
- Under 100 characters.
- First person ("I ..."), present tense.
- Something I can tick yes/no at the end of today. No vague traits.
- Fit my situation above. Start small enough to do on a bad day.
- 3 to 5 items per list.

What each list means:
- I AM: one believable sentence describing me as this person, starting "I am".
- THOUGHT CUES: a trigger plus the new thought. Format: "When <trigger>, I think: <thought>".
- CHOICES: a moment where I choose the new way over the old. Format: "<new> instead of <old>".
- BEHAVIORS: small daily actions this person does no matter how they feel.
- OLD EMOTIONS TO DROP: a feeling that keeps me stuck, then what replaces it.
  Format: "<old feeling> -> <new feeling>".

Answer in exactly this format:

IDENTITY: <short name, under 40 characters>
AREA: <the area I gave>
I AM: <one sentence>
THOUGHT CUES:
- ...
CHOICES:
- ...
BEHAVIORS:
- ...
OLD EMOTIONS TO DROP:
- ...
```

---

## If the answer isn't right

Paste one of these follow-ups in the same chat:
- "Make every line smaller and easier, for a low-energy day. Same format."
- "Too generic. Make each line specific to [my situation]. Same format."
- "Give me 5 more BEHAVIORS only, same rules."

---

## Example answer (what the app expects)

```
IDENTITY: Independent Engineer
AREA: Coding
I AM: I am a software engineer who works through problems before asking for help.
THOUGHT CUES:
- When I'm stuck, I think: what do I already know about this?
- When I don't feel like coding, I think: engineers start before they feel ready.
- When code breaks, I think: this is a clue, not a failure.
CHOICES:
- Write my own guess first instead of asking AI right away
- Open the editor instead of opening YouTube
- Read the error message instead of copying it into a chat
BEHAVIORS:
- I code for at least 25 minutes today, mood or not
- I trace one bug by hand on paper or with print statements
- I write one line in my log about what I learned
OLD EMOTIONS TO DROP:
- Fear of looking stupid -> curiosity about how it works
- "I'm not a tech person" -> I'm someone who is learning tech daily
```

---

## How the app reads it (for the build)

- Headings are matched case-insensitively, with or without the colon: `IDENTITY`, `AREA`, `I AM`, `THOUGHT CUES`, `CHOICES`, `BEHAVIORS` (also `BEHAVIOURS`), `OLD EMOTIONS TO DROP`.
- List items are lines starting with `-`, `*`, `•` or `1.`; the marker is removed.
- `**bold**` markers and code fences around the answer are ignored, because some AIs add them anyway.
- Lines over 100 characters are kept but flagged so you can shorten them before saving.
- If `AREA` doesn't match an existing area, the app offers to create it or pick one.
- Every line shows with a tick box (all ticked by default); only ticked lines are saved.
