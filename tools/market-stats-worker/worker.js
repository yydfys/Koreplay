const ENTRY_ID_RE = /^[a-z][a-z0-9-]{0,39}$/;
const VERSION_RE = /^v?[0-9]+(?:\.[0-9]+){0,3}(?:[-+][0-9A-Za-z.-]+)?$/;
const ABI_RE = /^[A-Za-z0-9_-]{1,40}$/;

const GITHUB_OWNER = "ingriddaleusag-dotcom";
const ANDROID_REPO = "Koreplay";
const SITE_REPO = "Koreplay-site";
const PC_REPO = "Koreplay_PC";
const GITHUB_CACHE_TTL_MS = 15 * 60 * 1000;
const EMPTY_REPO_SNAPSHOT = {
  stars: 0,
  forks: 0,
  issues: 0,
  totalDownloads: 0,
  latestTag: "-",
  latestDownloads: 0,
};

function formatCount(value) {
  const n = Number(value) || 0;
  if (n >= 1_000_000) return `${(n / 1_000_000).toFixed(1).replace(/\.0$/, "")}M`;
  if (n >= 1_000) return `${(n / 1_000).toFixed(1).replace(/\.0$/, "")}k`;
  return String(n);
}

function formatComma(value) {
  return (Number(value) || 0).toLocaleString("en-US");
}

function escapeXml(value) {
  return String(value ?? "")
    .replace(/&/g, "&amp;")
    .replace(/</g, "&lt;")
    .replace(/>/g, "&gt;")
    .replace(/"/g, "&quot;")
    .replace(/'/g, "&apos;");
}

function jsonResponse(body, status = 200, cacheSeconds = 0) {
  const headers = {
    "content-type": "application/json; charset=utf-8",
    "access-control-allow-origin": "*",
  };
  if (cacheSeconds > 0) {
    headers["cache-control"] = `public, max-age=${cacheSeconds}`;
  } else {
    headers["cache-control"] = "no-store";
  }
  return new Response(JSON.stringify(body), { status, headers });
}

async function handleHit(request, env) {
  if (request.method !== "POST") {
    return jsonResponse({ error: "method_not_allowed" }, 405);
  }
  let payload;
  try {
    payload = await request.json();
  } catch {
    return jsonResponse({ error: "invalid_json" }, 400);
  }
  const id = typeof payload?.id === "string" ? payload.id.trim() : "";
  const kind = typeof payload?.kind === "string" ? payload.kind.trim() : "";
  const version = typeof payload?.version === "string" ? payload.version.trim() : "";
  const abi = typeof payload?.abi === "string" ? payload.abi.trim() : "";

  if (
    !ENTRY_ID_RE.test(id) ||
    (kind !== "host" && kind !== "plugin") ||
    (version && !VERSION_RE.test(version)) ||
    (abi && !ABI_RE.test(abi))
  ) {
    return jsonResponse({ error: "invalid_payload" }, 400);
  }

  const now = new Date().toISOString();
  await env.DB.prepare(
    `INSERT INTO market_downloads (entry_id, kind, count, updated_at)
     VALUES (?, ?, 1, ?)
     ON CONFLICT(entry_id, kind) DO UPDATE SET
       count = count + 1,
       updated_at = excluded.updated_at`
  )
    .bind(id, kind, now)
    .run();

  return jsonResponse({ ok: true }, 200);
}

async function querySummary(env) {
  const { results } = await env.DB.prepare(
    `SELECT entry_id, kind, count FROM market_downloads`
  ).all();

  let host = 0;
  let plugin = 0;
  const byId = {};
  for (const row of results || []) {
    const count = Number(row.count) || 0;
    if (row.kind === "host") host += count;
    else if (row.kind === "plugin") plugin += count;
    byId[row.entry_id] = (byId[row.entry_id] || 0) + count;
  }
  return { total: host + plugin, host, plugin, byId };
}

async function fetchGitHubJson(path, env) {
  const headers = {
    "user-agent": "koreplay-market-stats-worker",
    accept: "application/vnd.github+json",
  };
  if (env.GITHUB_TOKEN) {
    headers.authorization = `Bearer ${env.GITHUB_TOKEN}`;
  }
  const resp = await fetch(`https://api.github.com/${path}`, { headers });
  if (!resp.ok) {
    throw new Error(`GitHub API ${path} returned ${resp.status}`);
  }
  return resp.json();
}

function parseHumanNumber(text) {
  const s = String(text ?? "").trim().toLowerCase().replace(/,/g, "");
  const match = s.match(/([0-9]+(?:\.[0-9]+)?)\s*([km])?/);
  if (!match) return 0;
  const num = parseFloat(match[1]);
  if (match[2] === "m") return Math.round(num * 1_000_000);
  if (match[2] === "k") return Math.round(num * 1_000);
  return Math.round(num);
}

async function fetchShieldsValue(path) {
  const resp = await fetch(`https://img.shields.io/${path}.json`, {
    headers: { "user-agent": "koreplay-market-stats-worker" },
  });
  if (!resp.ok) throw new Error(`Shields ${path} returned ${resp.status}`);
  const data = await resp.json();
  return String(data?.value ?? data?.message ?? "");
}

async function fetchRepoSnapshotViaShields(repo) {
  const [stars, forks, issues, totalDownloads, latestTag, latestDownloads] = await Promise.all([
    fetchShieldsValue(`github/stars/${GITHUB_OWNER}/${repo}`),
    fetchShieldsValue(`github/forks/${GITHUB_OWNER}/${repo}`),
    fetchShieldsValue(`github/issues/${GITHUB_OWNER}/${repo}`),
    fetchShieldsValue(`github/downloads/${GITHUB_OWNER}/${repo}/total`),
    fetchShieldsValue(`github/v/release/${GITHUB_OWNER}/${repo}`),
    fetchShieldsValue(`github/downloads/${GITHUB_OWNER}/${repo}/latest/total`),
  ]);
  return {
    stars: parseHumanNumber(stars),
    forks: parseHumanNumber(forks),
    issues: parseHumanNumber(issues),
    totalDownloads: parseHumanNumber(totalDownloads),
    latestTag: latestTag || "-",
    latestDownloads: parseHumanNumber(latestDownloads),
  };
}

async function fetchRepoSnapshot(repo, env) {
  try {
    const [info, releases] = await Promise.all([
      fetchGitHubJson(`repos/${GITHUB_OWNER}/${repo}`, env),
      fetchGitHubJson(`repos/${GITHUB_OWNER}/${repo}/releases?per_page=100`, env),
    ]);
    let totalDownloads = 0;
    let latestTag = "-";
    let latestDownloads = 0;
    for (const rel of releases || []) {
      const relDownloads = (rel.assets || []).reduce(
        (sum, asset) => sum + (Number(asset.download_count) || 0),
        0
      );
      totalDownloads += relDownloads;
      if (latestTag === "-" && !rel.draft && !rel.prerelease && rel.tag_name) {
        latestTag = rel.tag_name;
        latestDownloads = relDownloads;
      }
    }
    return {
      stars: Number(info.stargazers_count) || 0,
      forks: Number(info.forks_count) || 0,
      issues: Number(info.open_issues_count) || 0,
      totalDownloads,
      latestTag,
      latestDownloads,
    };
  } catch {
    return fetchRepoSnapshotViaShields(repo);
  }
}

async function fetchRepoSnapshotSafe(repo, env, fallback) {
  try {
    return await fetchRepoSnapshot(repo, env);
  } catch {
    return fallback || { ...EMPTY_REPO_SNAPSHOT };
  }
}

async function getGitHubSnapshot(env) {
  const now = Date.now();
  let cached = null;
  try {
    const row = await env.DB.prepare(
      `SELECT payload, updated_at FROM github_cache WHERE cache_key = 'ecosystem'`
    ).first();
    if (row?.payload) {
      cached = { data: JSON.parse(row.payload), updatedAt: Number(row.updated_at) || 0 };
      if (now - cached.updatedAt < GITHUB_CACHE_TTL_MS && cached.data?.pc) {
        return cached.data;
      }
    }
  } catch {
    // Table may not exist yet or transient read error; continue to live fetch.
  }

  const prev = cached?.data || {};
  const [android, site, pc] = await Promise.all([
    fetchRepoSnapshotSafe(ANDROID_REPO, env, prev.android),
    fetchRepoSnapshotSafe(SITE_REPO, env, prev.site),
    fetchRepoSnapshotSafe(PC_REPO, env, prev.pc),
  ]);
  const fresh = {
    android,
    site,
    pc,
    syncedAt: new Date(now).toISOString().slice(0, 16).replace("T", " ") + " UTC",
  };
  try {
    await env.DB.prepare(
      `INSERT INTO github_cache (cache_key, payload, updated_at)
       VALUES ('ecosystem', ?, ?)
       ON CONFLICT(cache_key) DO UPDATE SET
         payload = excluded.payload,
         updated_at = excluded.updated_at`
    )
      .bind(JSON.stringify(fresh), now)
      .run();
  } catch {
    // Ignore cache write errors.
  }
  return fresh;
}

function renderRepoCardSvg({ repo, theme, gh, market }) {
  const isSite = repo === "site";
  const isPc = repo === "pc";
  const isLight = theme === "light";
  const c = isLight
    ? {
        canvasStart: "#F6F7FA",
        canvasEnd: "#EFF2F7",
        outerBorder: "#DDE2EC",
        dotColor: "#94A3B8",
        dotOpacity: "0.18",
        cardStart: "#FFFFFF",
        cardEnd: "#FBFCFE",
        cardBorderTop: "#FFFFFF",
        cardBorder: "#E2E7F0",
        divider: "#EDF0F5",
        chipBg: "#FFFFFF",
        chipBorder: "#DFE5EF",
        chipText: "#334155",
        iconBg: "#F1F4FB",
        iconBorder: "#E2E8F5",
        iconStroke: "#2F45FF",
        textPrimary: "#0F172A",
        textSecondary: "#475569",
        textMuted: "#64748B",
        accent: "#2F45FF",
        segPrimary: "#2F45FF",
        segSecondary: "#0D9488",
        segMuted: "#CBD5E1",
        trackBg: "#E8EDF5",
        shadowOpacity: "0.06",
      }
    : {
        canvasStart: "#0B0D12",
        canvasEnd: "#10131A",
        outerBorder: "#232836",
        dotColor: "#64748B",
        dotOpacity: "0.16",
        cardStart: "#171B24",
        cardEnd: "#12151D",
        cardBorderTop: "#333B4F",
        cardBorder: "#222736",
        divider: "#202533",
        chipBg: "#171B24",
        chipBorder: "#272D3D",
        chipText: "#CBD5E1",
        iconBg: "#1D2333",
        iconBorder: "#2B3347",
        iconStroke: "#6B8AFF",
        textPrimary: "#F8FAFC",
        textSecondary: "#CBD5E1",
        textMuted: "#8490A5",
        accent: "#5B7CFA",
        segPrimary: "#5B7CFA",
        segSecondary: "#2DD4BF",
        segMuted: "#334155",
        trackBg: "#222736",
        shadowOpacity: "0.35",
      };

  const stat = isPc ? gh.pc || EMPTY_REPO_SNAPSHOT : isSite ? gh.site : gh.android;
  const repoTitle = isPc ? "Koreplay PC" : isSite ? "Koreplay-site" : "Koreplay";
  const barTotal = 292;

  const starText = stat.stars >= 1000 ? formatCount(stat.stars) : formatComma(stat.stars);
  const forkText = stat.forks >= 1000 ? formatCount(stat.forks) : formatComma(stat.forks);
  const issueText = formatComma(stat.issues);

  let heroValue = "";
  let heroUnit = "";
  let barSeg1Width = 0;
  let barSeg2Width = 0;
  let legend1 = "";
  let legend2 = "";
  let legend2Color = c.segSecondary;
  const card2Icon = `<path d="M404 83.5l6.5 3.5v7l-6.5 3.5-6.5-3.5v-7l6.5-3.5zM404 90.5v7m0-7l6.5-3.5M404 90.5l-6.5-3.5" fill="none" stroke="${c.iconStroke}" stroke-width="1.45" stroke-linecap="round" stroke-linejoin="round" />`;
  let card2Title = "应用内插件市场";
  let card2Big = formatCount(market.total);
  let card2SubLeftLabel = "本体更新";
  let card2SubLeftVal = formatCount(market.host);
  let card2SubRightLabel = "插件安装";
  let card2SubRightVal = formatCount(market.plugin);

  if (isPc) {
    const totalDl = stat.totalDownloads;
    const latestDl = stat.latestDownloads;
    heroValue = formatCount(totalDl);
    heroUnit = "All Releases";
    const safeTotal = Math.max(1, totalDl);
    barSeg1Width = totalDl > 0 ? Math.max(12, Math.round((barTotal * (totalDl - latestDl)) / safeTotal)) : 0;
    barSeg2Width = totalDl > 0 && latestDl > 0 ? Math.max(8, barTotal - barSeg1Width) : 0;
    if (barSeg1Width + barSeg2Width > barTotal) barSeg1Width = barTotal - barSeg2Width;
    legend1 = `历史版本 ${formatCount(Math.max(0, totalDl - latestDl))}`;
    legend2 = `最新版本 ${formatCount(latestDl)}`;
    card2Title = "最新版本下载";
    card2Big = formatCount(latestDl);
    card2SubLeftLabel = "当前版本";
    card2SubLeftVal = stat.latestTag;
    card2SubRightLabel = "";
    card2SubRightVal = "";
  } else if (isSite) {
    const totalDl = stat.totalDownloads;
    const latestDl = stat.latestDownloads;
    heroValue = formatCount(totalDl);
    heroUnit = "All Releases";
    const safeTotal = Math.max(1, totalDl);
    barSeg1Width = totalDl > 0 ? Math.max(12, Math.round((barTotal * (totalDl - latestDl)) / safeTotal)) : 0;
    barSeg2Width = totalDl > 0 && latestDl > 0 ? Math.max(8, barTotal - barSeg1Width) : 0;
    if (barSeg1Width + barSeg2Width > barTotal) barSeg1Width = barTotal - barSeg2Width;
    legend1 = `历史版本 ${formatCount(Math.max(0, totalDl - latestDl))}`;
    legend2 = `最新版本 ${formatCount(latestDl)}`;
  } else {
    const relDl = stat.totalDownloads;
    const mktDl = market.total;
    const totalDl = relDl + mktDl;
    heroValue = formatCount(totalDl);
    heroUnit = "Releases + 市场";
    const safeTotal = Math.max(1, totalDl);
    barSeg2Width = mktDl > 0 ? Math.max(8, Math.round((barTotal * mktDl) / safeTotal)) : 0;
    barSeg1Width = totalDl > 0 ? Math.max(0, barTotal - barSeg2Width) : 0;
    legend1 = `Releases ${formatCount(relDl)}`;
    legend2 = `插件市场 ${formatCount(mktDl)}`;
  }

  const tagChipWidth = Math.max(132, 68 + String(stat.latestTag).length * 7.4);
  const tagChipX = Math.round(816 - tagChipWidth);
  const tagChipCenter = Math.round(tagChipX + tagChipWidth / 2);

  return `<svg xmlns="http://www.w3.org/2000/svg" width="840" height="244" viewBox="0 0 840 244" role="img" aria-label="${escapeXml(repoTitle)} 实时数据概览">
  <defs>
    <linearGradient id="canvasBg" x1="0%" y1="0%" x2="100%" y2="100%">
      <stop offset="0%" stop-color="${c.canvasStart}" />
      <stop offset="100%" stop-color="${c.canvasEnd}" />
    </linearGradient>
    <linearGradient id="cardBg" x1="0%" y1="0%" x2="0%" y2="100%">
      <stop offset="0%" stop-color="${c.cardStart}" />
      <stop offset="100%" stop-color="${c.cardEnd}" />
    </linearGradient>
    <linearGradient id="cardStroke" x1="0%" y1="0%" x2="0%" y2="100%">
      <stop offset="0%" stop-color="${c.cardBorderTop}" />
      <stop offset="35%" stop-color="${c.cardBorder}" />
      <stop offset="100%" stop-color="${c.cardBorder}" />
    </linearGradient>
    <pattern id="dotGrid" width="20" height="20" patternUnits="userSpaceOnUse">
      <circle cx="10" cy="10" r="1" fill="${c.dotColor}" fill-opacity="${c.dotOpacity}" />
    </pattern>
    <filter id="cardShadow" x="-8%" y="-8%" width="116%" height="124%">
      <feDropShadow dx="0" dy="4" stdDeviation="6" flood-color="#000000" flood-opacity="${c.shadowOpacity}" />
    </filter>
    <clipPath id="outerClip">
      <rect x="0.5" y="0.5" width="839" height="243" rx="18" />
    </clipPath>
    <clipPath id="barClip">
      <rect x="44" y="160" width="${barTotal}" height="6" rx="3" />
    </clipPath>
    <style>
      .sans { font-family: -apple-system, BlinkMacSystemFont, 'Segoe UI', 'PingFang SC', 'Hiragino Sans GB', 'Microsoft YaHei', sans-serif; }
      .mono { font-family: ui-monospace, SFMono-Regular, 'SF Mono', Menlo, Consolas, monospace; }
    </style>
  </defs>

  <g clip-path="url(#outerClip)">
    <!-- Subtle Architectural Canvas -->
    <rect x="0" y="0" width="840" height="244" fill="url(#canvasBg)" />
    <rect x="0" y="0" width="840" height="244" fill="url(#dotGrid)" />

    <!-- Top Header Row -->
    <rect x="24" y="21" width="8" height="20" rx="4" fill="${c.accent}" />
    <text x="41" y="36" class="sans" font-size="15.5" font-weight="700" letter-spacing="-0.2" fill="${c.textPrimary}">${escapeXml(repoTitle)}<tspan dx="12" font-size="12.5" font-weight="500" fill="${c.textMuted}">实时数据概览</tspan></text>

    <!-- Latest Release Spec Chip -->
    <rect x="${tagChipX}" y="19" width="${Math.round(tagChipWidth)}" height="24" rx="12" fill="${c.chipBg}" stroke="${c.chipBorder}" />
    <text x="${tagChipCenter}" y="34.5" text-anchor="middle" class="sans" font-size="11" font-weight="500" fill="${c.textMuted}">Latest<tspan dx="6" class="mono" font-weight="600" fill="${c.chipText}">${escapeXml(stat.latestTag)}</tspan></text>

    <!-- Card 1 (Hero): Total Downloads -->
    <g filter="url(#cardShadow)">
      <rect x="24" y="58" width="332" height="162" rx="14" fill="url(#cardBg)" stroke="url(#cardStroke)" stroke-width="1" />
    </g>
    <rect x="44" y="76" width="28" height="28" rx="8" fill="${c.iconBg}" stroke="${c.iconBorder}" />
    <path d="M58 84v9m0 0l-3.5-3.5M58 93l3.5-3.5M52.5 96.5h11" fill="none" stroke="${c.iconStroke}" stroke-width="1.6" stroke-linecap="round" stroke-linejoin="round" />
    <text x="82" y="94.5" class="sans" font-size="13" font-weight="600" fill="${c.textSecondary}">累计下载</text>

    <text x="44" y="143" class="sans" font-size="38" font-weight="700" letter-spacing="-1.2" fill="${c.textPrimary}">${escapeXml(heroValue)}<tspan dx="10" dy="-1" font-size="12" font-weight="500" letter-spacing="0" fill="${c.textMuted}">${escapeXml(heroUnit)}</tspan></text>

    <!-- Precision Segmented Bar -->
    <rect x="44" y="160" width="${barTotal}" height="6" rx="3" fill="${c.trackBg}" />
    <g clip-path="url(#barClip)">
      <rect x="44" y="160" width="${barSeg1Width}" height="6" fill="${c.segPrimary}" />
      <rect x="${44 + barSeg1Width}" y="160" width="${barSeg2Width}" height="6" fill="${legend2Color}" />
    </g>

    <!-- Clean Legend -->
    <circle cx="48" cy="191" r="3" fill="${c.segPrimary}" />
    <text x="57" y="195" class="sans" font-size="11.5" fill="${c.textSecondary}">${escapeXml(legend1)}</text>
    <circle cx="196" cy="191" r="3" fill="${legend2Color}" />
    <text x="205" y="195" class="sans" font-size="11.5" fill="${c.textSecondary}">${escapeXml(legend2)}</text>

    <!-- Card 2: Market (Android) or Latest Release (Site) -->
    <g filter="url(#cardShadow)">
      <rect x="370" y="58" width="216" height="162" rx="14" fill="url(#cardBg)" stroke="url(#cardStroke)" stroke-width="1" />
    </g>
    <rect x="390" y="76" width="28" height="28" rx="8" fill="${c.iconBg}" stroke="${c.iconBorder}" />
    ${card2Icon}
    <text x="428" y="94.5" class="sans" font-size="13" font-weight="600" fill="${c.textSecondary}">${escapeXml(card2Title)}</text>

    <text x="390" y="143" class="sans" font-size="38" font-weight="700" letter-spacing="-1.2" fill="${c.textPrimary}">${escapeXml(card2Big)}</text>

    <line x1="390" y1="162" x2="566" y2="162" stroke="${c.divider}" stroke-width="1" />
    <text x="390" y="182" class="sans" font-size="11" fill="${c.textMuted}">${escapeXml(card2SubLeftLabel)}</text>
    <text x="390" y="201" class="mono" font-size="14" font-weight="600" fill="${c.textPrimary}">${escapeXml(card2SubLeftVal)}</text>
    ${
      card2SubRightLabel
        ? `<text x="484" y="182" class="sans" font-size="11" fill="${c.textMuted}">${escapeXml(card2SubRightLabel)}</text>
    <text x="484" y="201" class="mono" font-size="14" font-weight="600" fill="${c.textPrimary}">${escapeXml(card2SubRightVal)}</text>`
        : ""
    }

    <!-- Card 3: Community -->
    <g filter="url(#cardShadow)">
      <rect x="600" y="58" width="216" height="162" rx="14" fill="url(#cardBg)" stroke="url(#cardStroke)" stroke-width="1" />
    </g>
    <rect x="620" y="76" width="28" height="28" rx="8" fill="${c.iconBg}" stroke="${c.iconBorder}" />
    <path d="M634 83.2l2.1 4.3 4.7.7-3.4 3.3.8 4.7-4.2-2.2-4.2 2.2.8-4.7-3.4-3.3 4.7-.7z" fill="none" stroke="${c.iconStroke}" stroke-width="1.5" stroke-linecap="round" stroke-linejoin="round" />
    <text x="658" y="94.5" class="sans" font-size="13" font-weight="600" fill="${c.textSecondary}">社区关注</text>

    <text x="620" y="143" class="sans" font-size="38" font-weight="700" letter-spacing="-1.2" fill="${c.textPrimary}">${escapeXml(starText)}<tspan dx="8" dy="-1" font-size="12" font-weight="500" letter-spacing="0" fill="${c.textMuted}">Stars</tspan></text>

    <line x1="620" y1="162" x2="796" y2="162" stroke="${c.divider}" stroke-width="1" />
    <text x="620" y="182" class="sans" font-size="11" fill="${c.textMuted}">Forks</text>
    <text x="620" y="201" class="mono" font-size="14" font-weight="600" fill="${c.textPrimary}">${escapeXml(forkText)}</text>

    <text x="714" y="182" class="sans" font-size="11" fill="${c.textMuted}">Issues</text>
    <text x="714" y="201" class="mono" font-size="14" font-weight="600" fill="${c.textPrimary}">${escapeXml(issueText)}</text>
  </g>

  <!-- Crisp Outer Border -->
  <rect x="0.5" y="0.5" width="839" height="243" rx="18" fill="none" stroke="${c.outerBorder}" stroke-width="1" />
</svg>`;
}

async function handleBadge(url, env) {
  const summary = await querySummary(env);
  const id = url.searchParams.get("id")?.trim();
  const metric = url.searchParams.get("metric")?.trim() || "total";

  if (id) {
    if (!ENTRY_ID_RE.test(id)) return jsonResponse({ error: "invalid_id" }, 400);
    return jsonResponse(
      {
        schemaVersion: 1,
        label: url.searchParams.get("label") || id,
        message: formatCount(summary.byId[id] || 0),
        color: url.searchParams.get("color") || "14b8a6",
      },
      200,
      300
    );
  }

  if (metric === "host") {
    return jsonResponse(
      {
        schemaVersion: 1,
        label: url.searchParams.get("label") || "Host Updates",
        message: formatCount(summary.host),
        color: url.searchParams.get("color") || "0ea5e9",
      },
      200,
      300
    );
  }

  if (metric === "plugin") {
    return jsonResponse(
      {
        schemaVersion: 1,
        label: url.searchParams.get("label") || "Plugin Installs",
        message: formatCount(summary.plugin),
        color: url.searchParams.get("color") || "8b5cf6",
      },
      200,
      300
    );
  }

  return jsonResponse(
    {
      schemaVersion: 1,
      label: url.searchParams.get("label") || "Plugin Market",
      message: formatCount(summary.total),
      color: url.searchParams.get("color") || "14b8a6",
    },
    200,
    300
  );
}

async function handleCard(url, env) {
  const theme = url.searchParams.get("theme") === "light" ? "light" : "dark";
  const repoParam = url.searchParams.get("repo");
  const repo = repoParam === "site" ? "site" : repoParam === "pc" ? "pc" : "android";
  const [gh, market] = await Promise.all([getGitHubSnapshot(env), querySummary(env)]);
  const svg = renderRepoCardSvg({ repo, theme, gh, market });
  return new Response(svg, {
    status: 200,
    headers: {
      "content-type": "image/svg+xml; charset=utf-8",
      "cache-control": "public, max-age=300",
      "access-control-allow-origin": "*",
    },
  });
}

export default {
  async fetch(request, env) {
    const url = new URL(request.url);
    if (request.method === "OPTIONS") {
      return new Response(null, {
        status: 204,
        headers: {
          "access-control-allow-origin": "*",
          "access-control-allow-methods": "GET, POST, OPTIONS",
          "access-control-allow-headers": "content-type",
        },
      });
    }
    if (url.pathname === "/hit") return handleHit(request, env);
    if (url.pathname === "/badge") return handleBadge(url, env);
    if (url.pathname === "/stats") return jsonResponse(await querySummary(env), 200, 60);
    if (url.pathname === "/card.svg") return handleCard(url, env);
    return jsonResponse({ error: "not_found" }, 404);
  },
};
