// Direction E for round 1b: "Jharokha Mirror", proposed by an independent design voice (Claude subagent), built here.
module.exports = ({ I, AREAS, CHECKS, LEVELS, IAM }) => {
  // 31 tiles placed along a jharokha arch outline: up the left side, over the semicircle, down the right side.
  const W = 224, H = 236, R = W / 2, side = H - R, perim = 2 * side + Math.PI * R;
  const days = LEVELS.slice(-31), step = perim / days.length;
  const at = s => {
    if (s < side) return [0, H - s, 90];
    s -= side;
    if (s < Math.PI * R) { const a = Math.PI - s / R; return [R + R * Math.cos(a), R - R * Math.sin(a) + 0, 180 - a * 180 / Math.PI + 90]; }
    s -= Math.PI * R;
    return [W, R + s, 90];
  };
  const COL = ['#D3D3DB', '#C4EEEA', '#6FCFCB', '#1FA3A0'];
  const tiles = days.map((l, i) => { const [x, y, r] = at(step * (i + .5)); return `<rect x="${(x - 6.5).toFixed(1)}" y="${(y - 6.5).toFixed(1)}" width="13" height="13" rx="3.5" fill="${COL[l]}" transform="rotate(${r.toFixed(1)} ${x.toFixed(1)} ${y.toFixed(1)})"${i === days.length - 1 ? ' stroke="#E0457B" stroke-width="2.5"' : ''}/>`; }).join('');
  const arc = `<svg class="sun" viewBox="0 0 272 92"><path d="M16 84 A120 76 0 0 1 256 84" fill="none" stroke="#C9CDB8" stroke-width="2" stroke-dasharray="2 5" stroke-linecap="round"/><circle cx="76" cy="18" r="6" fill="#FFB627" stroke="#fff" stroke-width="2.5"/></svg>`;
  return {
    code: 'E', name: 'Jharokha Mirror', star: true,
    feel: 'From the independent second designer. One shape rules the app: the Rajasthani jharokha arch, used as a mirror. Truck art becomes soft pastel enamel with chevron borders and mudflap tabs. Finishing earns a rubber stamp.',
    layout: 'Identity sliver → ONE big arch holding the first move + press-and-hold disc → sun-path of the day → mudflap area tabs. Identity: your "I am" inside an arch whose frame is built from your last 31 days.',
    good: 'The most original: nobody has an app like this, and it carries the truck-art and stamps you loved. Home shows only one step. The streak builds a frame and never resets to zero.', watch: 'Most "designed" option, so the hardest to build well; the arch must stay smooth on a budget phone.',
    fonts: 'Baloo 2 (display) · Figtree (text) · Bungee (stamps only)',
    fontsUrl: ['Bungee'],
    palette: [['#EEF5E9', 'Pistachio milk'], ['#23264A', 'Indigo ink'], ['#E0457B', 'Stamp rose'], ['#FFB627', 'Marigold'], ['#1FA3A0', 'Peacock teal'], ['#E3DAFF', 'Lilac tint']],
    pins: ['jharokha arch illustration', 'pastel truck art pattern', 'rubber stamp ui design'],
    today: () => `<div class="scr">
      <div class="bar">${I('menu')}<span class="dt">Sun · 6 Dec</span></div>
      <div class="sliver">I am an <b>Independent Engineer</b><span>day 12</span></div>
      <div class="arch"><div class="in">
        <small>First move · Study</small>
        <h1>${AREAS[0].long}</h1>
        <div class="hold"><span class="disc"><i></i>${I('check')}</span><em>Press and hold<br>when it's done</em></div>
      </div></div>
      <div class="path">${arc}<span class="p1">Study 1h ✓</span><span class="p2">Code 1h</span><span class="p3">Gym 2h</span><i class="m">Morning</i><i class="d">Day</i><i class="e">Evening</i></div>
      <div class="flaps">${AREAS.map((a, i) => `<span class="fl f-${a.id}${i === 0 ? ' on' : ''}"><b>${a.name}</b><u>${[0, 1, 2].slice(0, i === 0 ? 3 : i === 1 ? 2 : 1).map((_, k) => `<s class="${i === 0 && k === 0 ? 'x' : ''}"></s>`).join('')}</u></span>`).join('')}</div>
      <div class="dump">${I('plus')}dump it</div>
    </div>`,
    identity: () => `<div class="scr">
      <div class="bar">${I('menu')}<span class="dt">Coding</span></div>
      <div class="strip"><span class="on">Independent Engineer</span><span>Focused Scholar</span><span>Athlete</span></div>
      <div class="mirror"><svg viewBox="-10 -10 ${W + 20} ${H + 20}" width="${W + 20}" height="${H + 20}">${tiles}</svg>
        <div class="glass"><small>I am</small><p>a software engineer who solves problems on my own.</p></div></div>
      <div class="stamps"><span class="old">BEST 18</span><span class="new">DAY 12</span><p>27 of the last 35 days practiced</p></div>
      <div class="chain">${CHECKS.map(([k, t, on], i) => `<div class="${on ? 'on' : ''}${i === 2 ? ' nx' : ''}"><span>${on ? I('check') : ''}</span><b>${k}</b></div>`).join('')}</div>
      <p class="cue">Tap <b>Behavior</b> tonight: coded 25 min, mood or not?</p>
      <div class="drop"><s>fear of looking stupid</s><s class="f">"I'm not a tech person"</s></div>
    </div>`,
    css: `.d-E{
.scr{background:#EEF5E9;color:#23264A;font-family:Figtree}
.bar{display:flex;justify-content:space-between;align-items:center;padding:15px 18px 6px}.bar .i{width:22px;height:22px}.dt{font-size:12px;font-weight:700;color:#6B6F8E}
.sliver{margin:2px 16px 0;background:#E3DAFF;border-radius:999px 999px 12px 12px;padding:9px 16px 8px;font-size:13px;display:flex;align-items:center;gap:4px}
.sliver b{font:700 14px 'Baloo 2'}.sliver span{margin-left:auto;font-size:11px;font-weight:700;color:#6B6F8E}
.arch{margin:10px 16px 0;padding:7px;border-radius:134px 134px 26px 26px / 118px 118px 26px 26px;background:repeating-linear-gradient(-45deg,#FFB627 0 7px,#FFE7B0 7px 14px)}
.arch .in{background:#fff;border-radius:127px 127px 20px 20px / 111px 111px 20px 20px;padding:50px 22px 18px;height:258px;display:flex;flex-direction:column}
.in small{font-size:11.5px;font-weight:700;color:#1FA3A0;text-align:center}.in h1{font:800 27px/1.05 'Baloo 2';text-align:center;margin-top:6px}
.hold{margin-top:auto;display:flex;align-items:center;gap:12px;justify-content:center}
.disc{position:relative;width:60px;height:60px;border-radius:50%;background:#FFE3EC;display:grid;place-items:center;color:#E0457B}.disc .i{width:24px;height:24px}
.disc i{position:absolute;inset:-4px;border-radius:50%;background:conic-gradient(#E0457B 0 28%,transparent 0);-webkit-mask:radial-gradient(circle,transparent 63%,#000 65%)}
.hold em{font-style:normal;font-size:11.5px;color:#6B6F8E;line-height:1.3}
.path{position:relative;height:96px;margin:6px 14px 0}.sun{position:absolute;left:0;top:0;width:100%;height:92px}
.path span{position:absolute;font-size:10.5px;font-weight:700;padding:3px 8px;border-radius:999px;background:#fff;box-shadow:0 1px 0 #D9DEC9}
.path span{transform:translate(-50%,-50%);white-space:nowrap}.p1{left:38px;top:40px;background:#C4EEEA !important;color:#0F6E6B}.p2{left:136px;top:8px}.p3{left:240px;top:46px}
.path i{position:absolute;bottom:0;font-style:normal;font-size:9.5px;font-weight:700;color:#8A8FA8}.path .m{left:2px}.path .d{left:50%;transform:translateX(-50%)}.path .e{right:2px}
.flaps{display:grid;grid-template-columns:repeat(4,minmax(0,1fr));gap:6px;margin:10px 14px 0}
.fl{padding:8px 6px 14px;text-align:center;border-radius:12px 12px 0 0;-webkit-mask:radial-gradient(circle at 50% 100%,transparent 5px,#000 5.5px) 0 0/14px 100% repeat-x;opacity:.75}
.fl b{display:block;font:700 13px 'Baloo 2'}.fl u{display:flex;justify-content:center;gap:3px;margin-top:3px}.fl s{width:6px;height:6px;border-radius:50%;background:currentColor;opacity:.35}.fl s.x{opacity:1}
.f-study{background:#FFE7B0;color:#7A5200}.f-coding{background:#E3DAFF;color:#4B3A9C}.f-gym{background:#C4EEEA;color:#0F6E6B}.f-friends{background:#FFD9E5;color:#9A2752}.fl.on{opacity:1;box-shadow:inset 0 3px 0 #23264A}
.dump{position:absolute;left:50%;transform:translateX(-50%);bottom:12px;display:flex;align-items:center;gap:6px;background:#23264A;color:#fff;font-weight:700;font-size:13px;padding:9px 18px;border-radius:999px}.dump .i{width:16px;height:16px}
.strip{display:flex;gap:6px;padding:2px 14px 4px;white-space:nowrap;overflow:hidden}.strip span{font-size:12px;font-weight:700;padding:6px 11px;border-radius:999px 999px 10px 10px;background:#fff;color:#6B6F8E}.strip .on{background:#23264A;color:#fff}
.mirror{position:relative;width:244px;height:256px;margin:4px auto 0}.mirror svg{position:absolute;inset:0}
.glass{position:absolute;left:24px;right:24px;top:24px;bottom:16px;border-radius:98px 98px 10px 10px / 98px 98px 10px 10px;background:#fff;display:flex;flex-direction:column;justify-content:center;padding:20px 18px 10px}
.glass small{font-size:11px;font-weight:700;color:#1FA3A0}.glass p{font:800 21px/1.08 'Baloo 2'}
.stamps{position:relative;height:80px;margin:6px 18px 0}.stamps span{position:absolute;font:400 22px Bungee;border:3px solid currentColor;border-radius:10px;padding:2px 10px}
.stamps .old{left:118px;top:16px;color:#E0457B;opacity:.4;transform:rotate(-6deg);font-size:16px}.stamps .new{left:10px;top:4px;color:#E0457B;transform:rotate(-6deg);background:#EEF5E9}
.stamps p{position:absolute;left:12px;bottom:0;font-size:11.5px;color:#6B6F8E}
.chain{display:flex;justify-content:space-between;margin:6px 26px 0;position:relative}.chain::before{content:"";position:absolute;left:18px;right:18px;top:17px;height:2px;background:#C9CDB8}
.chain div{position:relative;display:flex;flex-direction:column;align-items:center;gap:3px}.chain span{width:36px;height:36px;border-radius:50%;background:#fff;border:2px solid #C9CDB8;display:grid;place-items:center}
.chain .on span{background:#1FA3A0;border-color:#1FA3A0;color:#fff}.chain .nx span{border-color:#E0457B;border-style:dashed}.chain span .i{width:17px;height:17px}.chain b{font-size:10.5px}
.cue{font-size:11.5px;color:#6B6F8E;text-align:center;margin-top:8px}.cue b{color:#23264A}
.drop{display:flex;gap:6px;justify-content:center;margin-top:8px}.drop s{font-size:11px;color:rgba(35,38,74,.7);background:#fff;border-radius:8px;padding:3px 8px}.drop .f{opacity:.8}
}`,
  };
};
