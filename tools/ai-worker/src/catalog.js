import bundled from "./templates.json" with { type: "json" };

// The template list is dynamic: the Worker reads the same templates.json the app gets from Remote Config,
// published on Pages next to the scene images. Adding a template needs no Worker change.
// The copy in src/templates.json is only the fallback if Pages is unreachable.
const TTL_MS = 5 * 60 * 1000;
const DEFAULT_URL = "https://posely-poses.pages.dev/templates/templates.json";
let cache = null;

export function resetCatalogCache() {
  cache = null;
}

/** Flattens the catalog JSON into a Map of id to { id, name, gender, category, sceneUrl }. */
export function flatten(data) {
  const base = data.scene_base_url || "";
  const map = new Map();
  for (const category of data.categories || []) {
    for (const t of category.templates || []) {
      if (!t.id || !t.scene) continue;
      map.set(t.id, { ...t, category: category.id, sceneUrl: /^https?:/.test(t.scene) ? t.scene : base + t.scene });
    }
  }
  return map;
}

export async function getTemplates(env, fetchImpl = fetch) {
  const now = Date.now();
  if (cache && now - cache.at < TTL_MS) return cache.map;
  try {
    const res = await fetchImpl(env.TEMPLATES_URL || DEFAULT_URL);
    if (res.ok) {
      const map = flatten(await res.json());
      if (map.size > 0) {
        cache = { at: now, map };
        return map;
      }
    }
  } catch {
    // fall through to the last good copy or the bundled one
  }
  return cache ? cache.map : flatten(bundled);
}

export const bundledTemplates = () => flatten(bundled);
