# Noor Al-Abad Daily Publisher

Standalone, owner-only Cloudflare Worker and D1 service for preparing daily Arabic content for the official WhatsApp Channel.

## Publishing boundary

The official WhatsApp Business Cloud API does not currently provide a documented endpoint for publishing channel updates. This service automatically prepares and queues posts, sends a Telegram notification when configured, and provides a one-tap copy plus a channel link. The owner confirms a post only after manually publishing it in WhatsApp. It never automates WhatsApp Web or stores WhatsApp session credentials.

## Schedule

Three daily slots in `Europe/Istanbul`: 08:00, 14:00 and 20:00. Cloudflare Cron uses UTC, so the trigger is `0 5,11,17 * * *`.

## Architecture

- Cloudflare Worker: owner-only publishing dashboard and authenticated API.
- Cloudflare D1: content library, scheduled posts, authentication rate limits, sessions, and delivery log.
- Worker secret: `ADMIN_PASSWORD` (at least 20 characters).
- Optional Worker secrets: `TELEGRAM_BOT_TOKEN` and `TELEGRAM_CHAT_ID`.
- Telegram Bot: sends each prepared post to the configured admin or channel destination.

## Configure secrets

In Cloudflare Dashboard → Workers & Pages → `noor-alabad-publisher` → Settings → Variables and Secrets, add:

- `ADMIN_PASSWORD`: use a unique random value of 20+ characters. Store it in a password manager.
- `TELEGRAM_BOT_TOKEN`: the bot token provided by BotFather.
- `TELEGRAM_CHAT_ID`: administrator chat ID or channel username such as `@Lightforever0`, where the bot has the required permission.

Do not send these values in chat or commit them to Git.

## Local verification

Run `npm test`. Tests cover Istanbul time-zone mapping, schedule recognition, content rotation, source attribution, and HTML escaping.

## Database

Apply `migrations/0001_init.sql` to the D1 database `noor-alabad-publisher`. The migration seeds nine initial posts. Qur'anic verses and the hadith have source references; the general supplication is explicitly identified as not being a prophetic hadith.
