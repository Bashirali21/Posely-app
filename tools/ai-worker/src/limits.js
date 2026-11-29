// Daily try counter per device, kept in KV. A try is only used up after a successful,
// unflagged result. The cap lives here (server side) so the app can't raise it.
function dayKey(device) {
  return `u:${device}:${new Date().toISOString().slice(0, 10)}`;
}

export function dailyLimit(env) {
  return Number(env.DAILY_FREE_TRIES || 5);
}

export async function triesLeft(env, device) {
  const used = Number((await env.LIMITS.get(dayKey(device))) || 0);
  return Math.max(0, dailyLimit(env) - used);
}

export async function useTry(env, device) {
  const key = dayKey(device);
  const used = Number((await env.LIMITS.get(key)) || 0);
  await env.LIMITS.put(key, String(used + 1), { expirationTtl: 60 * 60 * 36 });
}

// Simple burst limit: at most `max` calls per minute per device.
export async function burstOk(env, device, max = 6) {
  const key = `b:${device}:${Math.floor(Date.now() / 60000)}`;
  const n = Number((await env.LIMITS.get(key)) || 0);
  if (n >= max) return false;
  await env.LIMITS.put(key, String(n + 1), { expirationTtl: 120 });
  return true;
}
