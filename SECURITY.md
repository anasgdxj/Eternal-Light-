# Security Policy

## Supported release

The latest published Noor Al-Abad Android release and the current `main` branch are the supported versions for security fixes.

## Reporting a vulnerability

Do not publish exploit details, access tokens, private keys, user data, or sensitive screenshots in a public issue.

Use GitHub's **Private vulnerability reporting / Security Advisories** for this repository. Include the affected component, reproduction conditions, impact, and a safe proof of concept. Remove personal or location data from evidence.

## Sensitive configuration

Firebase client configuration in the Android and web clients is public configuration and must be protected by Firebase Security Rules, App Check, and API-key restrictions. Service-account keys, Android signing keys/passwords, Cloudflare API tokens, and Telegram bot tokens must exist only in provider secret stores.
