// Theme survey, Round 1: 8 directions for "Becoming", each drawn as two real phone screens (Today + Identity/streak).
// Run from design/:  node survey/round1.js [png-dir]  → survey/round1.html + ../deliverables/Becoming-theme-round1.pdf
const fs = require('fs');
const path = require('path');
const { chromium } = require('playwright');

const EXE = path.join(process.env.HOME, 'Library/Caches/ms-playwright/chromium_headless_shell-1254/chrome-headless-shell-mac-arm64/chrome-headless-shell');

// ---------- real app content ----------
const AREAS = [
  { id: 'study', name: 'Study', hi: 'पढ़ाई', emoji: '📚', next: 'Open Ch. 1, solve Q1', prog: '1 / 3' },
  { id: 'coding', name: 'Coding', hi: 'कोडिंग', emoji: '💻', next: 'Fix the login bug', prog: '0 / 2' },
  { id: 'gym', name: 'Gym', hi: 'जिम', emoji: '🏋️', next: 'Leg day: 4×10 squats', prog: '0 / 1' },
  { id: 'friends', name: 'Friends', hi: 'दोस्त', emoji: '🤝', next: 'Call Rahul at 7 pm', prog: '0 / 1' },
];
const ROUTINES = [['Study 1 h', 1], ['Code 1 h', 0], ['Gym 2 h', 0]];
const CHECKS = [['Thought', "Asked: what do I know so far?", 1], ['Choice', 'Wrote my guess before AI', 1], ['Behavior', 'Coded 25 min, mood or not', 0], ['Feeling', 'Curious, not scared', 0]];
// last 35 days, oldest first; 0 = slipped, 1–3 = how many ticks (shade). Last 12 = current streak, last one = today.
const LEVELS = [2, 3, 1, 0, 2, 3, 3, 2, 0, 1, 2, 3, 3, 3, 1, 2, 0, 2, 3, 2, 1, 0, 0, 3, 2, 3, 3, 1, 2, 3, 3, 2, 3, 3, 2];
const WD = ['M', 'T', 'W', 'T', 'F', 'S', 'S'];

const MENU = '<svg class="menu" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.2" stroke-linecap="round"><path d="M4 7h16M4 12h16M4 17h10"/></svg>';

// ---------- the 8 directions ----------
const DIRS = [
{
  code: 'A', name: 'Soft pastel cards', star: true,
  feel: 'Light and friendly. Every area has its own soft pastel colour, a blush-pink top bar, chunky rounded font, pill buttons.',
  good: 'Closest to what you loved in Trippyyy (light, pastel, rounded, Baloo 2). Calm but still cheerful.', watch: 'Pastels can look childish if overused; one strong pink keeps buttons clear.',
  fonts: 'Baloo 2 (headings) · Nunito (text)',
  palette: [['#E8578A', 'Button pink'], ['#FFDCE8', 'Blush bar'], ['#DCEBFF', 'Study sky'], ['#E7E0FF', 'Coding lilac'], ['#FFE2D4', 'Gym peach'], ['#3DBE6A', 'Streak green']],
  pins: ['pastel to do app ui', 'soft habit tracker app', 'rounded pastel mobile cards'],
  ac: { study: '#DCEBFF', coding: '#E7E0FF', gym: '#FFE2D4', friends: '#FFF0C2' },
  css: `
--bg:#FFF9FB;--surface:#fff;--ink:#2B2340;--muted:#7A7091;--line:#F0E4EC;--accent:#E8578A;--on-accent:#fff;--display:'Baloo 2';--body:'Nunito';--r:18px;--r-sm:14px;--shadow:0 2px 10px -4px rgba(120,60,100,.2);--l0:#EEE6EC;--l1:#CDEFD6;--l2:#8FDBA4;--l3:#3DBE6A;--top-bg:#FFDCE8;--top-ink:#2B2340;--chip:#fff;--chip-ink:#B0306A;--hot:#F27A2A;
& .area{background:color-mix(in srgb,var(--ac) 55%,#fff)}& .ic{background:#fff}
& .idl{background:#FFF0F5;border:1.5px dashed #F4B6CD;box-shadow:none}& .app{font-weight:800}
& .ihead b{font-weight:800}& .d{border-radius:8px}`,
},
{
  code: 'B', name: 'Calm minimal',
  feel: 'Quiet and airy. White space, thin lines, one sage-green accent. Areas are marked by a small coloured dot only.',
  good: 'The calmest screen to open on a stressed day. Nothing pulls your eyes. Ages well.', watch: 'Can feel plain; ticking things gives less of a "reward" feeling.',
  fonts: 'Manrope (everything)',
  palette: [['#FFFFFF', 'White'], ['#F1F4F2', 'Mist'], ['#1D2521', 'Ink'], ['#3F7A5E', 'Sage'], ['#8DBFA3', 'Soft sage'], ['#C9772B', 'Streak amber']],
  pins: ['minimal habit tracker app', 'calm productivity app ui', 'minimal white mobile app'],
  ac: { study: '#6C8EBF', coding: '#8A79C9', gym: '#D08A5B', friends: '#C9A93B' },
  css: `
--bg:#FFFFFF;--surface:#fff;--ink:#1D2521;--muted:#77817C;--line:#E8ECEA;--accent:#3F7A5E;--on-accent:#fff;--display:'Manrope';--body:'Manrope';--r:14px;--r-sm:12px;--shadow:none;--l0:#EEF1EF;--l1:#CFE3D7;--l2:#8DBFA3;--l3:#3F7A5E;--top-bg:#fff;--top-ink:#1D2521;--chip:#F1F4F2;--chip-ink:#3F7A5E;--hot:#C9772B;
& .area,.idl,.st,.chk{border:1px solid #E8ECEA}& .ic{width:10px;height:10px;border-radius:50%;background:var(--ac);font-size:0;margin:0 4px}
& .ab b{font-weight:600}& .app{font-weight:300;letter-spacing:-.02em}& .ihead b{font-weight:300;font-size:23px;letter-spacing:-.02em}
& .fab{box-shadow:none}& .d{border-radius:50%}& .achip{background:#F1F4F2}`,
},
{
  code: 'C', name: 'Desi painted boards',
  feel: 'Truck-art energy: each area is a hand-painted board with dots and painted Hindi lettering, bunting under a black top bar.',
  good: 'Most fun and most desi; brings back the painted boards you loved. Nobody else has a habit app like this.', watch: 'Loud. In a focus app it may pull attention; could be too much on an overwhelming day.',
  fonts: 'Baloo 2 · Yatra One (painted Hindi)',
  palette: [['#E83F6F', 'Truck pink'], ['#FFC914', 'Marigold'], ['#2E933C', 'Parrot green'], ['#2364AA', 'Lorry blue'], ['#F08A24', 'Saffron'], ['#FFF8E7', 'Chalk']],
  pins: ['indian truck art', 'truck art pattern border', 'desi painted lettering'],
  ac: { study: '#2364AA', coding: '#E83F6F', gym: '#2E933C', friends: '#F08A24' },
  css: `
--bg:#FFF8E7;--surface:#fff;--ink:#1A1A1A;--muted:#5A5245;--line:#1A1A1A;--accent:#E83F6F;--on-accent:#fff;--display:'Baloo 2';--body:'Baloo 2';--r:14px;--r-sm:12px;--shadow:3px 3px 0 #1A1A1A;--l0:#F1E6CC;--l1:#BFE3B4;--l2:#5FC06A;--l3:#2E933C;--top-bg:#1A1A1A;--top-ink:#FFC914;--chip:#FFC914;--chip-ink:#1A1A1A;--hot:#E83F6F;
& .bunt{display:block;height:12px;background:linear-gradient(135deg,#E83F6F 25%,transparent 25%) -6px 0/12px 12px,linear-gradient(225deg,#2E933C 25%,transparent 25%) -6px 0/12px 12px,#FFC914}
& .area{background-color:var(--ac);color:#fff;border:2px solid #1A1A1A;background-image:radial-gradient(rgba(255,255,255,.2) 2px,transparent 2.5px);background-size:14px 14px}
& .area .nx{color:#fff}& .area .nx i{color:#FFC914}& .ic{background:#FFC914;border:2px solid #1A1A1A}
& .hi{display:inline;font:400 14px 'Yatra One';color:#FFC914;margin-left:6px;text-shadow:1px 1px 0 #1A1A1A}& .ab b{text-shadow:1.5px 1.5px 0 #1A1A1A}
& .prog{border:2px solid #1A1A1A}& .idl,.st,.chk{border:2px solid #1A1A1A}& .rt{border:2px solid #1A1A1A}
& .app{font-weight:800}& .achip{color:#fff;border:2px solid #1A1A1A}& .d{border-radius:5px;border:1.5px solid #1A1A1A}& .fab{border:2.5px solid #1A1A1A;box-shadow:3px 3px 0 #1A1A1A}`,
},
{
  code: 'D', name: 'Stamp card',
  feel: 'Like a loyalty card: every good day earns a rubber stamp. Areas are tickets with a perforated stub; progress is a tilted stamp.',
  good: 'Ticking feels like collecting stamps; a full row looks satisfying. Uses the stamps and tickets you liked.', watch: 'Cream paper colours can feel a bit old-fashioned; tall poster font is loud at big sizes.',
  fonts: 'Anton (headings) · IBM Plex Sans · IBM Plex Mono',
  palette: [['#F6F2EA', 'Card cream'], ['#FFFDF8', 'Ticket white'], ['#22304A', 'Ink navy'], ['#2F7A4B', 'Stamp green'], ['#C2362F', 'Stamp red'], ['#DCD3C2', 'Pencil line']],
  pins: ['rubber stamp loyalty card', 'vintage ticket design ui', 'stamp collection habit tracker'],
  ac: { study: '#DCEBF5', coding: '#E9E1F5', gym: '#F8E0D2', friends: '#F6EBC4' },
  css: `
--bg:#F6F2EA;--surface:#FFFDF8;--ink:#22304A;--muted:#6A6F7C;--line:#DCD3C2;--accent:#C2362F;--on-accent:#fff;--display:'Anton';--body:'IBM Plex Sans';--r:8px;--r-sm:6px;--shadow:0 1px 0 #DCD3C2;--l0:transparent;--l1:transparent;--l2:transparent;--l3:transparent;--top-bg:#F6F2EA;--top-ink:#22304A;--chip:transparent;--chip-ink:#2F7A4B;--hot:#C2362F;
& .app{font:400 18px Anton;letter-spacing:.06em;text-transform:uppercase}& .ihead b{font:400 22px Anton;text-transform:uppercase;letter-spacing:.02em}
& .area{padding:0;gap:0;overflow:hidden;border:1px solid #DCD3C2}& .ic{align-self:stretch;height:auto;width:50px;border-radius:0;border-right:2px dashed #C9BFAC;margin-right:10px}
& .ab{padding:9px 0}& .ab b{font:400 17px Anton;text-transform:uppercase;letter-spacing:.03em}
& .prog{margin-right:10px;border:1.5px solid #2F7A4B;transform:rotate(-5deg);border-radius:4px;font-family:'IBM Plex Mono'}
& .lbl{font-family:'IBM Plex Mono'}& .st b{font:400 22px Anton}& .st,.chk,.idl{border:1px solid #DCD3C2}
& .d{border-radius:50%;border:1.5px dashed #C9BFAC}& .d.l1{border:2px solid rgba(47,122,75,.45)}
& .d.l2{border:2px solid #2F7A4B;background:radial-gradient(circle,#2F7A4B 28%,transparent 31%)}& .d.l3{border:2.5px solid #2F7A4B;background:radial-gradient(circle,#2F7A4B 46%,transparent 49%);transform:rotate(-10deg)}
& .chk.on .bx{background:transparent;color:#C2362F;border:2px solid #C2362F;transform:rotate(-8deg)}& .rt.on{background:#2F7A4B;border-color:#2F7A4B}& .fab{border-radius:10px}`,
},
{
  code: 'E', name: 'Level up',
  feel: 'Becoming someone = levelling up a character. Next steps are quests, ticks give XP, each identity has a level bar. Bright but light, not pixel.',
  good: 'Most motivating for a reward-hungry ADHD brain; progress is always visible.', watch: 'Points can become the goal instead of the identity; needs to stay subtle.',
  fonts: 'Fredoka (headings) · Nunito (text)',
  palette: [['#6D4AFF', 'Hero purple'], ['#1E1B4B', 'Night ink'], ['#FFC93C', 'XP gold'], ['#FF8A00', 'Fire orange'], ['#22B866', 'Level green'], ['#F4F6FF', 'Sky white']],
  pins: ['gamified habit app ui', 'xp level progress bar design', 'rpg quest list mobile'],
  ac: { study: '#DDE7FF', coding: '#EDE3FF', gym: '#FFE4D6', friends: '#FFF2C6' },
  nextWord: 'QUEST', prog: a => '+' + (a.id === 'study' ? 30 : 20),
  extraId: `<div class="xp"><span>Lv 4 · Independent Engineer</span><div class="bar"><i style="width:68%"></i></div><small>220 / 320 XP to Lv 5</small></div>`,
  css: `
--bg:#F4F6FF;--surface:#fff;--ink:#1E1B4B;--muted:#6B6B9A;--line:#E1E4F7;--accent:#6D4AFF;--on-accent:#fff;--display:'Fredoka';--body:'Nunito';--r:16px;--r-sm:12px;--shadow:0 3px 0 #DCDDF5;--l0:#E6E8F7;--l1:#C9F2D9;--l2:#7BDDA0;--l3:#22B866;--top-bg:#fff;--top-ink:#1E1B4B;--chip:#FFF1C9;--chip-ink:#A86B00;--hot:#FF8A00;
& .xp{display:block;margin:0 14px 8px;padding:8px 11px;background:#1E1B4B;color:#fff;border-radius:12px;font:600 11.5px Fredoka}
& .bar{height:8px;background:#3A3570;border-radius:99px;margin:5px 0 3px}& .bar i{display:block;height:100%;background:linear-gradient(90deg,#FFC93C,#FF8A00);border-radius:99px}& .xp small{font:500 9.5px Nunito;opacity:.8}
& .ic{background:var(--ac);box-shadow:inset 0 -3px 0 rgba(0,0,0,.08)}& .app,.ab b,.ihead b,.st b{font-weight:600}
& .fab{border-radius:16px;box-shadow:0 4px 0 #4A2FCC}& .iam{display:none}`,
},
{
  code: 'F', name: 'Growing garden',
  feel: 'Calm greens and sand. Your streak is a plant that grows a leaf every day you practice; days are little leaves.',
  good: 'Gentle and kind: a slipped day does not kill the plant. Very soothing to open.', watch: 'Soft greens everywhere can feel sleepy; less push for gym days.',
  fonts: 'Quicksand (everything)',
  palette: [['#F7F5EE', 'Sand'], ['#4C8C5A', 'Leaf green'], ['#9CCF86', 'New leaf'], ['#233127', 'Soil ink'], ['#D9822B', 'Sun orange'], ['#E9E6DA', 'Pebble']],
  pins: ['plant growth habit tracker', 'calm green app ui', 'cute minimal plant illustration'],
  ac: { study: '#DCE9F2', coding: '#E7E2F2', gym: '#F6E1D3', friends: '#F5EDC8' },
  extraId: `<div class="xp"><svg viewBox="0 0 60 44" width="54" height="40"><path d="M30 44V14" stroke="#4C8C5A" stroke-width="2.5" fill="none"/>${[0, 1, 2, 3, 4, 5].map(i => `<path d="M30 ${40 - i * 5} q${i % 2 ? 12 : -12} -6 ${i % 2 ? 16 : -16} -2 q${i % 2 ? -6 : 6} 6 ${i % 2 ? -16 : 16} 2z" fill="${i > 3 ? '#9CCF86' : '#4C8C5A'}"/>`).join('')}<circle cx="30" cy="12" r="4" fill="#D9822B"/></svg><div><b>Your plant is 12 days old</b><small>It grows a leaf every day you practice.</small></div></div>`,
  css: `
--bg:#F7F5EE;--surface:#fff;--ink:#233127;--muted:#6D7A70;--line:#E4E2D6;--accent:#4C8C5A;--on-accent:#fff;--display:'Quicksand';--body:'Quicksand';--r:20px;--r-sm:16px;--shadow:0 2px 8px -4px rgba(40,60,40,.22);--l0:#E9E6DA;--l1:#D4EBC6;--l2:#9CCF86;--l3:#4C8C5A;--top-bg:#F7F5EE;--top-ink:#233127;--chip:#EEF5E6;--chip-ink:#4C8C5A;--hot:#D9822B;
& .xp{display:flex;gap:10px;align-items:center;margin:0 14px 8px;padding:6px 12px;background:#EEF5E6;border-radius:16px}& .xp b{display:block;font:700 12.5px Quicksand}& .xp small{font:500 10px Quicksand;color:#6D7A70}
& .d{border-radius:0 70% 0 70%}& .app,.ab b,.ihead b{font-weight:700}& .iam{display:none}& .ic{background:var(--ac)}`,
},
{
  code: 'G', name: 'Bold blocks',
  feel: 'Flat bright colour blocks with thick black outlines and solid shadows. Sunshine-yellow top bar. Every card feels like a solid button.',
  good: 'Very clear and confident; easy to read in sunlight; every tap feels solid.', watch: 'Thick outlines and hard shadows can feel harsh after a while.',
  fonts: 'Space Grotesk (everything)',
  palette: [['#FFE14D', 'Sun yellow'], ['#111111', 'Outline black'], ['#7CC4FF', 'Study blue'], ['#C3A6FF', 'Coding violet'], ['#FF9F7A', 'Gym coral'], ['#14B84F', 'Streak green']],
  pins: ['neo brutalism mobile app', 'bold flat color ui cards', 'brutalist habit tracker'],
  ac: { study: '#7CC4FF', coding: '#C3A6FF', gym: '#FF9F7A', friends: '#FFE14D' },
  css: `
--bg:#FFFDF5;--surface:#fff;--ink:#111;--muted:#444;--line:#111;--accent:#111;--on-accent:#FFE14D;--display:'Space Grotesk';--body:'Space Grotesk';--r:10px;--r-sm:8px;--shadow:3px 3px 0 #111;--l0:#EDEAE0;--l1:#B8F0C8;--l2:#5EE08A;--l3:#14B84F;--top-bg:#FFE14D;--top-ink:#111;--chip:#111;--chip-ink:#FFE14D;--hot:#FF4D2E;
& .area,.idl,.st,.chk{border:2.5px solid #111}& .area{background:var(--ac)}& .ic{background:#fff;border:2px solid #111}& .area .nx{color:#111}& .area .nx i{color:#111}
& .d{border:2px solid #111;border-radius:4px}& .top{border-bottom:2.5px solid #111}& .ab b,.app,.ihead b{font-weight:700}& .rt{border:2px solid #111}& .achip{border:2px solid #111}
& .fab{border-radius:12px;border:2.5px solid #111;box-shadow:3px 3px 0 #111;background:#FFE14D;color:#111}& .chk.on .bx{color:#FFE14D}`,
},
{
  code: 'H', name: 'Night focus (dark)',
  feel: 'Dark, quiet screens with one warm amber accent and glowing green streak dots. Shown so you can compare; you said no dark last time.',
  good: 'Easy on the eyes for the evening check-in in bed-time light.', watch: '"Dark screens" was on your NO list for Trippyyy; light mode would become the second look.',
  fonts: 'Inter (everything)',
  palette: [['#0F1218', 'Night'], ['#181D27', 'Card'], ['#E9EDF3', 'Moon text'], ['#F5B83D', 'Amber'], ['#46D17E', 'Glow green'], ['#8A93A3', 'Grey']],
  pins: ['dark mode habit tracker', 'dark minimal productivity app', 'amber accent dark ui'],
  ac: { study: '#23324D', coding: '#2E2847', gym: '#43291F', friends: '#423818' },
  css: `
--bg:#0F1218;--surface:#181D27;--ink:#E9EDF3;--muted:#8A93A3;--line:#262C38;--accent:#F5B83D;--on-accent:#111;--display:'Inter';--body:'Inter';--r:14px;--r-sm:12px;--shadow:none;--l0:#222835;--l1:#1F4A33;--l2:#2F8A55;--l3:#46D17E;--top-bg:#0F1218;--top-ink:#E9EDF3;--chip:#262C38;--chip-ink:#F5B83D;--hot:#F5B83D;
& .area,.st,.chk,.idl{border:1px solid #262C38}& .ic{background:var(--ac)}& .d.l3{box-shadow:0 0 8px rgba(70,209,126,.6)}& .app,.ab b,.ihead b{font-weight:700}& .achip{color:#E9EDF3}`,
},
];

// ---------- screens ----------
const top = () => `<div class="top">${MENU}<span class="app">Becoming</span><span class="date">Sun · 6 Dec</span></div><div class="bunt"></div>`;

const today = D => `<div class="scr">${top()}
  <div class="idl"><small>Today I am</small><p>A software engineer who solves problems on my own.</p></div>
  <div class="lbl">My areas</div>
  ${AREAS.map(a => `<div class="area" style="--ac:${D.ac[a.id]}"><span class="ic">${a.emoji}</span><div class="ab"><b>${a.name}<span class="hi">${a.hi}</span></b><div class="nx"><i>${D.nextWord || 'NEXT'}</i>${a.next}</div></div><span class="prog">${D.prog ? D.prog(a) : a.prog}</span></div>`).join('')}
  <div class="lbl">Every day</div>
  <div class="rts">${ROUTINES.map(([n, on]) => `<span class="rt${on ? ' on' : ''}">${on ? '✓ ' : ''}${n}</span>`).join('')}</div>
  <span class="fab">+</span>
</div>`;

const identity = D => `<div class="scr">${top()}
  <div class="ihead"><b>Independent Engineer</b><span class="achip" style="--ac:${D.ac.coding}">💻 Coding</span></div>
  ${D.extraId || ''}
  <div class="iam">I am a software engineer who works through problems before asking for help.</div>
  <div class="stats"><div class="st hot"><b>🔥 12</b><span>day streak</span></div><div class="st"><b>18</b><span>best streak</span></div><div class="st"><b>27/35</b><span>days practiced</span></div></div>
  <div class="lbl">Last 5 weeks · grey = slipped</div>
  <div class="dw">${WD.map(w => `<i>${w}</i>`).join('')}</div>
  <div class="dots">${LEVELS.map((l, i) => `<span class="d l${l}${i === LEVELS.length - 1 ? ' t' : ''}"></span>`).join('')}</div>
  <div class="lbl">Tonight's check-in</div>
  ${CHECKS.map(([k, t, on]) => `<div class="chk${on ? ' on' : ''}"><span class="bx">${on ? '✓' : ''}</span><em>${k}</em>${t}</div>`).join('')}
  <div class="emo">Drop: <b>fear of looking stupid</b> → curiosity</div>
</div>`;

const BASE = `
*{box-sizing:border-box;margin:0;padding:0}
@page{size:A4;margin:0}
html,body{background:#fff;-webkit-print-color-adjust:exact;print-color-adjust:exact}
body{font-family:'Nunito',sans-serif;color:#1E1B2E}
.page{width:210mm;height:297mm;padding:30px 34px 26px;break-after:page;position:relative;overflow:hidden}
.ph{display:flex;gap:16px;align-items:flex-start;margin-bottom:14px}
.code{flex:none;width:64px;height:64px;border-radius:18px;background:#2B2340;color:#FFDCE8;display:grid;place-items:center;font:800 40px 'Baloo 2'}
.ph h2{font:800 30px/1 'Baloo 2'}.ph h2 .star{font:700 12px Nunito;background:#FFE9A8;color:#7A5200;border-radius:99px;padding:3px 9px;vertical-align:middle;margin-left:8px}
.ph p{font-size:12.5px;line-height:1.45;color:#45405A;margin-top:6px;max-width:600px}
.gw{display:flex;gap:18px;margin-top:8px;font-size:11.5px;line-height:1.4}.gw div{flex:1}.gw b{font:800 9.5px Nunito;letter-spacing:.12em;display:block;margin-bottom:2px}.gw .g b{color:#21734A}.gw .w b{color:#A2312E}
.phones{display:flex;justify-content:center;gap:24px;zoom:1.1}
.ph-wrap{text-align:center}.ph-wrap>span{display:block;margin-top:7px;font:800 9.5px Nunito;letter-spacing:.14em;color:#6B6680}
.frame{width:316px;height:640px;border-radius:40px;background:#16181C;padding:8px;box-shadow:0 14px 30px -14px rgba(0,0,0,.45)}
.phone{width:300px;height:624px;border-radius:32px;overflow:hidden;position:relative;text-align:left}
.foot{position:absolute;left:34px;right:34px;bottom:24px;display:grid;grid-template-columns:1.35fr 1fr;gap:18px;font-size:10.5px;line-height:1.45}
.foot h4{font:800 9.5px Nunito;letter-spacing:.12em;color:#6B6680;margin-bottom:5px}
.sw{display:grid;grid-template-columns:repeat(6,minmax(0,1fr));gap:5px}.sw div{font-size:8px;line-height:1.2;color:#45405A}.sw i{display:block;height:26px;border-radius:6px;border:1px solid rgba(0,0,0,.12);margin-bottom:3px}
.pins span{display:inline-block;background:#F4F1F6;border-radius:99px;padding:2px 8px;margin:0 3px 3px 0;font-size:9.5px}
/* phone screen skeleton (directions restyle it through variables + scoped rules) */
.scr{position:relative;height:100%;overflow:hidden;background:var(--bg);color:var(--ink);font:13px/1.35 var(--body),sans-serif}
.top{display:flex;align-items:center;gap:10px;padding:12px 14px;background:var(--top-bg);color:var(--top-ink);border-bottom:1px solid var(--line)}
.menu{width:22px;height:22px;flex:none}.app{font:700 18px/1 var(--display);flex:1}.date{font-size:11px;opacity:.75}
.bunt{display:none}
.idl{margin:12px 14px 2px;padding:9px 12px;border-radius:var(--r);background:var(--surface);box-shadow:var(--shadow)}
.idl small{display:block;font:800 9px var(--body);letter-spacing:.12em;color:var(--muted);text-transform:uppercase;margin-bottom:2px}.idl p{font:600 13.5px/1.3 var(--display)}
.lbl{padding:10px 16px 6px;font:800 9.5px var(--body);letter-spacing:.12em;text-transform:uppercase;color:var(--muted)}
.area{display:flex;gap:10px;align-items:center;margin:0 14px 8px;padding:9px 11px;border-radius:var(--r);background:var(--surface);box-shadow:var(--shadow)}
.ic{flex:none;width:38px;height:38px;border-radius:12px;display:grid;place-items:center;font-size:19px;background:var(--ac)}
.ab{flex:1;min-width:0}.ab b{display:block;font:700 16px/1.15 var(--display)}.hi{display:none}
.nx{font-size:11.5px;color:var(--muted);margin-top:2px;white-space:nowrap;overflow:hidden;text-overflow:ellipsis}.nx i{font-style:normal;font-weight:800;color:var(--accent);margin-right:5px;font-size:9px;letter-spacing:.1em}
.prog{flex:none;font:800 10px var(--body);padding:3px 8px;border-radius:99px;background:var(--chip);color:var(--chip-ink)}
.rts{display:flex;gap:6px;padding:0 14px;flex-wrap:wrap}.rt{font-size:11px;font-weight:700;padding:5px 11px;border-radius:99px;border:1px solid var(--line);background:var(--surface)}
.rt.on{background:var(--accent);color:var(--on-accent);border-color:var(--accent)}
.fab{position:absolute;right:16px;bottom:16px;width:50px;height:50px;border-radius:50%;background:var(--accent);color:var(--on-accent);display:grid;place-items:center;font:400 30px/1 var(--body);box-shadow:0 8px 18px -6px rgba(0,0,0,.35);z-index:3}
.ihead{padding:12px 16px 6px;display:flex;align-items:center;gap:8px}.ihead b{font:700 21px/1.1 var(--display);flex:1}
.achip{flex:none;font-size:10.5px;font-weight:800;padding:3px 9px;border-radius:99px;background:var(--ac);color:var(--ink)}
.xp{display:none}
.iam{margin:2px 16px 8px;font-size:12px;line-height:1.4}
.stats{display:grid;grid-template-columns:repeat(3,minmax(0,1fr));gap:6px;padding:0 14px}
.st{background:var(--surface);border-radius:var(--r-sm);padding:7px 4px;text-align:center;box-shadow:var(--shadow)}.st b{display:block;font:700 19px/1.15 var(--display)}.st span{font-size:9.5px;color:var(--muted)}
.st.hot b{color:var(--hot)}
.dw,.dots{display:grid;grid-template-columns:repeat(7,minmax(0,1fr));gap:5px;padding:0 58px}
.dw{padding-bottom:4px}.dw i{font:800 8.5px var(--body);font-style:normal;color:var(--muted);text-align:center}
.d{aspect-ratio:1;border-radius:6px;background:var(--l0)}.d.l1{background:var(--l1)}.d.l2{background:var(--l2)}.d.l3{background:var(--l3)}.d.t{outline:2px solid var(--ink);outline-offset:1.5px}
.chk{display:flex;gap:9px;align-items:center;margin:0 14px 5px;padding:6px 10px;border-radius:var(--r-sm);background:var(--surface);box-shadow:var(--shadow);font-size:11.5px}
.bx{flex:none;width:18px;height:18px;border-radius:6px;border:2px solid var(--line);display:grid;place-items:center;font-size:11px;font-weight:800;color:var(--on-accent)}
.chk.on .bx{background:var(--accent);border-color:var(--accent)}
.chk em{flex:none;width:54px;font-style:normal;font-weight:800;font-size:8.5px;letter-spacing:.08em;color:var(--muted);text-transform:uppercase}
.emo{margin:7px 16px 0;font-size:11px;color:var(--muted)}.emo b{color:var(--ink)}
`;

const FONTS = ['Baloo+2:wght@500;600;700;800', 'Nunito:wght@400;500;600;700;800', 'Manrope:wght@300;400;600;700', 'Yatra+One', 'Anton',
  'IBM+Plex+Sans:wght@400;500;600;700', 'IBM+Plex+Mono:wght@400;600', 'Fredoka:wght@400;500;600;700', 'Quicksand:wght@500;600;700',
  'Space+Grotesk:wght@400;500;700', 'Inter:wght@400;500;600;700;800'];

// "--var:…" lines become variables on the screen; "& sel{…}" lines are scoped to the direction (every selector in the list).
const dirCss = D => D.css.replace(/}\s*&/g, '}\n&').split('\n').map(l => l.trim()).filter(Boolean).map(l => {
  if (!l.startsWith('&')) return `.d-${D.code} .scr{${l}}`;
  const i = l.indexOf('{');
  return l.slice(2, i).split(',').map(s => `.d-${D.code} ${s.trim()}`).join(',') + l.slice(i);
}).join('\n');

const dirPage = D => `<section class="page">
  <div class="ph"><div class="code">${D.code}</div><div><h2>${D.name}${D.star ? '<span class="star">★ suggested</span>' : ''}</h2><p>${D.feel}</p>
    <div class="gw"><div class="g"><b>GOOD</b>${D.good}</div><div class="w"><b>WATCH OUT</b>${D.watch}</div></div></div></div>
  <div class="phones d-${D.code}">
    <div class="ph-wrap"><div class="frame"><div class="phone">${today(D)}</div></div><span>TODAY</span></div>
    <div class="ph-wrap"><div class="frame"><div class="phone">${identity(D)}</div></div><span>IDENTITY + STREAK</span></div>
  </div>
  <div class="foot"><div><h4>COLOURS</h4><div class="sw">${D.palette.map(([c, n]) => `<div><i style="background:${c}"></i>${n}<br>${c}</div>`).join('')}</div></div>
    <div><h4>FONTS</h4><div>${D.fonts}</div><h4 style="margin-top:8px">PINTEREST SEARCHES</h4><div class="pins">${D.pins.map(p => `<span>${p}</span>`).join('')}</div></div></div>
</section>`;

const cover = `<section class="page cover">
  <div style="display:flex;align-items:center;gap:12px"><span style="background:#FFDCE8;border-radius:12px;padding:3px 12px;font:800 22px 'Baloo 2';color:#2B2340">Becoming</span><span style="font:800 11px Nunito;letter-spacing:.14em;color:#6B6680">THEME SURVEY · ROUND 1 OF 2</span></div>
  <h1 style="font:800 54px/0.98 'Baloo 2';margin:26px 0 12px">Pick the mood<br>for your new app</h1>
  <p style="font-size:14px;line-height:1.55;max-width:600px;color:#45405A">Eight different looks for the same app. Every page shows the <b>Today</b> screen and an <b>Identity + streak</b> screen with real content, drawn exactly as it could be built. This round only picks the overall <b>mood</b>. Details (exact colours, icons, menu, buttons, the app icon, sounds) come in Round 2, only inside the look you choose. I made 8 instead of 10 so the choice stays easy.</p>
  <div style="display:grid;grid-template-columns:1fr 1fr;gap:10px 22px;margin-top:26px">
    ${DIRS.map(D => `<div style="display:flex;gap:12px;align-items:center;padding:9px 0;border-top:1px solid #ECE6EE"><span class="code" style="width:40px;height:40px;font-size:24px;border-radius:12px">${D.code}</span><div style="flex:1"><b style="font:800 17px 'Baloo 2'">${D.name}${D.star ? ' ★' : ''}</b><div style="display:flex;height:10px;border-radius:3px;overflow:hidden;margin-top:5px;border:1px solid rgba(0,0,0,.1)">${D.palette.map(([c]) => `<i style="flex:1;background:${c}"></i>`).join('')}</div></div></div>`).join('')}
  </div>
  <div style="position:absolute;left:34px;right:34px;bottom:30px;background:#FFF3F7;border-radius:18px;padding:18px 20px;font-size:12.5px;line-height:1.55">
    <b style="font:800 18px 'Baloo 2'">How to answer</b><br>
    1. Flip through pages A to H. Go with your gut; 5 minutes is enough.<br>
    2. Reply with your <b>1 or 2 favourite letters</b>, e.g. <b>"A and D"</b>. Mixing is fine: <b>"A's colours with D's stamps"</b>.<br>
    3. Tell me anything you <b>hate</b>. It goes on the NO list (last page has a quick checklist).<br>
    4. Saw something on Pinterest you love? Send a screenshot and I'll match it.
  </div>
</section>`;

const NO = ['Too dark / dark screens', 'Too many colours', 'Handwritten fonts', 'Pixel / game look', 'Paper and texture effects', 'Blur / glass effects', 'Serif (magazine) fonts', 'Thick outlines / hard shadows', 'Too cute / childish', 'Too plain / boring', 'Points, XP and levels', 'Emoji icons'];
const answer = `<section class="page">
  <div class="ph"><div class="code">?</div><div><h2>Your answer</h2><p>Copy this into the chat and fill it in. Short answers are perfect.</p></div></div>
  <div style="background:#FFF3F7;border-radius:18px;padding:20px 22px;font:600 14px/2.1 Nunito">
    MY PICKS: ___ and ___<br>WHAT I LOVED IN THEM: ________________<br>MIX? (e.g. "A's colours + D's stamps"): ________________<br>NO LIST (numbers below + anything else): ________________
  </div>
  <h3 style="font:800 22px 'Baloo 2';margin:28px 0 10px">Quick NO checklist</h3>
  <div style="display:grid;grid-template-columns:1fr 1fr;gap:8px 24px;font-size:13.5px">${NO.map((n, i) => `<div style="padding:9px 0;border-top:1px solid #ECE6EE"><b style="margin-right:8px">${i + 1}</b>${n}</div>`).join('')}</div>
  <h3 style="font:800 22px 'Baloo 2';margin:28px 0 10px">What happens next</h3>
  <p style="font-size:13px;line-height:1.6;color:#45405A">Round 2 goes deep inside your look: exact colours, fonts, the menu (no bottom bar, like last time?), area cards, the streak dots, buttons, the app icon, empty screens, and how animations, sounds and vibration should feel. Then a preview app on your phone, then the real build. Everything you choose is saved in a style rulebook (STYLE-BIBLE.md), so it never has to be explained again.</p>
</section>`;

const html = `<!doctype html><html><head><meta charset="utf-8"><title>Becoming theme survey · Round 1</title>
<link rel="stylesheet" href="https://fonts.googleapis.com/css2?${FONTS.map(f => 'family=' + f).join('&')}&display=block">
<style>${BASE}\n${DIRS.map(dirCss).join('\n')}</style></head><body>${cover}${DIRS.map(dirPage).join('')}${answer}</body></html>`;

(async () => {
  fs.writeFileSync(path.join(__dirname, 'round1.html'), html);
  const browser = await chromium.launch({ executablePath: EXE });
  const page = await browser.newPage({ viewport: { width: 794, height: 1123 } });
  await page.goto('file://' + path.join(__dirname, 'round1.html'), { waitUntil: 'networkidle' });
  await page.evaluate(() => document.fonts.ready);
  // overflow check: screens or pages whose content spills
  const bad = await page.evaluate(() => {
    const out = [];
    document.querySelectorAll('.scr').forEach((s, i) => { const last = [...s.children].filter(c => getComputedStyle(c).position !== 'absolute').pop(); if (last && last.getBoundingClientRect().bottom > s.getBoundingClientRect().bottom + 1) out.push('screen ' + i + ' overflows'); });
    document.querySelectorAll('.page').forEach((p, i) => { if (p.scrollHeight > p.clientHeight + 1) out.push('page ' + i + ' overflows'); });
    document.querySelectorAll('.nx,.ab b').forEach(e => { if (e.scrollWidth > e.clientWidth + 1) out.push('clipped: ' + e.textContent.slice(0, 30)); });
    return out;
  });
  console.log(bad.length ? 'CHECK:\n' + bad.join('\n') : 'CHECK: no overflow');
  const out = path.resolve(__dirname, '../../deliverables/Becoming-theme-round1.pdf');
  await page.pdf({ path: out, format: 'A4', printBackground: true, preferCSSPageSize: true });
  if (process.argv[2]) {
    fs.mkdirSync(process.argv[2], { recursive: true });
    const n = await page.$$eval('.page', p => p.length);
    for (let i = 0; i < n; i++) await (await page.$$('.page'))[i].screenshot({ path: `${process.argv[2]}/p${String(i).padStart(2, '0')}.png` });
  }
  await browser.close();
  console.log('wrote', out, (fs.statSync(out).size / 1024 | 0) + ' KB');
})();
