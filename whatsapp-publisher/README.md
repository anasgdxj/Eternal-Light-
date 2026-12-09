# Noor Al-Abad Daily Publisher

Standalone, owner-only Cloudflare Worker and D1 service for preparing daily Arabic content for the official WhatsApp Channel.

## Important publishing boundary

WhatsApp Channels do not currently expose a documented official publish endpoint in the WhatsApp Business Cloud API. This service therefore prepares and queues posts automatically, notifies the owner through Telegram, and provides a one-tap copy plus a channel link. The owner confirms a post only after manually publishing it in WhatsApp. It does not automate WhatsApp Web or store WhatsApp session credentials.

## Schedule

Three daily slots in `Europe/Istanbul`: 08:00, 14:00 and 20:00. Cloudflare Cron uses UTC, so the configured trigger is `0 5,11,17 * * *`.

## Architecture

- Cloudflare Worker: private publisher UI and authenticated API.
- Cloudflare D1: content pool, scheduled posts, login rate limits, and delivery log.
- Worker secrets: `ADMIN_PASSWORD`, `SESSION_SECRET`, `TELEGRAM_BOT_TOKEN`, `TELEGRAM_CHAT_ID`.
- Telegram Bot: sends the prepared post to the configured admin or channel destination.

## Secrets

Set Worker secrets from Cloudflare Dashboard → Workers & Pages → `noor-alabad-publisher` → Settings → Variables and Secrets. Never commit secrets to Git.

- `ADMIN_PASSWORD`: at least 20 characters.
- `SESSION_SECRET`: long random secret.
- `TELEGRAM_BOT_TOKEN`: token from BotFather.
- `TELEGRAM_CHAT_ID`: administrator chat ID or channel username (for example, `@Lightforever0`) where the bot has permission to post.

## Local checks

Run `npm test`. The tests cover Istanbul time-zone mapping, slot recognition, content rotation, source attribution, and HTML escaping.

## Database

Apply `migrations/0001_init.sql` to the D1 database `noor-alabad-publisher`. The migration seeds nine initial posts. Every Qur'anic verse and hadith has an explicit reference; general supplication is labeled as not being a prophetic hadith.
