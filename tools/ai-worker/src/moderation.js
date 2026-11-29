// First-layer text check for the free-text "change something" box. Runware's own
// content-safety (blockContent) also checks the prompt and the input photos, so this is
// a cheap extra filter, not the whole defense. A second moderation service for images can be
// plugged into imageLooksUnsafe() later.
const BLOCKED = [
  "nude", "naked", "nsfw", "porn", "sex", "sexy", "topless", "undress", "lingerie", "bikini",
  "breast", "genital", "erotic", "fetish", "kill", "gore", "blood", "swastika", "nazi",
  "child", "kid", "minor", "teen", "underage",
];

export function tweakProblem(text) {
  if (!text) return null;
  if (text.length > 140) return "too_long";
  const norm = text.toLowerCase().normalize("NFKD").replace(/[^a-z\s]/g, " ");
  const words = norm.split(/\s+/);
  for (const w of words) {
    if (BLOCKED.some((b) => w === b || w === b + "s")) return "blocked_text";
  }
  return null;
}

// Hook for a second image-moderation service. Return true to block.
export async function imageLooksUnsafe(_bytes, _env) {
  return false;
}
