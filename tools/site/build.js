// Makes research.html, report.html, privacy.html and changes.html from the project's own files.
// Run it after changing any of them:  npm install, then npm run build
import { readFileSync, writeFileSync } from 'node:fs';
import { fileURLToPath } from 'node:url';
import katex from 'katex';
import { marked } from 'marked';

const root = fileURLToPath(new URL('../../', import.meta.url));
const read = f => readFileSync(root + f, 'utf8').replace(/\r\n/g, '\n');
const GH = 'https://github.com/Marvelousshivam/Oryvi-Native';
const SITE = 'https://oryvi.space/';
const made = [''];   // The front page, then every page made here. They all go in the sitemap.

const page = (file, title, about, body) => made.push(file) && writeFileSync(root + 'website/' + file, `<!doctype html>
<!-- Made by tools/site/build.js. Change the source file, not this one. -->
<html lang="en">
<head>
<meta charset="utf-8">
<meta name="viewport" content="width=device-width, initial-scale=1">
<title>${title}</title>
<meta name="description" content="${about}">
<meta http-equiv="Content-Security-Policy" content="default-src 'none'; img-src 'self' data:; style-src 'self' 'unsafe-inline'; font-src 'self'; base-uri 'none'; form-action 'none'">
<meta name="referrer" content="no-referrer">
<meta name="theme-color" content="#F3EEF8">
<meta property="og:type" content="article">
<meta property="og:site_name" content="Oryvi">
<meta property="og:title" content="${title}">
<meta property="og:description" content="${about}">
<meta property="og:url" content="${SITE}${file}">
<meta property="og:image" content="${SITE}img/share.png">
<link rel="canonical" href="${SITE}${file}">
<link rel="icon" href="img/logo.svg" type="image/svg+xml">
<link rel="icon" href="img/icon.png" type="image/png" sizes="512x512">
<link rel="stylesheet" href="style.css">
</head>
<body class="reading">
<a class="skip" href="#main">Skip to the page</a>
<header class="top">
  <a class="brand" href="index.html"><img src="img/logo.svg" width="34" height="34" alt="">Oryvi</a>
  <nav aria-label="Site">
${[['research.html', 'Research'], ['report.html', 'Report'], ['privacy.html', 'Privacy'], ['changes.html', 'Changes']].map(([f, n]) => `    <a href="${f}"${f === file ? ' aria-current="page"' : ''}>${n}</a>`).join('\n')}
    <a href="${GH}">GitHub</a>
  </nav>
</header>
<main id="main">
${body}
</main>
<footer>
  <div><p class="made">Made by Shivam, with data.</p><p><a href="index.html">Back to the front page</a></p></div>
  <div><p>Free software under the <a href="${GH}/blob/main/LICENSE">GPL-3.0</a>.</p><p>This page has no cookies and no trackers, and loads nothing from anyone else.</p></div>
</footer>
</body>
</html>
`);

const slug = t => t.toLowerCase().replace(/<[^>]+>/g, '').replace(/[^a-z0-9]+/g, '-').replace(/^-|-$/g, '');
function html(md, folder) {
  return marked.parse(md)
    .replace(/<(h[23])>([\s\S]*?)<\/\1>/g, (_, h, t) => `<${h} id="${slug(t)}">${t}</${h}>`)
    .replace(/<table>[\s\S]*?<\/table>/g, t => `<div class="scroll" tabindex="0" role="region" aria-label="Table">${t}</div>`)
    // Links between the project's files go to GitHub.
    .replace(/href="(?!https?:|#|mailto:)([^"]+)"/g, (_, f) => `href="${GH}/blob/main/${folder}${f}"`);
}

// ---------- Research ----------
const DOTS = [ // name, inside, low, high, real. From research/results-real.md and Table 1 of research/paper.md
  ['Real women, mostly regular', 89, 87, 90, true],
  ['Typical', 85.2, 84.7, 85.6],
  ['Irregular, app not told', 74.8, 74.3, 75.3],
  ['Irregular, app told', 80.5, 80.0, 81.0],
  ['PMOS, app not told', 72.9, 72.3, 73.5],
  ['PMOS, app told', 81.1, 80.5, 81.7],
];
const at = v => ((v - 60) / 40 * 100).toFixed(2) + '%';
const dots = DOTS.map(([n, v, lo, hi, real]) => `<div class="dot${real ? ' real' : ''}"><span>${n}</span><span class="t" aria-hidden="true"><i class="ci" style="left:${at(lo)};right:calc(100% - ${at(hi)})"></i><i class="pt" style="left:${at(v)}"></i></span><b>${v % 1 ? v.toFixed(1) : real ? v : v.toFixed(1)}%</b></div>`).join('\n    ');
page('research.html', 'Oryvi research: how often the range is right', 'How we tested the period predictor in Oryvi, what it got wrong, and every file behind it.',
  read('tools/site/research.html').replace('<!--DOTS-->', dots).replaceAll('GH/', GH + '/').trim());

// ---------- The full report ----------
const math = [];
const paper = read('research/paper.md')
  .replace(/```math\n([\s\S]*?)```/g, (_, x) => { math.push(katex.renderToString(x.trim(), { displayMode: true, output: 'mathml', throwOnError: true })); return `\n@@${math.length - 1}@@\n`; })
  .replace('figures/ranges-pmos.png', 'img/figure-1.webp').replace('figures/daily-chances.png', 'img/figure-2.webp');
const body = html(paper, 'research/').replace(/<p>@@(\d+)@@<\/p>/g, (_, i) => `<div class="eq">${math[i]}</div>`);
if (/@@\d+@@/.test(body)) throw new Error('A formula was lost');
const heads = [...body.matchAll(/<h2 id="([^"]+)">([\s\S]*?)<\/h2>/g)].map(m => `<li><a href="#${m[1]}">${m[2]}</a></li>`).join('');
page('report.html', 'Honest ranges: the full report', 'An offline period predictor tested on simulated people and 159 real women. Technical report, not peer reviewed.',
  `<div class="book"><nav class="toc" aria-label="In this report"><ul>${heads}</ul></nav>\n<article class="paper">\n${body}</article></div>`);

// ---------- Privacy and changes ----------
page('privacy.html', 'Oryvi privacy policy', 'Oryvi does not collect anything about you. It has no internet permission.', `<article class="paper">\n${html(read('PRIVACY.md'), '').replace('<code>CHANGELOG.md</code>', '<a href="changes.html">the list of changes</a>')}</article>`);
page('changes.html', 'What changed in Oryvi', 'Every version of Oryvi, and what is not proven yet.', `<article class="paper">\n${html(read('CHANGELOG.md'), '')}</article>`);
// ---------- For search engines ----------
writeFileSync(root + 'website/sitemap.xml', `<?xml version="1.0" encoding="UTF-8"?>
<urlset xmlns="http://www.sitemaps.org/schemas/sitemap/0.9">
${made.map(f => `  <url><loc>${SITE}${f}</loc></url>`).join('\n')}
</urlset>
`);
console.log(`Made ${made.length - 1} pages and the sitemap, with ${math.length} formulas.`);
