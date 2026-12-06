// Theme survey, Round 1b: 5 directions that differ in SCREEN STRUCTURE, not only colour.
// Run from design/:  node survey/round1b.js [png-dir]  → survey/round1b.html + ../deliverables/Becoming-theme-round1b.pdf
const fs = require('fs');
const path = require('path');
const { chromium } = require('playwright');
const EXE = path.join(process.env.HOME, 'Library/Caches/ms-playwright/chromium_headless_shell-1254/chrome-headless-shell-mac-arm64/chrome-headless-shell');

// ---------- real content ----------
const AREAS = [
  { id: 'study', name: 'Study', icon: 'book', next: 'Open Ch. 1, solve Q1', long: 'Open Chapter 1 and solve question 1', prog: '1 of 3', time: '7:00', dur: '1 h' },
  { id: 'coding', name: 'Coding', icon: 'code', next: 'Fix the login bug', long: 'Fix the login bug in the to-do app', prog: '0 of 2', time: '9:00', dur: '1 h' },
  { id: 'gym', name: 'Gym', icon: 'gym', next: 'Leg day: 4×10 squats', long: 'Leg day: 4 sets of 10 squats', prog: '0 of 1', time: '17:00', dur: '2 h' },
  { id: 'friends', name: 'Friends', icon: 'users', next: 'Call Rahul at 7 pm', long: 'Call Rahul at 7 pm', prog: '0 of 1', time: '19:00', dur: '30 min' },
];
const CHECKS = [['Thought', 'Asked: what do I know so far?', 1], ['Choice', 'Wrote my guess before AI', 1], ['Behavior', 'Coded 25 min, mood or not', 0], ['Feeling', 'Curious, not scared', 0]];
const LEVELS = [2, 3, 1, 0, 2, 3, 3, 2, 0, 1, 2, 3, 3, 3, 1, 2, 0, 2, 3, 2, 1, 0, 0, 3, 2, 3, 3, 1, 2, 3, 3, 2, 3, 3, 2];
const WD = ['M', 'T', 'W', 'T', 'F', 'S', 'S'];
const IAM = 'I am a software engineer who solves problems on my own.';

const P = {
  menu: '<path d="M4 7h16M4 12h16M4 17h10"/>',
  book: '<path d="M2 4h6a4 4 0 0 1 4 4v12a3 3 0 0 0-3-3H2z"/><path d="M22 4h-6a4 4 0 0 0-4 4v12a3 3 0 0 1 3-3h7z"/>',
  code: '<path d="m16 18 6-6-6-6"/><path d="m8 6-6 6 6 6"/>',
  gym: '<path d="M6 7v10M18 7v10M3 10v4M21 10v4M6 12h12"/>',
  users: '<circle cx="9" cy="8" r="3.5"/><path d="M2 20c1-4 4-6 7-6s6 2 7 6"/><path d="M16 4.6a3.5 3.5 0 0 1 0 6.8M18 14c2 .8 3.4 2.8 4 6"/>',
  flame: '<path d="M12 22c4 0 7-3 7-7 0-4-3-6-4-10-2 2-3 4-3 6-1-1-2-2-2-4-2 2-5 5-5 8 0 4 3 7 7 7z"/>',
  arrow: '<path d="M5 12h14M13 6l6 6-6 6"/>',
  check: '<path d="M5 12.5l4.5 4.5L19 7"/>',
  plus: '<path d="M12 5v14M5 12h14"/>',
  note: '<path d="M4 20h4L19 9l-4-4L4 16z"/>',
  moon: '<path d="M20 14.5A8 8 0 1 1 9.5 4a6.5 6.5 0 0 0 10.5 10.5z"/>',
};
const I = (n, c = '') => `<svg class="i ${c}" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round">${P[n]}</svg>`;
const bar = (right = 'Sunday, 6 Dec') => `<div class="bar">${I('menu')}<span class="dt">${right}</span></div>`;

// ---------- directions ----------
const DIRS = [];

// A — The Mirror: typography poster, identity is the hero, tasks are "votes".
DIRS.push({
  code: 'A', name: 'The Mirror',
  feel: 'Your identity sentence is the biggest thing on the screen, set like a poster. Tasks are "votes" for who you are becoming. One black bar at the bottom always holds your first move.',
  layout: 'Poster statement → today\'s votes → plain area rows (no cards) → fixed "first move" bar.',
  good: 'Most direct answer to "becoming someone": you read who you are before anything else. Very calm, very premium, almost no decoration.', watch: 'Relies on great typography; with very long identity lines the poster gets crowded (100-character limit helps).',
  fonts: 'Bricolage Grotesque (display) · Figtree (text)',
  palette: [['#F6F7F9', 'Paper white'], ['#121417', 'Ink'], ['#FF5A36', 'Signal coral'], ['#6B7280', 'Pencil'], ['#DDE1E6', 'Empty vote'], ['#E3E6EA', 'Hairline']],
  pins: ['typographic mobile app ui', 'swiss poster app design', 'minimal habit app bold type'],
  today: () => `<div class="scr">${bar()}
    <div class="mir"><h1>${IAM}</h1></div>
    <div class="votes"><div class="tally">${[1, 1, 1, 0, 0, 0, 0].map(v => `<span class="${v ? 'on' : ''}"></span>`).join('')}</div><p><b class="day">Day 12</b> · <b>3 of 7 votes</b> cast today</p></div>
    <ul class="rows">${AREAS.map((a, i) => `<li><span class="sq c-${a.id}"></span><div><b>${a.name}</b><span>${a.next}</span></div><em>${a.prog}</em></li>`).join('')}</ul>
    <div class="go"><span>First move</span><b>${AREAS[0].next}</b>${I('arrow', 'ar')}</div>
  </div>`,
  identity: () => `<div class="scr">${bar('Coding')}
    <div class="ih"><h2>Independent Engineer</h2></div>
    <div class="big"><b>12</b><div><span>days of becoming</span><small>Best 18 · 27 of last 35 days</small></div></div>
    <div class="wall">${LEVELS.map((l, i) => `<i class="l${l}${i === LEVELS.length - 1 ? ' t' : ''}"></i>`).join('')}</div>
    <p class="cap">Last 5 weeks</p>
    <ul class="ck">${CHECKS.map(([k, t, on]) => `<li class="${on ? 'on' : ''}"><span class="tg">${on ? I('check') : ''}</span><div><b>${k}</b><span>${t}</span></div></li>`).join('')}</ul>
    <p class="drop">Press and hold to confirm. Dropping: <b>fear of looking stupid</b></p>
  </div>`,
  css: `.d-A{
.scr{background:#F6F7F9;color:#121417;font-family:Figtree}
.c-study{background:#3D6BFF}.c-coding{background:#121417}.c-gym{background:#FF5A36}.c-friends{background:#F5B700}
.bar{display:flex;justify-content:space-between;align-items:center;padding:16px 20px 6px}.bar .i{width:22px;height:22px}.dt{font-size:12px;color:#6B7280;font-weight:600}
.mir{padding:22px 20px 0}.votes .day{font-size:15px;font-weight:600}.who{font-size:12px;font-weight:700;color:#FF5A36}
.mir h1{font:700 31px/1.04 'Bricolage Grotesque';letter-spacing:-.025em;margin-top:8px}
.votes{padding:18px 20px 6px}.tally{display:flex;gap:6px}.tally span{flex:1;height:7px;border-radius:4px;background:#DDE1E6}.tally .on{background:#121417}
.votes p{font-size:12px;color:#6B7280;margin-top:8px}.votes b{color:#121417}
.rows{list-style:none;margin:8px 20px 0}.rows li{display:flex;gap:12px;align-items:center;padding:11px 0;border-top:1px solid #E3E6EA}
.sq{flex:none;width:10px;height:10px;border-radius:3px}.rows div{flex:1;min-width:0}.rows b{display:block;font:600 15px/1.2 'Bricolage Grotesque'}.rows div span{font-size:12.5px;color:#6B7280}
.rows em{font-style:normal;font-size:11px;color:#6B7280;font-variant-numeric:tabular-nums}
.go{position:absolute;left:12px;right:12px;bottom:12px;background:#121417;color:#fff;border-radius:18px;padding:13px 18px}
.go span{display:block;font-size:10.5px;color:#FF8C6E;font-weight:700}.go b{font:600 16px 'Bricolage Grotesque'}.go .ar{position:absolute;right:16px;top:50%;margin-top:-11px;width:22px;height:22px;color:#FF5A36}
.ih{padding:6px 20px 0}.ih h2{font:700 25px/1.1 'Bricolage Grotesque';letter-spacing:-.02em}
.big{display:flex;align-items:flex-end;gap:12px;padding:6px 20px 4px}.big>b{font:800 92px/.82 'Bricolage Grotesque';letter-spacing:-.05em}
.big span{display:block;font-size:14px;font-weight:700}.big small{font-size:11.5px;color:#6B7280}
.wall{display:grid;grid-template-columns:repeat(35,minmax(0,1fr));gap:2px;height:28px;margin:16px 20px 0}.wall i{border-radius:2px;background:#121417}
.wall .l1,.wall .l2{background:#C3C8CF}.wall .l0{background:none;border-bottom:2px solid #C3C8CF}.wall .t{background:#FF5A36}
.cap{font-size:10.5px;color:#6B7280;margin:6px 20px 0}
.ck{list-style:none;margin:12px 20px 0}.ck li{display:flex;gap:12px;align-items:center;padding:9px 0;border-top:1px solid #E3E6EA}
.tg{flex:none;width:26px;height:26px;border-radius:50%;border:2px solid #C9CED5;display:grid;place-items:center}.tg .i{width:15px;height:15px}
.ck .on .tg{background:#121417;border-color:#121417;color:#fff}.ck b{display:block;font:600 13.5px 'Bricolage Grotesque'}.ck span{font-size:12px;color:#6B7280}
.drop{font-size:11px;color:#6B7280;margin:10px 20px 0}.drop b{color:#121417}
}`,
});

// B — Day River: Tiimo-style timeline of the day + Apple-style check-in rings.
DIRS.push({
  code: 'B', name: 'Day River',
  feel: 'Your day as a gentle river: Morning, Day, Evening chunks on a time line, each area a soft coloured block. The check-in is four rings, one per tick, like Apple Fitness.',
  layout: 'Week strip → Morning / Day / Evening timeline with a NOW line → rings + legend + month of mini-rings.',
  good: 'You see time pass, which helps ADHD time-blindness. Closing four rings each night is very satisfying.', watch: 'Needs a time for each area; if you don\'t plan by the clock, the timeline has gaps.',
  fonts: 'Onest (everything)',
  palette: [['#F3F6F8', 'Morning mist'], ['#1B2130', 'Night ink'], ['#C9DBFF', 'Study block'], ['#FFD8C8', 'Gym block'], ['#3B6CF6', 'Thought ring'], ['#10B981', 'Feeling ring']],
  pins: ['tiimo app ui', 'visual day planner timeline app', 'apple fitness rings ui'],
  today: () => `<div class="scr">
    <div class="hd">${I('menu')}<b>Sunday</b><span>6 Dec</span></div>
    <div class="wk">${WD.map((d, i) => `<span class="${i === 6 ? 'on' : ''}${i < 6 ? ' done' : ''}"><i>${d}</i>${i + 1 + (i < 6 ? 30 : 0) > 36 ? '' : [30, 1, 2, 3, 4, 5, 6][i]}</span>`).join('')}</div>
    <div class="sec">Morning</div>
    <div class="row"><time>7:00</time><div class="blk b-study tall"><small>Study · 1 h · 1 of 3</small><b>${AREAS[0].next}</b></div></div>
    <div class="now"><time>8:40</time><i></i></div>
    <div class="row"><time>9:00</time><div class="blk b-coding"><small>Coding · 1 h</small><b>${AREAS[1].next}</b></div></div>
    <div class="sec">Day</div>
    <div class="row"><time>17:00</time><div class="blk b-gym"><small>Gym · 2 h</small><b>${AREAS[2].next}</b></div></div>
    <div class="sec">Evening</div>
    <div class="row"><time>19:00</time><div class="blk b-friends"><small>Friends</small><b>${AREAS[3].next}</b></div></div>
    <div class="row"><time>21:30</time><div class="blk b-ci"><small>Check-in · 2 min</small><b>Close your rings as an engineer</b></div></div>
  </div>`,
  identity: () => {
    const R = [[66, '#3B6CF6', 1], [50, '#8B5CF6', 1], [34, '#F97316', .4], [18, '#10B981', 0]];
    const rings = `<svg viewBox="0 0 150 150" width="146" height="146">${R.map(([r, c, p]) => { const L = 2 * Math.PI * r; return `<circle cx="75" cy="75" r="${r}" fill="none" stroke="${c}" stroke-opacity=".18" stroke-width="12"/><circle cx="75" cy="75" r="${r}" fill="none" stroke="${c}" stroke-width="12" stroke-linecap="round" stroke-dasharray="${L * p} ${L}" transform="rotate(-90 75 75)"${p ? '' : ' opacity="0"'}/>`; }).join('')}</svg>`;
    return `<div class="scr">
    <div class="hd">${I('menu')}<b>Independent Engineer</b></div>
    <div class="rg">${rings}<div class="sk"><b>${I('flame')}12</b><span>day streak</span><span class="s3">Best 18 · 27 of 35</span></div></div>
    <ul class="lg">${CHECKS.map(([k, t, on], i) => `<li><i style="background:${R[i][1]}"></i><div><b>${k}</b><span>${t}</span></div><em>${on ? 'Done' : i === 2 ? '10 of 25 min' : 'Tonight'}</em></li>`).join('')}</ul>
    <div class="sec">Last 5 weeks</div>
    <div class="mo">${LEVELS.map((l, i) => `<span class="m${l}${i === LEVELS.length - 1 ? ' t' : ''}"></span>`).join('')}</div>
  </div>`;
  },
  css: `.d-B{
.scr{background:#F3F6F8;color:#1B2130;font-family:Onest}
.hd{display:flex;align-items:baseline;gap:10px;padding:16px 18px 8px}.hd .i{width:22px;height:22px;align-self:center;margin-right:4px}.hd b{font-size:22px;font-weight:700;letter-spacing:-.02em}.hd span{font-size:13px;color:#6B7385}
.wk{display:grid;grid-template-columns:repeat(7,minmax(0,1fr));gap:4px;padding:0 14px 6px}
.wk span{display:flex;flex-direction:column;align-items:center;gap:2px;padding:5px 0;border-radius:12px;font-size:13px;font-weight:700}.wk i{font-style:normal;font-size:9.5px;color:#6B7385;font-weight:600}
.wk .done{box-shadow:inset 0 -3px 0 #10B98155}.wk .on{background:#1B2130;color:#fff}.wk .on i{color:#AEB6C6}
.sec{font-size:11px;font-weight:700;color:#6B7385;padding:8px 18px 4px}
.row{display:flex;gap:8px;padding:0 14px 6px}.row time,.now time{flex:none;width:36px;font-size:10.5px;color:#6B7385;font-variant-numeric:tabular-nums;padding-top:9px}
.blk{flex:1;position:relative;border-radius:14px;padding:8px 12px 9px 12px;min-height:56px}.b-gym{min-height:96px}.blk .i{position:absolute;left:12px;top:11px;width:18px;height:18px}
.blk small{display:block;font-size:10.5px;font-weight:600}.blk b{font-size:13.5px;font-weight:600}
.b-study{background:#C9DBFF;color:#1F4BC2}.b-coding{background:#DCD2FF;color:#4C34B8}.b-gym{background:#FFD8C8;color:#B0441A}.b-friends{background:#FFE9A8;color:#856000}.b-ci{background:#fff;color:#1B2130;box-shadow:inset 0 0 0 1.5px #D4DAE2}
.blk b{color:#1B2130}
.now{display:flex;gap:8px;align-items:center;padding:0 14px 6px}.now time{padding:0;color:#E5484D;font-weight:700}.now i{flex:1;height:2px;background:#E5484D;border-radius:2px;position:relative}.now i::before{content:"";position:absolute;left:-4px;top:-3px;width:8px;height:8px;border-radius:50%;background:#E5484D}
.rg{display:flex;align-items:center;gap:14px;padding:6px 18px 4px}
.sk{display:grid;grid-template-columns:auto;row-gap:0}.sk b{display:flex;align-items:center;gap:3px;font-size:30px;font-weight:800;letter-spacing:-.03em;line-height:1}.sk b .i{width:22px;height:22px;color:#F97316}
.sk span{font-size:11px;color:#6B7385;margin-bottom:7px}.sk .s3{white-space:nowrap;font-size:13px;font-weight:500;color:#1B2130;margin:0}.sk b{font-size:44px}
.lg{list-style:none;margin:4px 14px 0;background:#fff;border-radius:16px;padding:2px 12px}.lg li{display:flex;gap:10px;align-items:center;padding:7px 0;border-top:1px solid #EDF0F4}.lg li:first-child{border:0}
.lg i{flex:none;width:10px;height:10px;border-radius:50%}.lg div{flex:1;min-width:0}.lg b{display:block;font-size:12.5px}.lg span{font-size:11.5px;color:#6B7385}.lg em{font-style:normal;font-size:10.5px;font-weight:700;color:#6B7385}
.mo{display:grid;grid-template-columns:repeat(7,minmax(0,1fr));gap:7px;padding:0 44px}
.mo span{aspect-ratio:1;border-radius:50%;background:conic-gradient(#10B981 var(--p),#DCE3EA 0);-webkit-mask:radial-gradient(circle,transparent 42%,#000 45%)}
.mo .m0{--p:0%;background:#DCE3EA;-webkit-mask:radial-gradient(circle,transparent 60%,#000 62%)}.mo .m1{--p:33%}.mo .m2{--p:66%}.mo .m3{--p:100%}.mo .t{outline:2px solid #1B2130;outline-offset:2px;border-radius:50%}
}`,
});

// C — One Card: only one big card on screen; a deck you work through.
DIRS.push({
  code: 'C', name: 'One Card',
  feel: 'Only ONE thing on screen: a big card in the area\'s colour with the next step written large. Swipe sideways for the next area. The check-in is a deck too: one question per card.',
  layout: 'Area switcher → one drenched card (next step + rule + Done) with the deck peeking behind → identity line.',
  good: 'The strongest anti-overwhelm layout: impossible to see too much. Tapping Done feels like clearing a card.', watch: 'You see less at a glance; the overview of all areas lives one tap away.',
  fonts: 'Gabarito (display) · Figtree (text)',
  palette: [['#EDEFF3', 'Table grey'], ['#15171C', 'Ink'], ['#2C5BFF', 'Study blue'], ['#0E8F7E', 'Coding teal'], ['#FF6B35', 'Gym orange'], ['#F2B705', 'Friends gold']],
  pins: ['card stack mobile ui', 'swipe cards productivity app', 'bold color card app design'],
  today: () => `<div class="scr">${bar('Today')}
    <div class="seg">${AREAS.map((a, i) => `<span class="${i === 0 ? 'on' : ''}"><i class="c-${a.id}"></i>${a.name}</span>`).join('')}</div>
    <div class="deck"><div class="back b2"></div><div class="back b1"></div>
      <div class="card k-study"><div class="top"><span>Next step</span><span>1 of 3 today</span></div>
        <h1>${AREAS[0].long}</h1>
        <div class="rule"><small>Before you start</small>Phone in the other room. Sit at the desk, not the bed.</div>
        <div class="btns"><span class="done">${I('check')}Done</span><span class="ghost">${I('note')}Note</span></div>
      </div></div>
    <div class="me">${I('flame')}<span>Day 12 as an <b>independent engineer</b></span></div>
  </div>`,
  identity: () => `<div class="scr">${bar('Check-in')}
    <div class="idh"><b>Independent Engineer</b><span>${I('flame')}12 days · best 18</span></div>
    <div class="dots4">${[1, 1, 0, 0].map((d, i) => `<i class="${d ? 'f' : ''}${i === 2 ? ' cur' : ''}"></i>`).join('')}</div>
    <div class="deck q"><div class="back b2"></div><div class="back b1"></div>
      <div class="card k-white"><div class="top"><span>Behavior</span><span>3 of 4</span></div>
        <h1>Did you code for 25 minutes today, mood or not?</h1>
        <div class="ans"><span class="y">Yes</span><span>Partly</span><span>Not today</span></div>
      </div></div>
    <div class="mini"><span>Last 5 weeks</span><div>${LEVELS.map((l, i) => `<i class="l${l}${i === LEVELS.length - 1 ? ' t' : ''}"></i>`).join('')}</div></div>
  </div>`,
  css: `.d-C{
.scr{background:#EDEFF3;color:#15171C;font-family:Figtree}
.c-study{background:#2C5BFF}.c-coding{background:#0E8F7E}.c-gym{background:#FF6B35}.c-friends{background:#F2B705}
.bar{display:flex;justify-content:space-between;align-items:center;padding:16px 18px 8px}.bar .i{width:22px;height:22px}.dt{font:700 15px Gabarito}
.seg{display:flex;gap:6px;padding:4px 14px 12px}.seg span{display:flex;align-items:center;gap:6px;padding:7px 10px;border-radius:12px;font-size:12px;font-weight:700;background:#fff;color:#4A505C}
.seg span i{width:7px;height:7px;border-radius:50%}.seg .on{background:#15171C;color:#fff}
.deck{position:relative;margin:0 14px;height:420px}.deck.q{height:330px}
.back{position:absolute;left:14px;right:14px;border-radius:26px}.b1{top:12px;bottom:-10px;background:#C9D3FF;left:8px;right:8px}.b2{top:24px;bottom:-20px;background:#DDE3FF}
.q .b1{background:#D9DCE3}.q .b2{background:#E4E6EB}
.card{position:absolute;inset:0;border-radius:26px;padding:20px;display:flex;flex-direction:column}
.k-study{background:#2C5BFF;color:#fff}.k-white{background:#fff;color:#15171C;box-shadow:0 10px 24px -14px rgba(20,25,40,.35)}
.top{display:flex;justify-content:space-between;font-size:12px;font-weight:700;opacity:.8}
.card h1{font:700 31px/1.05 Gabarito;letter-spacing:-.02em;margin-top:14px}
.rule{margin-top:auto;margin-bottom:0;font-size:13px;line-height:1.35;padding:12px 0 14px;border-top:1px solid rgba(255,255,255,.3)}.rule small{display:block;font-size:11px;font-weight:700;opacity:.75;margin-bottom:2px}
.btns{display:flex;gap:8px}.btns span{display:flex;align-items:center;justify-content:center;gap:6px;border-radius:16px;height:56px;font-weight:700;font-size:14px}.btns .i{width:17px;height:17px}
.done{flex:1;background:#fff;color:#2C5BFF}.ghost{flex:1;background:rgba(255,255,255,.16);color:#fff}
.me{position:absolute;left:14px;right:14px;bottom:16px;display:flex;gap:8px;align-items:center;font-size:12.5px;color:#4A505C;padding:12px 14px;background:#fff;border-radius:16px}.me .i{width:18px;height:18px;color:#FF6B35}.me b{color:#15171C}
.idh{padding:0 18px 4px}.idh b{display:block;font:700 22px Gabarito;letter-spacing:-.01em}.idh span{display:flex;gap:4px;align-items:center;font-size:12px;color:#4A505C;font-weight:600}.idh .i{width:15px;height:15px;color:#FF6B35}
.dots4{display:flex;gap:6px;padding:10px 18px 14px}.dots4 i{flex:1;height:5px;border-radius:3px;background:#D3D7DF}.dots4 .f{background:#15171C}.dots4 .cur{background:#2C5BFF}
.q h1{font-size:25px}.ans{margin-top:auto;display:flex;flex-direction:column;gap:8px}.ans span{border-radius:16px;padding:13px 16px;font-weight:700;font-size:14.5px;background:#F1F3F6}.ans .y{background:#15171C;color:#fff}
.mini{position:absolute;left:14px;right:14px;bottom:14px;background:#fff;border-radius:16px;padding:10px 12px}.mini span{font-size:11px;font-weight:700;color:#4A505C}
.mini{display:flex;align-items:center;gap:14px}.mini div{display:grid;grid-template-columns:repeat(7,10px);gap:5px}.mini i{width:10px;height:10px;border-radius:50%;background:#15171C}
.mini .l0{background:#DCDFE5}.mini .l1{opacity:.35}.mini .l2{opacity:.65}.mini .t{background:#2C5BFF;opacity:1}
}`,
});

// D — Bento + block print: desi warmth, refined. Mixed-size tiles, block-print stamps for good days.
const FLOWER = c => `url('data:image/svg+xml,${encodeURIComponent(`<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 24 24"><g fill="${c}">${[0, 45, 90, 135, 180, 225, 270, 315].map(r => `<ellipse cx="12" cy="5.2" rx="2.6" ry="4" transform="rotate(${r} 12 12)"/>`).join('')}</g><circle cx="12" cy="12" r="2.6" fill="#fff"/></svg>`).replace(/'/g, '%27')}')`;
DIRS.push({
  code: 'D', name: 'Bento + Block Print',
  feel: 'Desi warmth, made premium. Areas sit in a mixed-size tile grid (your first move gets the big tile). Good days are stamped with a hand-block-print flower, the way Jaipur fabric is printed.',
  layout: 'Identity banner → bento grid of areas (big tile = first move) → routine meters · identity: streak banner → stamped month → 2×2 check-in tiles.',
  good: 'Keeps the colourful Indian identity you loved, but calmer than truck art. Everything visible at once without a list.', watch: 'Most colourful option; on a stressed day the grid shows all four areas at once.',
  fonts: 'Baloo 2 (display + Hindi) · Hanken Grotesk (text)',
  palette: [['#FFFCF6', 'Chalk white'], ['#26306B', 'Indigo'], ['#F4A11A', 'Marigold'], ['#E04E7A', 'Rani pink'], ['#2D8A55', 'Leaf'], ['#DCE6FF', 'Sky']],
  pins: ['indian block print pattern', 'bento grid mobile app', 'jaipur block print color palette'],
  today: () => `<div class="scr">
    <div class="bar">${I('menu')}<span class="lg">Becoming</span><span class="dt">रवि · 6 Dec</span></div>
    <div class="ban"><small>Day 12</small><p>${IAM}</p></div>
    <div class="bento">
      <div class="t t-study"><small>First move · Study</small><b>${AREAS[0].long}</b><em>1 of 3</em></div>
      <div class="t t-coding"><small>Coding</small><b>${AREAS[1].next}</b></div>
      <div class="t t-gym"><small>Gym</small><b>${AREAS[2].next}</b></div>
      <div class="t t-friends"><small>Friends</small><b>${AREAS[3].next}</b></div>
    </div>
    <div class="rt"><span>Every day · 1 of 3 done</span><i><u class="on"></u><u class="half"></u><u></u></i><em><b>Study 1 h</b><b>Code 1 h</b><b>Gym 2 h</b></em></div>
  </div>`,
  identity: () => `<div class="scr">
    <div class="bar">${I('menu')}<span class="lg">Becoming</span><span class="dt">Coding</span></div>
    <div class="ban st"><div><b>12</b><span>din · days</span></div><p><small>Independent Engineer</small>Best 18 · 27 of last 35 days</p></div>
    <div class="cal">${WD.map(w => `<i>${w}</i>`).join('')}${LEVELS.map((l, i) => `<span class="f${l}${i === LEVELS.length - 1 ? ' t' : ''}"></span>`).join('')}</div>
    <div class="q4">${CHECKS.map(([k, t, on]) => `<div class="${on ? 'on' : ''}"><small>${on ? I('check') : ''}${k}</small><b>${t}</b></div>`).join('')}</div>
  </div>`,
  css: `.d-D{
.scr{background:#FFFCF6;color:#1F2340;font-family:'Hanken Grotesk'}
.bar{display:flex;align-items:center;gap:10px;padding:14px 16px 8px}.bar .i{width:22px;height:22px}.lg{flex:1;font:800 20px/1 'Baloo 2';color:#26306B}.dt{font:600 12px 'Baloo 2';color:#7A6F5C}
.ban{margin:2px 14px 10px;border-radius:22px;padding:14px 16px;color:#fff;background:linear-gradient(90deg,#26306B 58%,rgba(38,48,107,.55) 100%),${FLOWER('#F4A11A')} right -8px top -8px/30px 30px,#26306B}
.ban small{display:inline-block;font:800 12px 'Baloo 2';color:#26306B;background:#F4A11A;border-radius:8px;padding:1px 8px}.ban p{font:700 17px/1.2 'Baloo 2';margin-top:6px;max-width:92%}
.bento{display:grid;grid-template-columns:1.15fr 1fr;grid-template-rows:auto auto auto;gap:8px;padding:0 14px}
.t{position:relative;border-radius:20px;padding:14px 12px 12px}.t .i{width:19px;height:19px;display:block;margin-bottom:8px}.t small{display:block;font-size:10.5px;font-weight:700;opacity:.8}.t b{display:block;font:700 15px/1.15 'Baloo 2';margin-top:2px}
.t-study{grid-row:span 2;min-height:250px;background:#F4A11A;color:#2A1C00}.t-study b{font-size:25px;line-height:1.02}.t-study em{position:absolute;left:12px;bottom:12px;font-style:normal;font-size:11px;font-weight:800;background:#fff;border-radius:8px;padding:2px 8px}
.t-coding{background:#FFE0EA;color:#8E1F47}.t-gym{background:#DDF2E4;color:#1E5E3A}.t-friends{grid-column:span 2;background:#DCE6FF;color:#26306B;display:flex;align-items:center;gap:10px}.t-friends .i{margin:0}.t-friends small{margin:0}
.t-coding b,.t-gym b,.t-friends b{color:#1F2340}.t-friends b{margin:0 0 0 auto;font-size:14px}
.rt{padding:14px 16px 0}.rt span{font-size:11.5px;font-weight:700;color:#7A6F5C}.rt i{display:grid;grid-template-columns:1fr 1fr 2fr;gap:4px;margin-top:6px}.rt u{height:8px;border-radius:4px;background:#F2EADB}.rt u.on{background:#2D8A55}.rt u.half{background:linear-gradient(90deg,#2D8A55 35%,#F2EADB 0)}
.rt em{display:grid;grid-template-columns:1fr 1fr 2fr;gap:4px;font-style:normal;margin-top:4px}.rt em b{font-size:10.5px;font-weight:600;color:#7A6F5C}
.st{display:flex;gap:14px;align-items:center}.st b{display:block;font:800 52px/.9 'Baloo 2';color:#F4A11A}.st span{font:600 12px 'Baloo 2';color:#C9CEF0}.st p{font:600 12.5px 'Hanken Grotesk';margin:0;color:#C9CEF0}.st p small{display:block;font:800 17px 'Baloo 2';color:#fff;background:none;padding:0;border-radius:0}
.cal{display:grid;grid-template-columns:repeat(7,minmax(0,1fr));gap:6px;padding:4px 40px 0}.cal i{font-style:normal;text-align:center;font-size:9.5px;font-weight:700;color:#9C927F}
.cal span{aspect-ratio:1;border-radius:8px;background:#F2EADB}.cal .f1{background:${FLOWER('#F4A11A88')} center/86% no-repeat,#FFF3DC}.cal .f2{background:${FLOWER('#F4A11A')} center/86% no-repeat,#FFF3DC}.cal .f3{background:${FLOWER('#E04E7A')} center/86% no-repeat,#FFE7EE}
.cal .t{outline:2px solid #26306B;outline-offset:1.5px}
.q4{display:grid;grid-template-columns:1fr 1fr;gap:8px;padding:14px 14px 0}.q4 div{border-radius:18px;padding:10px 12px;background:#fff;box-shadow:inset 0 0 0 1.5px #EADFCB;min-height:74px}
.q4 small{display:flex;align-items:center;gap:4px;font:800 12px 'Baloo 2';color:#7A6F5C}.q4 small .i{width:14px;height:14px}.q4 b{display:block;font-size:12px;font-weight:600;margin-top:3px;line-height:1.3}
.q4 .on{background:#2D8A55;color:#fff;box-shadow:none}.q4 .on small{color:#CFEFDA}
}`,
});

// E — filled in from the independent design voice (see below).
DIRS.push(require('./round1b-e.js')({ I, AREAS, CHECKS, LEVELS, WD, IAM, bar }));

// ---------- page chrome ----------
const BASE = `
*{box-sizing:border-box;margin:0;padding:0}
@page{size:A4;margin:0}
html,body{background:#fff;-webkit-print-color-adjust:exact;print-color-adjust:exact}
body{font-family:Figtree,sans-serif;color:#15171C}
.page{width:210mm;height:297mm;padding:30px 34px 26px;break-after:page;position:relative;overflow:hidden}
.ph{display:flex;gap:16px;align-items:flex-start;margin-bottom:12px}
.code{flex:none;width:60px;height:60px;border-radius:16px;background:#15171C;color:#fff;display:grid;place-items:center;font:800 34px 'Bricolage Grotesque'}
.ph h2{font:800 28px/1 'Bricolage Grotesque';letter-spacing:-.02em}.ph h2 .star{font:700 11px Figtree;background:#FFE7A0;color:#6B4A00;border-radius:8px;padding:3px 8px;vertical-align:middle;margin-left:8px;letter-spacing:0}
.ph p{font-size:12.5px;line-height:1.45;color:#3E434D;margin-top:6px;max-width:610px}.ph p.lay{font-size:11.5px;color:#6B7280;margin-top:4px}.ph p.lay b{color:#15171C}
.gw{display:flex;gap:18px;margin-top:8px;font-size:11.5px;line-height:1.4}.gw div{flex:1}.gw b{font:800 10px Figtree;display:block;margin-bottom:2px}.gw .g b{color:#1E7A4A}.gw .w b{color:#B0362B}
.phones{display:flex;justify-content:center;gap:24px;zoom:1.08}
.ph-wrap{text-align:center}.ph-wrap>span{display:block;margin-top:7px;font:700 10px Figtree;color:#6B7280}
.frame{width:316px;height:640px;border-radius:40px;background:#16181C;padding:8px;box-shadow:0 14px 30px -14px rgba(0,0,0,.45)}
.phone{width:300px;height:624px;border-radius:32px;overflow:hidden;position:relative;text-align:left}
.foot{position:absolute;left:34px;right:34px;bottom:22px;display:grid;grid-template-columns:1.35fr 1fr;gap:18px;font-size:10.5px;line-height:1.45}
.foot h4{font:800 10px Figtree;color:#6B7280;margin-bottom:5px}
.sw{display:grid;grid-template-columns:repeat(6,minmax(0,1fr));gap:5px}.sw div{font-size:8px;line-height:1.2;color:#3E434D}.sw i{display:block;height:24px;border-radius:6px;border:1px solid rgba(0,0,0,.12);margin-bottom:3px}
.pins span{display:inline-block;background:#F1F2F4;border-radius:8px;padding:2px 8px;margin:0 3px 3px 0;font-size:9.5px}
.scr{position:relative;height:100%;overflow:hidden;font-size:13px;line-height:1.35}
.i{width:20px;height:20px;flex:none}
`;

const FONTS = ['Bricolage+Grotesque:opsz,wght@12..96,500..800', 'Figtree:wght@400;500;600;700;800', 'Onest:wght@400;500;600;700;800', 'Gabarito:wght@500;600;700;800',
  'Baloo+2:wght@500;600;700;800', 'Hanken+Grotesk:wght@400;500;600;700', ...(DIRS[4].fontsUrl || [])];

const dirPage = D => `<section class="page">
  <div class="ph"><div class="code">${D.code}</div><div><h2>${D.name}${D.star ? '<span class="star">★ suggested</span>' : ''}</h2><p>${D.feel}</p><p class="lay"><b>Layout:</b> ${D.layout}</p>
    <div class="gw"><div class="g"><b>GOOD</b>${D.good}</div><div class="w"><b>WATCH OUT</b>${D.watch}</div></div></div></div>
  <div class="phones d-${D.code}">
    <div class="ph-wrap"><div class="frame"><div class="phone">${D.today()}</div></div><span>Today</span></div>
    <div class="ph-wrap"><div class="frame"><div class="phone">${D.identity()}</div></div><span>Identity + streak + check-in</span></div>
  </div>
  <div class="foot"><div><h4>Colours</h4><div class="sw">${D.palette.map(([c, n]) => `<div><i style="background:${c}"></i>${n}<br>${c}</div>`).join('')}</div></div>
    <div><h4>Fonts</h4><div>${D.fonts}</div><h4 style="margin-top:8px">Pinterest searches</h4><div class="pins">${D.pins.map(p => `<span>${p}</span>`).join('')}</div></div></div>
</section>`;

const cover = `<section class="page">
  <div style="font:700 12px Figtree;color:#6B7280">Becoming · theme survey · round 1b (new)</div>
  <h1 style="font:800 52px/0.98 'Bricolage Grotesque';letter-spacing:-.03em;margin:22px 0 14px">Five different ways<br>to build the same app</h1>
  <p style="font-size:14px;line-height:1.55;max-width:610px;color:#3E434D">You said round 1 looked template-made and every option had the same layout. This time each option is a <b>different screen structure</b>, not a new paint job: a poster, a timeline, a single card, a tile grid, and one direction from an independent second designer. Each page shows <b>Today</b> and the <b>Identity</b> screen with real content. No emoji, real line icons, fonts checked on Google Fonts.</p>
  <div style="margin-top:22px">${DIRS.map(D => `<div style="display:flex;gap:14px;align-items:center;padding:11px 0;border-top:1px solid #E6E8EC"><span class="code" style="width:42px;height:42px;font-size:22px;border-radius:12px">${D.code}</span><div style="flex:1"><b style="font:700 17px 'Bricolage Grotesque'">${D.name}${D.star ? ' ★' : ''}</b><div style="font-size:11.5px;color:#6B7280;margin-top:2px">${D.layout}</div></div><div style="display:flex;width:120px;height:12px;border-radius:4px;overflow:hidden;border:1px solid rgba(0,0,0,.08)">${D.palette.map(([c]) => `<i style="flex:1;background:${c}"></i>`).join('')}</div></div>`).join('')}</div>
  <div style="position:absolute;left:34px;right:34px;bottom:30px;background:#F3F4F6;border-radius:18px;padding:18px 20px;font-size:12.5px;line-height:1.6">
    <b style="font:700 17px 'Bricolage Grotesque'">How to answer</b><br>
    1. Flip through A to E. Judge the <b>structure</b> first (how the screen is organised), colours second: colours can move between options.<br>
    2. Reply with 1 or 2 letters, or a mix: <b>"C's single card with D's colours and stamps"</b>.<br>
    3. Add NO numbers from the last page, and anything you hate.
  </div>
</section>`;

const NO = ['Light grey / white grounds feel cold', 'Too colourful', 'Poster-size text', 'Timeline with clock times', 'Swiping between cards', 'Tile grid (bento)', 'Rings / circles', 'Hindi accents', 'Block-print / pattern', 'Black buttons', 'Too minimal', 'Rounded corners too round'];
const answer = `<section class="page">
  <div class="ph"><div class="code">?</div><div><h2>Your answer</h2><p>Copy into the chat. Short is perfect.</p></div></div>
  <div style="background:#F3F4F6;border-radius:18px;padding:20px 22px;font:600 14px/2.1 Figtree">
    STRUCTURE I LIKE: ___<br>COLOURS / FEEL I LIKE: ___<br>MIX (e.g. "A's poster + D's stamps"): ________________<br>NO LIST (numbers + anything else): ________________
  </div>
  <h3 style="font:700 22px 'Bricolage Grotesque';margin:28px 0 10px">Quick NO checklist</h3>
  <div style="display:grid;grid-template-columns:1fr 1fr;gap:8px 24px;font-size:13.5px">${NO.map((n, i) => `<div style="padding:9px 0;border-top:1px solid #E6E8EC"><b style="margin-right:8px">${i + 1}</b>${n}</div>`).join('')}</div>
  <h3 style="font:700 22px 'Bricolage Grotesque';margin:28px 0 10px">What happens next</h3>
  <p style="font-size:13px;line-height:1.6;color:#3E434D">Round 2 goes deep inside your pick: the morning ritual screens, the Area Focus screen, the menu, the app icon, empty screens, and how the press-and-hold, sounds and vibration feel. Then a preview APK you install next to nothing else, then the real build. Every decision is saved in STYLE-BIBLE.md.</p>
</section>`;

const html = `<!doctype html><html><head><meta charset="utf-8"><title>Becoming theme survey · Round 1b</title>
<link rel="stylesheet" href="https://fonts.googleapis.com/css2?${FONTS.map(f => 'family=' + f).join('&')}&display=block">
<style>${BASE}\n${DIRS.map(D => D.css).join('\n')}</style></head><body>${cover}${DIRS.map(dirPage).join('')}${answer}</body></html>`;

(async () => {
  fs.writeFileSync(path.join(__dirname, 'round1b.html'), html);
  const browser = await chromium.launch({ executablePath: EXE });
  const page = await browser.newPage({ viewport: { width: 794, height: 1123 } });
  await page.goto('file://' + path.join(__dirname, 'round1b.html'), { waitUntil: 'networkidle' });
  await page.evaluate(() => document.fonts.ready);
  const bad = await page.evaluate(() => {
    const out = [];
    document.querySelectorAll('.scr').forEach((s, i) => {
      const sb = s.getBoundingClientRect().bottom;
      s.querySelectorAll('*').forEach(e => { if (getComputedStyle(e).position === 'absolute') return; if (e.closest('.deck')) return; const b = e.getBoundingClientRect(); if (b.height && b.bottom > sb + 1) out.push(`screen ${i}: ${e.className || e.tagName} spills ${Math.round(b.bottom - sb)}px`); });
    });
    document.querySelectorAll('.page').forEach((p, i) => { if (p.scrollHeight > p.clientHeight + 1) out.push('page ' + i + ' overflows'); });
    const fams = [...new Set([...document.fonts].map(f => f.family))].filter(f => ![...document.fonts].some(x => x.family === f && x.status === 'loaded'));
    if (fams.length) out.push('fonts not loaded: ' + [...new Set(fams)].join(', '));
    return [...new Set(out)].slice(0, 30);
  });
  console.log(bad.length ? 'CHECK:\n' + bad.join('\n') : 'CHECK: clean');
  const out = path.resolve(__dirname, '../../deliverables/Becoming-theme-round1b.pdf');
  await page.pdf({ path: out, format: 'A4', printBackground: true, preferCSSPageSize: true });
  if (process.argv[2]) {
    fs.mkdirSync(process.argv[2], { recursive: true });
    const n = await page.$$eval('.page', p => p.length);
    for (let i = 0; i < n; i++) await (await page.$$('.page'))[i].screenshot({ path: `${process.argv[2]}/p${String(i).padStart(2, '0')}.png` });
  }
  await browser.close();
  console.log('wrote', out, (fs.statSync(out).size / 1024 | 0) + ' KB');
})();
