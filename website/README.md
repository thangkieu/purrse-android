# Purrse website

A plain static site (no build step) served by a Cloudflare Worker with static assets.
Everything the site serves is in `public/`.

## Deploy with Cloudflare Workers Builds (every push to main)

1. Cloudflare dashboard > Workers & Pages > Create > Import a repository.
2. Pick `thangkieu/purrse-android` (the GitHub app needs access to it).
3. Settings:
   - Project name: `purrse-site` (must match `name` in `wrangler.jsonc`)
   - Root directory: `website`
   - Build command: leave empty
   - Deploy command: `npx wrangler deploy`
   - Preview command (for pull requests): `npx wrangler preview`

   Pull request previews are built from the top of the repo, using the `wrangler.jsonc` there.
   Change that file and `website/wrangler.jsonc` together.
4. The address `purrse.purrspective.uk` is set in `wrangler.jsonc` (`routes`, `custom_domain: true`),
   so the deploy adds it to the Worker with its DNS record and certificate. If the deploy says the
   name already has a DNS record, delete that record in the purrspective.uk DNS page and deploy again.

## Deploy from a computer

```
cd website
npm install
npx wrangler login
npm run deploy
```

`npm run dev` serves it locally.

## Screenshots

The phone pictures in `public/assets/` are the test phone's screenshots with sample data (320 x 640).
From build 19 the test phone has a Pixel 6 screen, so sharper ones will be on the `screenshots` branch.
Save them as `.webp` with the same names to swap them in.

Pushes that only change `website/` or `docs/` don't run the Android build.
