// The lotus and its ring of days, drawn the way the app draws them (Lotus.kt). No libraries, and nothing is sent or stored.
'use strict';
const COLOR = { period: '#E56B93', after: '#3FB98A', ovulation: '#F0B43C', early: '#A78BFA', late: '#7F8BF2' };
const NAME = { period: 'Period', after: 'After your period', ovulation: 'Around ovulation', early: 'After ovulation', late: 'Days before your period' };
const CYCLE = 28;
const still = matchMedia('(prefers-reduced-motion: reduce)').matches;
const $ = id => document.getElementById(id);
const clamp = (v, a, b) => Math.min(b, Math.max(a, v));
const smooth = t => { t = clamp(t, 0, 1); return t * t * (3 - 2 * t); };
const hex = h => [1, 3, 5].map(i => parseInt(h.slice(i, i + 2), 16));
const mix = (a, b, t) => { a = hex(a); b = hex(b); return '#' + a.map((v, i) => Math.round(v + (b[i] - v) * t).toString(16).padStart(2, '0')).join(''); };
const fade = (h, a) => `rgba(${hex(h)},${a})`;

const phase = d => d <= 5 ? 'period' : d <= 11 ? 'after' : d <= 15 ? 'ovulation' : d <= 22 ? 'early' : 'late';
/** How far the flower is open: a bud during the period, fully open around ovulation. */
const bloom = d => d <= 14 ? .06 + .94 * smooth((d - 1) / 13) : 1 - .86 * smooth((d - 14) / (CYCLE - 14));

const LAYERS = [
  { n: 7, len: 1, w: .40, open: 78, shut: 9, tone: 0 },
  { n: 6, len: .90, w: .40, open: 62, shut: 7, tone: .35 },
  { n: 5, len: .74, w: .40, open: 50, shut: 5, tone: .7 },
];
function petal(g, x, y, deg, L, W, from, to, edge) {
  g.save(); g.translate(x, y); g.rotate(deg * Math.PI / 180);
  g.beginPath(); g.moveTo(0, 0);
  g.bezierCurveTo(W * .75, -L * .18, W * .95, -L * .62, 0, -L);
  g.bezierCurveTo(-W * .95, -L * .62, -W * .75, -L * .18, 0, 0);
  const fill = g.createLinearGradient(0, 0, 0, -L); fill.addColorStop(0, from); fill.addColorStop(1, to);
  g.fillStyle = fill; g.fill(); g.strokeStyle = edge; g.lineWidth = L * .006; g.stroke();
  g.beginPath(); g.moveTo(0, -L * .12); g.lineTo(0, -L * .82); g.strokeStyle = 'rgba(255,255,255,.13)'; g.lineWidth = L * .005; g.stroke();
  g.restore();
}
function flower(g, x, y, R, b, tint, sway) {
  for (const l of LAYERS) {
    const spread = l.shut + (l.open - l.shut) * b, mid = (l.n - 1) / 2;
    const order = [...Array(l.n).keys()].sort((p, q) => Math.abs(q - mid) - Math.abs(p - mid));
    for (const i of order) {
      const t = i / (l.n - 1) * 2 - 1;
      const L = R * l.len * (1 - .16 * Math.abs(t) * b) * (.86 + .14 * b), W = R * l.w * (.62 + .38 * b);
      const tip = mix(mix('#D878A8', '#F9BCC9', l.tone), tint, tint === COLOR.after ? .12 : .30);
      petal(g, x, y, t * spread + sway * (1 + Math.abs(t)), L, W, mix('#6B3FA0', '#B05AA8', l.tone), tip, fade(mix('#4A2078', tip, .45), .55));
    }
  }
}
/** One bead a day. [half] draws only the beads behind (-1) or in front (1), so something can stand inside the ring. */
function ring(g, o, half) {
  const n = o.n || CYCLE;
  for (let d = 1; d <= n; d++) {
    const a = (d - o.day) / n * 2 * Math.PI, z = Math.cos(a);
    if (z < 0 !== half < 0) continue;
    const near = (z + 1) / 2, chosen = Math.max(0, 1 - Math.abs(d - o.day)), c = COLOR[phase(d)];
    const x = o.x + o.rx * Math.sin(a), y = o.y + o.ry * z, r = o.dot * (.45 + .75 * near + 1.0 * chosen);
    g.beginPath(); g.arc(x, y, r, 0, 7);
    if (d > o.today) { g.fillStyle = '#1B1230'; g.fill(); g.strokeStyle = fade(c, .4 + .55 * near); g.lineWidth = o.dot * .3; g.stroke(); }
    else { g.fillStyle = mix('#1B1230', c, .4 + .6 * near); g.fill(); }
    if (d === o.today) { g.beginPath(); g.arc(x, y, r + o.dot * .85, 0, 7); g.strokeStyle = fade('#FFFFFF', .3 + .5 * near); g.lineWidth = o.dot * .3; g.stroke(); }
  }
}
function pond(g, o) {
  const tint = COLOR[phase(Math.round(o.day))], b = bloom(o.day);
  const mid = o.y - o.R * .45, far = Math.min(o.R * 1.5, o.reach || Infinity);
  const glow = g.createRadialGradient(o.x, mid, 0, o.x, mid, far);
  glow.addColorStop(0, fade(tint, .14 + .2 * b)); glow.addColorStop(1, fade(tint, 0));
  g.fillStyle = glow; g.fillRect(o.x - far, mid - far, far * 2, far * 2);
  for (let i = 0; i < 3; i++) {
    const p = (o.time / 7000 + i / 3) % 1;
    g.beginPath(); g.ellipse(o.x, o.y, o.rx * (.35 + .95 * p), o.ry * (.35 + .95 * p), 0, 0, 7);
    g.strokeStyle = fade(tint, .3 * (1 - p) * Math.min(1, p * 5)); g.lineWidth = 1.3; g.stroke();
  }
  ring(g, o, -1);
  g.save(); g.globalAlpha = .16; g.translate(0, o.y); g.scale(1, -.3); g.translate(0, -o.y); flower(g, o.x, o.y, o.R, b, tint, 0); g.restore();
  flower(g, o.x, o.y, o.R, b, tint, Math.sin(o.time / 2600) * 1.1);
  ring(g, o, 1);
}
/** Sizes a canvas for the screen and clears it. */
function sheet(c) {
  const w = c.clientWidth, h = c.clientHeight, r = Math.min(devicePixelRatio || 1, 2);
  if (c.width !== Math.round(w * r) || c.height !== Math.round(h * r)) { c.width = Math.round(w * r); c.height = Math.round(h * r); }
  const g = c.getContext('2d'); g.setTransform(r, 0, 0, r, 0, 0); g.clearRect(0, 0, w, h);
  return { g, w, h };
}

// ---------- The pond at the top ----------
const lotus = $('lotus'), read = $('read');
let day = still ? 15 : 1, goal = 15, grab = null, touched = false, spin = 1, said = 0;
function say(d) {
  if (d === said) return; said = d;
  // The same example person as the "Day 15" screen: steady, 28 days, a range two days either side.
  const left = CYCLE + 1 - d, p = NAME[phase(d)];
  const when = left > 3 ? `Next period in ${left - 2} to ${left + 2} days` : 'Your period could start any day';
  $('r-day').textContent = 'Day ' + d; $('r-phase').textContent = p; $('r-when').textContent = when;
  lotus.setAttribute('aria-valuenow', d); lotus.setAttribute('aria-valuetext', `Day ${d}, ${p.toLowerCase()}, ${when.toLowerCase()}`);
}
function drawHero(time) {
  if (grab === null) day = still || Math.abs(goal - day) < .004 ? goal : day + (goal - day) * (touched ? .14 : .028);
  const { g, w, h } = sheet(lotus), wide = w > 860;
  const rx = wide ? Math.min(w * .255, h * .6) : Math.min(w * .43, 300), R = rx * (wide ? .84 : .9), ry = rx * .32;
  const x = wide ? w * .722 : w / 2, y = wide ? Math.max(R + 40, h * .57) : R + 22;
  spin = rx * 2 * Math.PI / CYCLE;
  pond(g, { x, y, rx, ry, R, day, today: 15, dot: clamp(rx * .021, 3.4, 9), time, reach: wide ? 0 : Math.min(w / 2, y - R * .45) });
  read.style.left = x + 'px'; read.style.top = y + ry + 32 + 'px';
  say(clamp(Math.round(day), 1, CYCLE));
}
function moved() { if (!touched) { touched = true; $('hint').style.opacity = 0; } }
lotus.addEventListener('pointerdown', e => { grab = e.clientX; lotus.setPointerCapture(e.pointerId); });
lotus.addEventListener('pointermove', e => { if (grab === null) return; if (e.clientX !== grab) moved(); day = clamp(day - (e.clientX - grab) / spin, 1, CYCLE); grab = e.clientX; });
for (const end of ['pointerup', 'pointercancel']) lotus.addEventListener(end, () => { if (grab !== null) { goal = touched ? Math.round(day) : goal; grab = null; } });
lotus.addEventListener('keydown', e => {
  const s = { ArrowRight: 1, ArrowUp: 1, ArrowLeft: -1, ArrowDown: -1 }[e.key];
  if (s) { moved(); goal = clamp(Math.round(goal) + s, 1, CYCLE); e.preventDefault(); }
});

// ---------- The month that turns as you scroll ----------
const steps = [...document.querySelectorAll('#steps article')], shots = [...document.querySelectorAll('#phone img')];
let turn = 3, shown = 0;
function scrolled() {
  const line = innerHeight * (innerWidth > 860 ? .5 : .78), at = steps.map(s => { const r = s.getBoundingClientRect(); return (innerWidth > 860 ? r.top + r.height / 2 : r.top + 90) - line; });
  const days = steps.map(s => +s.dataset.day);
  let i = at.findIndex(v => v > 0); if (i < 0) i = steps.length;
  if (i === 0) return { day: days[0], pick: 0 };
  if (i === steps.length) return { day: days[i - 1], pick: i - 1 };
  const t = -at[i - 1] / (at[i] - at[i - 1]);
  return { day: days[i - 1] + (days[i] - days[i - 1]) * smooth(t), pick: t < .5 ? i - 1 : i };
}
function drawMonth() {
  const s = scrolled(); turn = still ? s.day : turn + (s.day - turn) * .16;
  if (s.pick !== shown) { shots.forEach((m, i) => m.classList.toggle('on', i === s.pick)); shown = s.pick; }
  const p = $('phone'), pw = p.offsetWidth, bottom = p.offsetTop + p.offsetHeight;
  const back = sheet($('behind')), front = sheet($('front'));
  const rx = Math.min(back.w * .46, pw * 1.18), ry = rx * .2;
  const o = { x: back.w / 2, y: bottom - ry + 30, rx, ry, day: turn, today: Math.round(turn), n: 29, dot: clamp(rx * .021, 3.2, 8) };
  const tint = COLOR[phase(clamp(Math.round(turn), 1, CYCLE))], g = back.g;
  const glow = g.createRadialGradient(o.x, back.h * .5, 0, o.x, back.h * .5, Math.min(rx * 1.2, back.w / 2));
  glow.addColorStop(0, fade(tint, .34)); glow.addColorStop(1, fade(tint, 0)); g.fillStyle = glow; g.fillRect(0, 0, back.w, back.h);
  ring(back.g, o, -1); ring(front.g, o, 1);
}

// ---------- The bud at the end ----------
function drawBud(time) {
  const { g, w, h } = sheet($('bud')), rx = Math.min(w * .42, 220), R = h * .58, y = h * .76;
  pond(g, { x: w / 2, y, rx, ry: rx * .32, R, day: 1, today: 1, dot: clamp(rx * .021, 3, 5), time, reach: Math.min(w / 2, y - R * .45, h - y + R * .45) });
}

// Each picture is drawn only while it's on the screen.
const scenes = [[$('pond'), drawHero], [$('stage'), drawMonth], [$('bud'), drawBud]].map(([el, draw]) => ({ el, draw, seen: false }));
const watch = new IntersectionObserver(list => list.forEach(e => { scenes.find(s => s.el === e.target).seen = e.isIntersecting; }), { rootMargin: '80px' });
scenes.forEach(s => watch.observe(s.el));
requestAnimationFrame(function frame(now) {
  for (const s of scenes) if (s.seen) s.draw(still ? 3000 : now);
  requestAnimationFrame(frame);
});

// ---------- 100 beads: how often the true length was inside the range ----------
for (let i = 0; i < 100; i++) {
  const a = (i + .5) / 100 * 2 * Math.PI, c = document.createElementNS('http://www.w3.org/2000/svg', 'circle'), inside = i < 89;
  const at = { cx: 98 * Math.sin(a), cy: -98 * Math.cos(a), r: 2.35, fill: inside ? '#F7A1B5' : 'none', stroke: inside ? 'none' : '#BFB2D0', 'stroke-width': .7 };
  for (const k in at) c.setAttribute(k, at[k]);
  $('hundred').append(c);
}

// ---------- Languages ----------
const buttons = [...$('says').children];
buttons.forEach(b => b.addEventListener('click', () => {
  buttons.forEach(o => o.setAttribute('aria-pressed', o === b));
  const name = { en: 'English', hi: 'Hindi', bn: 'Bengali', mr: 'Marathi', es: 'Spanish', fr: 'French', de: 'German' }[b.dataset.l];
  $('tongue').src = `img/lang-${b.dataset.l}.webp`; $('tongue').alt = 'The home screen in ' + name;
}));
