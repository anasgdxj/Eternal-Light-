export const TIME_ZONE = 'Europe/Istanbul';
export const SLOT_HOURS = Object.freeze({ morning: 8, midday: 14, evening: 20 });
export const CRON_SCHEDULES = Object.freeze(['0 5,11,17 * * *']);

export function getIstanbulSlot(timestamp) {
  const date = new Date(timestamp);
  if (!Number.isFinite(date.getTime())) throw new TypeError('timestamp must be a valid date or epoch value');
  const parts = new Intl.DateTimeFormat('en-CA', {
    timeZone: TIME_ZONE, year: 'numeric', month: '2-digit', day: '2-digit',
    hour: '2-digit', hourCycle: 'h23'
  }).formatToParts(date);
  const value = Object.fromEntries(parts.map(part => [part.type, part.value]));
  const hour = Number(value.hour);
  const slot = Object.entries(SLOT_HOURS).find(([, expected]) => expected === hour)?.[0] ?? null;
  return { localDate: value.year + '-' + value.month + '-' + value.day, hour, slot };
}

export function sortContentByUsage(items) {
  return [...items].sort((a, b) =>
    Number(a.times_used || 0) - Number(b.times_used || 0) ||
    String(a.last_used || '').localeCompare(String(b.last_used || '')) ||
    String(a.id).localeCompare(String(b.id))
  );
}

export function buildPublicationText(post) {
  const parts = [post.title, post.body];
  if (post.source_label) parts.push('📚 المصدر: ' + post.source_label + (post.source_url ? '\n' + post.source_url : ''));
  parts.push('🌿 تطبيق نُور الأَبَد\nhttps://noor-alabad.pages.dev');
  return parts.filter(Boolean).join('\n\n').trim();
}

export function escapeHtml(value) {
  return String(value ?? '').replace(/[&<>"']/g, char => ({
    '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;'
  })[char]);
}
