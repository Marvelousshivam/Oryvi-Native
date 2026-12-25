# The website

A front page and four reading pages, with no libraries, no cookies and no requests to other sites. Double-click `index.html` to see it.

| File | What it is |
|---|---|
| `index.html` | The front page. Its words are written here |
| `research.html` | What we tested and what we got wrong. Written in `tools/site/research.html` |
| `report.html` | The full report, made from `research/paper.md` |
| `privacy.html`, `changes.html` | Made from `PRIVACY.md` and `CHANGELOG.md` |
| `sitemap.xml` | The list of pages for search engines. The same script makes it |
| `robots.txt` | Lets search engines read everything except the email pictures |
| `style.css` | Colours and type, taken from the app |
| `site.js` | The lotus and its ring of days, drawn the way the app draws them |
| `img/` | Screens from the app's own phone tests. **Everyone in them is made up** |
| `email/` | Pictures used by emails we send. Keep them here, or old emails lose their pictures |
| `fonts/` | Poppins, under the SIL Open Font License 1.1 |

## After changing the report, privacy policy or changelog

The last four pages are made by a script, so don't edit them by hand. With [Node.js](https://nodejs.org) installed, run this in `tools/site`:

```
npm install
npm run build
```

`research.html` also has six numbers for its chart, near the top of `tools/site/build.js`.

## Download buttons

`data-release="yes"` at the top of `index.html` shows "Get the beta", which opens the releases page. Change it to `"no"` to take the buttons away.

## Putting it online for free

With GitHub Pages:

1. On GitHub, add `.github/workflows/pages.yml` and paste in [`docs/github/pages.yml`](../docs/github/pages.yml).
2. In Settings, Pages, set Source to "GitHub Actions".
3. In the same settings page, set Custom domain to `oryvi.space`, and tick "Enforce HTTPS" once GitHub offers it.
4. Where the domain's DNS is managed, set these and remove any other `A`, `AAAA` or `ALIAS` record for `@`. **Leave the `MX` and `TXT` records alone:** they belong to email.

| Type | Name | Value |
|---|---|---|
| A | @ | 185.199.108.153 |
| A | @ | 185.199.109.153 |
| A | @ | 185.199.110.153 |
| A | @ | 185.199.111.153 |
| CNAME | www | marvelousshivam.github.io |

Every change to this folder then updates https://oryvi.space/. If the website is ever turned off, remove these records too, so nobody else can use the address.

If the address ever changes, change `og:image` in `index.html` too. It's the picture people see when the link is shared.

## Keep it true

Every number here comes from `research/`. If the study is run again, change the page too: 89 in 100, 1,490 predictions, 159 women, 67% to 82%, 73 to 75 in 100, and in the footer 1,649 real and 78,000 simulated cycles. The list under "Before you rely on it" should always match `CHANGELOG.md`.

Never use a screenshot of a real person's record.
