import { stripeConfigured, stripeMode } from "./providers/stripe.js";
import { playConfigured, playProductMap } from "./providers/googlePlay.js";

/**
 * Describes every payment channel the app may offer. A channel is only reported `enabled`
 * when its server-side secrets/flags are really configured, so clients never show a dead button.
 *
 * channel: "store"    -> Google Play Billing (Play-installed builds)
 *          "external" -> hosted checkout / manual transfer (sideload, website, other stores)
 *          "any"      -> allowed everywhere (activation codes)
 */
export function buildPaymentMethods(env) {
  const gatewayOn = env?.PAYMENT_GATEWAY_ENABLED === "true";
  const methods = [];

  const play = playConfigured(env);
  const products = playProductMap(env);
  methods.push({
    id: "play_billing",
    kind: "store",
    channel: "store",
    enabled: play,
    labelAr: "Google Play",
    labelEn: "Google Play",
    products: play ? Object.fromEntries(Object.entries(products).map(([plan, p]) => [plan, p])) : {}
  });

  methods.push({
    id: "hosted_card",
    kind: "hosted_checkout",
    channel: "external",
    enabled: gatewayOn && stripeConfigured(env),
    mode: stripeConfigured(env) ? stripeMode(env) : "disabled",
    labelAr: "بطاقة مصرفية / Apple Pay / Google Pay",
    labelEn: "Bank card / Apple Pay / Google Pay",
    provider: "stripe"
  });

  let manual = null;
  try {
    manual = env?.MANUAL_PAYMENT_OPTIONS_JSON ? JSON.parse(env.MANUAL_PAYMENT_OPTIONS_JSON) : null;
  } catch (_) {
    manual = null;
  }
  const manualOptions = Array.isArray(manual)
    ? manual
        .filter(o => o && typeof o.id === "string" && /^[a-z0-9_-]{2,32}$/.test(o.id))
        .slice(0, 8)
        .map(o => ({
          id: o.id,
          labelAr: String(o.labelAr || o.labelEn || o.id).slice(0, 60),
          labelEn: String(o.labelEn || o.labelAr || o.id).slice(0, 60),
          instructionsAr: String(o.instructionsAr || "").slice(0, 600),
          instructionsEn: String(o.instructionsEn || "").slice(0, 600)
        }))
    : [];
  methods.push({
    id: "manual_transfer",
    kind: "manual",
    channel: "external",
    enabled: manualOptions.length > 0,
    labelAr: "تحويل يدوي (بنكي / حوالة / عملات رقمية)",
    labelEn: "Manual transfer (bank / remittance / crypto)",
    options: manualOptions
  });

  methods.push({
    id: "redeem_code",
    kind: "code",
    channel: "any",
    enabled: env?.REDEEM_CODES_ENABLED !== "false",
    labelAr: "كود تفعيل",
    labelEn: "Activation code"
  });

  return methods;
}
