# Anika Incorporated — Official Static Website Bundle

This folder contains a zero-JavaScript, zero-tracking, self-contained HTML5 website (`index.html`), machine-readable endpoint manifest (`channels.json`), `sitemap.xml`, and `robots.txt`.

## Free Static Publishing Options

1. **GitHub Pages (Recommended):** Push this folder to GitHub, then enable **Settings → Pages** pointing at the deployment branch/folder (or copy these files into `/docs` or a GitHub Pages Actions workflow).
2. **Cloudflare Pages:** Connect the repository and set **Build output directory** to `public/website` (no build command needed).
3. **Firebase Hosting:** Add `"hosting": { "public": "public/website" }` to `firebase.json` and run `firebase deploy --only hosting`.

## Dynamic Live Snapshots

Open the **Official Website & Channels** screen inside the Android app to probe all 13 zero-key public APIs live, embed the latest HTTP/latency results into `index.html`, and export updated files with a SHA-256 build digest.
