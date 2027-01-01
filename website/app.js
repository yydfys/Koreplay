// Koreplay Official Website — Theatrical Cinema Runtime
// Android open-source repo: ingriddaleusag-dotcom/Koreplay (888 Stars unlocks PC source)
// Public site & desktop releases repo: ingriddaleusag-dotcom/Koreplay-site

const ANDROID_REPO = "ingriddaleusag-dotcom/Koreplay";
const SITE_REPO = "ingriddaleusag-dotcom/Koreplay-site";
const PC_UNLOCK_GOAL = 888;

const LINKS = {
  pcReleases: `https://github.com/${SITE_REPO}/releases`,
  apiSiteReleases: `https://api.github.com/repos/${SITE_REPO}/releases?per_page=10`,
  androidRepo: `https://github.com/${ANDROID_REPO}`,
  androidReleases: `https://github.com/${ANDROID_REPO}/releases`,
  androidLatestRelease: `https://github.com/${ANDROID_REPO}/releases/latest`,
  androidIssues: `https://github.com/${ANDROID_REPO}/issues`,
};

const HERO_FILMS = [
  {
    name: "Sintel",
    logo: "./assets/cinema/logo-sintel.webp",
    spec: "4K · 10-bit HDR · 杜比视界",
  },
  {
    name: "Charge",
    logo: "./assets/cinema/logo-charge.webp",
    spec: "4K · HDR10 · Anime4K 画质增强",
  },
  {
    name: "Tears of Steel",
    logo: "./assets/cinema/logo-tos.webp",
    spec: "4K · 蓝光原盘 · AI 双语字幕",
  },
  {
    name: "Spring",
    logo: "./assets/cinema/logo-spring.webp",
    spec: "4K · 跨源续播 · Trakt 追更",
  },
];

const TMDB_FILMS = [
  {
    name: "Sintel",
    seam: "#230f0a",
    bg: "./assets/cinema/hero-sintel.webp",
    poster: "./assets/cinema/p-sintel.webp",
    logo: "./assets/cinema/logo-sintel.webp",
    countryGenre: "荷兰　•　奇幻　•　冒险",
    cert: "PG-13",
    runtime: "2010 · 14分钟",
    desc: "孤身踏上旅途的少女辛特尔救下一只受伤幼龙并相依为命；幼龙被巨龙掳走后，她翻越雪山荒漠踏上漫长寻觅之路。",
    db: "8.6", dbV: "48.2K votes",
    imdb: "7.5", imdbV: "14.6K votes",
    trakt: "81", traktV: "3.8K votes",
    tmdb: "76", tmdbV: "2.1K votes",
    lb: "3.8", lbV: "9.4K votes",
    rt: "92", rtV: "184 votes",
    pop: "89", popV: "6.2K votes",
    genres: ["奇幻", "冒险", "动作"],
  },
  {
    name: "Charge",
    seam: "#0c1a24",
    bg: "./assets/cinema/hero-charge.webp",
    poster: "./assets/cinema/p-charge.webp",
    logo: "./assets/cinema/logo-charge.webp",
    countryGenre: "荷兰　•　科幻　•　动作",
    cert: "PG-13",
    runtime: "2022 · 4分钟",
    desc: "在能源枯竭的近未来废土，年迈的潜行者孤身闯入重兵把守的电池工厂，与巡逻机甲展开分秒必争的生死周旋。",
    db: "8.2", dbV: "12.4K votes",
    imdb: "7.3", imdbV: "4.1K votes",
    trakt: "82", traktV: "1.9K votes",
    tmdb: "78", tmdbV: "1.4K votes",
    lb: "3.7", lbV: "5.1K votes",
    rt: "90", rtV: "96 votes",
    pop: "86", popV: "3.1K votes",
    genres: ["科幻", "动作", "短片"],
  },
  {
    name: "Tears of Steel",
    seam: "#14191f",
    bg: "./assets/cinema/hero-tos.webp",
    poster: "./assets/cinema/p-tos.webp",
    logo: "./assets/cinema/logo-tos.webp",
    countryGenre: "荷兰　•　科幻　•　剧情",
    cert: "PG-13",
    runtime: "2012 · 12分钟",
    desc: "阿姆斯特丹沦陷于失控机械军团四十年后，幸存的科学家们试图借助一段尘封记忆，改写人类与机械决裂的那一天。",
    db: "7.8", dbV: "19.5K votes",
    imdb: "6.4", imdbV: "6.8K votes",
    trakt: "75", traktV: "2.6K votes",
    tmdb: "71", tmdbV: "1.9K votes",
    lb: "3.2", lbV: "4.7K votes",
    rt: "84", rtV: "112 votes",
    pop: "80", popV: "2.9K votes",
    genres: ["科幻", "实拍", "剧情"],
  },
  {
    name: "Spring",
    seam: "#101c24",
    bg: "./assets/cinema/hero-spring.webp",
    poster: "./assets/cinema/p-spring.webp",
    logo: "./assets/cinema/logo-spring.webp",
    countryGenre: "荷兰　•　动画　•　奇幻",
    cert: "G",
    runtime: "2019 · 8分钟",
    desc: "牧羊少女春与忠犬穿过终年迷雾笼罩的山谷，面对沉睡的远古巨灵，用约定唤醒冰封大地的下一个春天。",
    db: "8.7", dbV: "31.0K votes",
    imdb: "7.7", imdbV: "8.9K votes",
    trakt: "86", traktV: "4.2K votes",
    tmdb: "82", tmdbV: "2.4K votes",
    lb: "4.0", lbV: "11.2K votes",
    rt: "95", rtV: "208 votes",
    pop: "93", popV: "7.5K votes",
    genres: ["动画", "奇幻", "治愈"],
  },
];

const PLUGINS_META = {
  ui: { name: "界面插件", kind: "ui", desc: "主界面模块；仅本体时以文件管理模式启动" },
  media3: { name: "Media3 播放器", kind: "player", desc: "基于 ExoPlayer 与杜比视界组件，短剧与听书首选内核" },
  ijk: { name: "IJK 播放器", kind: "player", desc: "基于 IjkPlayer，适合补充特殊格式兼容" },
  java: { name: "Java 运行时", kind: "runtime", desc: "运行 JAR 爬虫等 Java 接口扩展" },
  quickjs: { name: "QuickJS 运行时", kind: "runtime", desc: "轻量级 JavaScript 脚本接口运行环境" },
  python: { name: "Python 运行时", kind: "runtime", desc: "运行 Python 3.10 编写的自定义站源" },
  node: { name: "Node.js 运行时", kind: "runtime", desc: "支持 index.js.md5 接口与本地 Node 项目" },
  zhuiju: { name: "追剧扩展", kind: "extension", desc: "推荐、追更周历、剧评与 Trakt 双向同步" },
  download: { name: "离线下载", kind: "extension", desc: "按剧集和画质缓存视频，支持多任务并发、多线程加速、边下边播与空间管理" },
  novel: { name: "小说扩展", kind: "extension", desc: "仿真翻页、3D 实木书架、TTS 朗读与分章离线下载" },
  comic: { name: "漫画扩展", kind: "extension", desc: "条漫与横屏双页页漫、并发预取与整话离线缓存" },
  audio: { name: "听书扩展", kind: "extension", desc: "黑胶沉浸播放页、跨页面悬浮条与音频离线下载" },
  nodeprojects: { name: "Node.js 项目管理器", kind: "extension", desc: "导入本地项目、安装依赖、进程托管与实时日志" },
};

const GROUPS = [
  { kind: "ui", title: "界面", note: "必需" },
  { kind: "player", title: "播放内核", note: "至少安装一个" },
  { kind: "runtime", title: "脚本运行时", note: "按所用接口选择" },
  { kind: "extension", title: "扩展插件", note: "按需安装" },
];

const EXP_GROUPS = {
  appearance: [
    { label: "主题与外观", src: "./assets/screens/appearance.webp", alt: "Koreplay 主题与外观设置截图" },
    { label: "底部导航栏", src: "./assets/screens/navigation.webp", alt: "Koreplay 底部导航栏设置截图" },
  ],
  playback: [
    { label: "播放设置", src: "./assets/screens/player-settings.webp", alt: "Koreplay 播放与解码设置截图" },
    { label: "弹幕外观", src: "./assets/screens/danmaku.webp", alt: "Koreplay 弹幕外观定制截图" },
  ],
  storage: [
    { label: "存储与缓存", src: "./assets/screens/storage.webp", alt: "Koreplay 存储与缓存统计截图" },
    { label: "设置中心", src: "./assets/screens/settings.webp", alt: "Koreplay 设置中心截图" },
  ],
};

const READING_NOTES = {
  novel: "支持仿真 3D 卷页、覆盖、平移与上下滚动翻页，提供 3D 实木书架、字体与背景定制、系统 TTS 朗读及分章离线下载。",
  comic: "支持条漫与横屏双页阅读、双指无级缩放、下一话预热及并发预取，自动透传章节请求头与代理配置。",
  audio: "提供黑胶沉浸播放页与跨页面悬浮播放条，支持后台播放、倍速控制、定时关闭、断点续听与离线缓存。",
};

const ABI_KEY = "koreplay.abi";
const STAR_CACHE_PREFIX = "koreplay.star.";
const PC_CACHE_KEY = "koreplay.pub.pc.v1";

const reducedMotion = () => matchMedia("(prefers-reduced-motion: reduce)").matches;

const store = {
  get(key) {
    try { return localStorage.getItem(key); } catch (_) { return null; }
  },
  set(key, val) {
    try { localStorage.setItem(key, val); } catch (_) { /* ignore */ }
  },
  getJson(key, maxAge) {
    try {
      const raw = localStorage.getItem(key);
      if (!raw) return null;
      const obj = JSON.parse(raw);
      if (!obj || (maxAge != null && Date.now() - obj.ts > maxAge)) return null;
      return obj.data;
    } catch (_) {
      return null;
    }
  },
  setJson(key, data) {
    try { localStorage.setItem(key, JSON.stringify({ ts: Date.now(), data })); } catch (_) { /* ignore */ }
  },
};

const state = {
  os: detectOS(),
  abi: store.get(ABI_KEY) === "armeabi-v7a" ? "armeabi-v7a" : "arm64-v8a",
  manifest: null,
  manifestError: "",
};

/* ==========================================================================
   Utilities
   ========================================================================== */

function detectOS() {
  const ua = navigator.userAgent || "";
  const plat = navigator.userAgentData?.platform || navigator.platform || "";
  if (/Android/i.test(ua)) return "android";
  if (/Win/i.test(plat) || /Windows/i.test(ua)) return "windows";
  if (/Mac|iPhone|iPad/i.test(plat) || /Mac OS X/i.test(ua)) return "macos";
  if (/Linux/i.test(plat) || /Linux/i.test(ua)) return "linux";
  return "windows";
}

function formatSize(bytes) {
  if (!Number.isFinite(bytes) || bytes <= 0) return "";
  if (bytes < 1024 * 1024) return `${Math.max(1, Math.round(bytes / 1024))} KB`;
  return `${(bytes / (1024 * 1024)).toFixed(1)} MB`;
}

function formatDate(iso) {
  const d = new Date(iso);
  if (Number.isNaN(d.getTime())) return "";
  return `${d.getFullYear()} 年 ${d.getMonth() + 1} 月 ${d.getDate()} 日`;
}

let toastTimer = 0;
function toast(msg) {
  const node = document.getElementById("toast");
  if (!node) return;
  node.textContent = msg;
  node.classList.add("is-visible");
  clearTimeout(toastTimer);
  toastTimer = setTimeout(() => node.classList.remove("is-visible"), 1900);
}

async function copyText(text, msg = "已复制") {
  try {
    await navigator.clipboard.writeText(text);
    toast(msg);
  } catch (_) {
    toast("无法访问剪贴板，请手动复制");
  }
}

function el(tag, attrs, ...children) {
  const node = document.createElement(tag);
  if (attrs) {
    for (const [k, v] of Object.entries(attrs)) {
      if (v == null || v === false) continue;
      if (k === "class") node.className = v;
      else if (k.startsWith("on") && typeof v === "function") node.addEventListener(k.slice(2).toLowerCase(), v);
      else if (v === true) node.setAttribute(k, "");
      else node.setAttribute(k, String(v));
    }
  }
  for (const child of children.flat(Infinity)) {
    if (child == null || child === false) continue;
    node.append(child instanceof Node ? child : document.createTextNode(String(child)));
  }
  return node;
}

/* ==========================================================================
   Adaptive Navigation (Dark Cinema → White Gallery) & Reveals
   ========================================================================== */

function initNav() {
  const nav = document.getElementById("site-nav");
  const btn = document.getElementById("menu-btn");
  const menu = document.getElementById("mobile-menu");
  const lightStart = document.getElementById("experience");
  const darkEnd = document.querySelector(".closing-poster");

  const onScroll = () => {
    if (!nav) return;
    nav.classList.toggle("is-scrolled", window.scrollY > 18);
    if (lightStart && darkEnd) {
      const top = lightStart.getBoundingClientRect().top;
      const endTop = darkEnd.getBoundingClientRect().top;
      nav.classList.toggle("is-light", top <= 56 && endTop > 56);
    }
  };
  onScroll();
  window.addEventListener("scroll", onScroll, { passive: true });
  window.addEventListener("resize", onScroll, { passive: true });

  if (btn && menu) {
    const toggle = (open) => {
      menu.hidden = !open;
      btn.setAttribute("aria-expanded", String(open));
    };
    btn.addEventListener("click", () => toggle(menu.hidden));
    menu.querySelectorAll("a").forEach((a) => a.addEventListener("click", () => toggle(false)));
    document.addEventListener("keydown", (e) => {
      if (e.key === "Escape" && !menu.hidden) toggle(false);
    });
  }

  const links = [...document.querySelectorAll(".nav-links a[href^='#']")];
  const pairs = links.map((a) => ({ a, sec: document.querySelector(a.getAttribute("href")) })).filter((x) => x.sec);
  if ("IntersectionObserver" in window && pairs.length) {
    const spy = new IntersectionObserver(
      (entries) => {
        for (const entry of entries) {
          if (!entry.isIntersecting) continue;
          pairs.forEach((p) => p.a.classList.toggle("is-active", p.sec === entry.target));
        }
      },
      { rootMargin: "-32% 0px -56% 0px" },
    );
    pairs.forEach((p) => spy.observe(p.sec));
  }
}

function revealIn(root) {
  if (!root) return;
  if (root.classList?.contains("reveal")) root.classList.add("is-visible");
  root.querySelectorAll?.(".reveal").forEach((n) => n.classList.add("is-visible"));
}

function initReveals() {
  const nodes = [...document.querySelectorAll(".reveal")];
  if (reducedMotion() || !("IntersectionObserver" in window)) {
    document.body.classList.add("is-ready");
    nodes.forEach((n) => n.classList.add("is-visible"));
    return;
  }

  // Trigger Hero staggered entrance on next paint
  requestAnimationFrame(() => {
    requestAnimationFrame(() => document.body.classList.add("is-ready"));
  });

  // Infuse-style visible-in-viewport fade-up trigger (fires inside viewport so the dissolve is clearly felt)
  const io = new IntersectionObserver(
    (entries) => {
      for (const entry of entries) {
        if (!entry.isIntersecting) continue;
        entry.target.classList.add("is-visible");
        io.unobserve(entry.target);
      }
    },
    { threshold: 0.06, rootMargin: "0px 0px -72px 0px" },
  );
  nodes.forEach((n) => io.observe(n));

  // Ensure elements scrolled past on fast scroll or anchor jumps never remain hidden
  const revealPassed = () => {
    for (const n of nodes) {
      if (n.classList.contains("is-visible")) continue;
      const r = n.getBoundingClientRect();
      if (r.top < window.innerHeight - 50) {
        n.classList.add("is-visible");
        io.unobserve(n);
      }
    }
  };
  window.addEventListener("scroll", revealPassed, { passive: true });
  setTimeout(revealPassed, 120);

  document.querySelectorAll('a[href^="#"]').forEach((a) => {
    a.addEventListener("click", () => {
      const id = a.getAttribute("href");
      if (id && id.length > 1) revealIn(document.querySelector(id));
      setTimeout(revealPassed, 260);
    });
  });
}

/* ==========================================================================
   Cinematic Hero Scroll Dissolve (Apple TV × Infuse Smooth Fade-Out)
   ========================================================================== */

function initHeroScrollFade() {
  if (reducedMotion()) return;
  const hero = document.getElementById("top");
  const backdrop = hero?.querySelector(".hero-backdrop");
  const fg = document.getElementById("hero-foreground");
  if (!hero || !backdrop || !fg) return;

  let raf = 0;
  const update = () => {
    raf = 0;
    const h = hero.offsetHeight || 800;
    const progress = Math.min(1, Math.max(0, window.scrollY / (h * 0.78)));
    backdrop.style.opacity = String((1 - progress * 0.68).toFixed(3));
    backdrop.style.transform = `scale(${(1 + progress * 0.055).toFixed(4)})`;
    fg.style.opacity = String((1 - progress * 0.92).toFixed(3));
    fg.style.transform = `translate3d(0, ${(-progress * 34).toFixed(1)}px, 0)`;
  };

  window.addEventListener(
    "scroll",
    () => {
      if (!raf) raf = requestAnimationFrame(update);
    },
    { passive: true },
  );
}

/* ==========================================================================
   Interactive Multi-Device TMDB Detail Showcase
   ========================================================================== */

function initTmdbShowcase() {
  const stage = document.getElementById("tmdb-stage");
  const tabs = [...document.querySelectorAll("[data-tmdb-pick]")];
  if (!stage || !tabs.length) return;

  let switchTimer = 0;

  function applyFilm(idx) {
    const film = TMDB_FILMS[idx];
    if (!film) return;

    tabs.forEach((b, i) => {
      const on = i === idx;
      b.classList.toggle("is-active", on);
      b.setAttribute("aria-selected", String(on));
    });

    stage.style.setProperty("--seam", film.seam);
    stage.classList.add("is-switching");
    clearTimeout(switchTimer);
    switchTimer = setTimeout(() => {
      stage.querySelectorAll(".tm-sync-bg").forEach((img) => { img.src = film.bg; });
      stage.querySelectorAll(".tm-sync-poster").forEach((img) => { img.src = film.poster; });
      stage.querySelectorAll(".tm-sync-logo").forEach((img) => { img.src = film.logo; img.alt = film.name; });
      stage.querySelectorAll(".tm-sync-country-genre").forEach((el) => { el.textContent = film.countryGenre; });
      stage.querySelectorAll(".tm-sync-cert").forEach((el) => { el.textContent = film.cert; });
      stage.querySelectorAll(".tm-sync-runtime").forEach((el) => { el.textContent = film.runtime; });
      stage.querySelectorAll(".tm-sync-desc").forEach((el) => { el.textContent = film.desc; });
      stage.querySelectorAll(".tm-sync-db").forEach((el) => { el.textContent = film.db; });
      stage.querySelectorAll(".tm-sync-db-v").forEach((el) => { el.textContent = el.closest(".kt-portrait") ? film.dbV.replace(" votes", "") : film.dbV; });
      stage.querySelectorAll(".tm-sync-imdb").forEach((el) => { el.textContent = film.imdb; });
      stage.querySelectorAll(".tm-sync-imdb-v").forEach((el) => { el.textContent = el.closest(".kt-portrait") ? film.imdbV.replace(" votes", "") : film.imdbV; });
      stage.querySelectorAll(".tm-sync-trakt").forEach((el) => { el.innerHTML = `${film.trakt}<span>%</span>`; });
      stage.querySelectorAll(".tm-sync-trakt-v").forEach((el) => { el.textContent = el.closest(".kt-portrait") ? film.traktV.replace(" votes", "") : film.traktV; });
      stage.querySelectorAll(".tm-sync-tmdb").forEach((el) => { el.innerHTML = `${film.tmdb}<span>%</span>`; });
      stage.querySelectorAll(".tm-sync-tmdb-v").forEach((el) => { el.textContent = el.closest(".kt-portrait") ? film.tmdbV.replace(" votes", "") : film.tmdbV; });
      stage.querySelectorAll(".tm-sync-lb").forEach((el) => { el.textContent = film.lb; });
      stage.querySelectorAll(".tm-sync-lb-v").forEach((el) => { el.textContent = film.lbV; });
      stage.querySelectorAll(".tm-sync-rt").forEach((el) => { el.innerHTML = `${film.rt}<span>%</span>`; });
      stage.querySelectorAll(".tm-sync-rt-v").forEach((el) => { el.textContent = el.closest(".kt-portrait") ? film.rtV.replace(" votes", "") : film.rtV; });
      stage.querySelectorAll(".tm-sync-pop").forEach((el) => { el.innerHTML = `${film.pop}<span>%</span>`; });
      stage.querySelectorAll(".tm-sync-pop-v").forEach((el) => { el.textContent = film.popV; });
      stage.querySelectorAll(".tm-sync-g1").forEach((el) => { el.textContent = film.genres[0] || ""; });
      stage.querySelectorAll(".tm-sync-g2").forEach((el) => { el.textContent = film.genres[1] || ""; });
      stage.querySelectorAll(".tm-sync-g3").forEach((el) => { el.textContent = film.genres[2] || ""; });
      stage.classList.remove("is-switching");
    }, 180);
  }

  tabs.forEach((b) => b.addEventListener("click", () => applyFilm(Number(b.dataset.tmdbPick || 0))));
}

/* ==========================================================================
   Full-Bleed Hero Key-Art Switcher
   ========================================================================== */

function initHeroReel() {
  const slides = [...document.querySelectorAll("[data-hero-slide]")];
  const picks = [...document.querySelectorAll("[data-hero-pick]")];
  const logo = document.getElementById("hero-film-logo");
  const spec = document.getElementById("hero-film-spec");
  if (!slides.length || !picks.length) return;

  let current = 0;
  let timer = 0;

  function show(idx) {
    current = (idx + HERO_FILMS.length) % HERO_FILMS.length;
    const film = HERO_FILMS[current];

    slides.forEach((s, i) => s.classList.toggle("is-active", i === current));
    picks.forEach((b, i) => {
      const on = i === current;
      b.classList.toggle("is-active", on);
      b.setAttribute("aria-selected", String(on));
    });

    if (logo && film) {
      logo.classList.add("is-fade");
      setTimeout(() => {
        logo.src = film.logo;
        logo.alt = film.name;
        logo.classList.remove("is-fade");
      }, 150);
    }
    if (spec && film) spec.textContent = film.spec;
  }

  function startAuto() {
    if (reducedMotion()) return;
    clearInterval(timer);
    timer = setInterval(() => show(current + 1), 6800);
  }

  picks.forEach((b) => {
    b.addEventListener("click", () => {
      show(Number(b.dataset.heroPick || 0));
      startAuto();
    });
  });

  startAuto();
}

/* ==========================================================================
   Interactive 3-Mode Reading & Audio Showcase
   ========================================================================== */

function initReadingModes() {
  const btns = [...document.querySelectorAll("[data-read-mode]")];
  const panels = [...document.querySelectorAll("[data-read-panel]")];
  const note = document.getElementById("read-mode-note");
  if (!btns.length) return;

  function select(mode) {
    btns.forEach((b) => {
      const on = b.dataset.readMode === mode;
      b.classList.toggle("is-active", on);
      b.setAttribute("aria-selected", String(on));
    });
    panels.forEach((p) => {
      p.hidden = p.dataset.readPanel !== mode;
    });
    if (note && READING_NOTES[mode]) {
      note.textContent = READING_NOTES[mode];
    }
  }

  btns.forEach((b) => b.addEventListener("click", () => select(b.dataset.readMode)));
  select("novel");
}

/* ==========================================================================
   Real Android Screenshots + Interactive Trakt Demo
   ========================================================================== */

function initExperience() {
  const tabs = [...document.querySelectorAll("[data-exp]")];
  const phonePanel = document.getElementById("exp-phone-panel");
  const traktPanel = document.getElementById("trakt");
  const subPills = document.getElementById("exp-sub-pills");
  const img = document.getElementById("exp-screen-img");
  const scrollBox = document.getElementById("exp-phone-scroll");

  function showImage(item) {
    if (!img) return;
    img.classList.add("is-fade");
    setTimeout(() => {
      img.src = item.src;
      img.alt = item.alt;
      if (scrollBox) scrollBox.scrollTop = 0;
      img.onload = () => img.classList.remove("is-fade");
      if (img.complete) img.classList.remove("is-fade");
    }, 110);
  }

  function selectExp(key) {
    tabs.forEach((b) => {
      const on = b.dataset.exp === key;
      b.classList.toggle("is-active", on);
      b.setAttribute("aria-selected", String(on));
    });

    const isTrakt = key === "trakt";
    if (phonePanel) phonePanel.hidden = isTrakt;
    if (traktPanel) traktPanel.hidden = !isTrakt;
    if (isTrakt) return;

    const list = EXP_GROUPS[key] || EXP_GROUPS.appearance;
    if (subPills) {
      subPills.replaceChildren(
        ...list.map((item, idx) =>
          el(
            "button",
            {
              class: `sub-pill${idx === 0 ? " is-active" : ""}`,
              type: "button",
              onclick: (e) => {
                subPills.querySelectorAll(".sub-pill").forEach((p) => p.classList.remove("is-active"));
                e.currentTarget.classList.add("is-active");
                showImage(item);
              },
            },
            item.label,
          ),
        ),
      );
    }
    showImage(list[0]);
  }

  tabs.forEach((btn) => btn.addEventListener("click", () => selectExp(btn.dataset.exp)));
  selectExp("appearance");

  // Interactive Trakt Widget
  const traktBtns = [...document.querySelectorAll("[data-trakt-view]")];
  const weekView = document.getElementById("trakt-view-week");
  const cardView = document.getElementById("trakt-view-card");
  const statusEl = document.getElementById("trakt-status");

  const now = new Date();
  const todayIdx = (now.getDay() + 6) % 7;
  const monday = new Date(now.getFullYear(), now.getMonth(), now.getDate() - todayIdx);
  const wdLabels = ["一", "二", "三", "四", "五", "六", "日"];

  const shows = [
    { id: "a", day: todayIdx, name: "示例连载剧集", code: "S2 · E07", time: "20:00", watched: false },
    { id: "b", day: todayIdx, name: "示例科幻动画", code: "S1 · E12", time: "22:30", watched: true },
    { id: "c", day: (todayIdx + 1) % 7, name: "示例悬疑剧", code: "S3 · E09", time: "21:00", watched: false },
    { id: "d", day: (todayIdx + 3) % 7, name: "示例纪录片", code: "S1 · E04", time: "19:30", watched: false },
  ];
  const eps = Array.from({ length: 12 }, (_, i) => ({ ep: i + 1, aired: i < 8, watched: i < 6 }));

  let selectedDay = todayIdx;
  let syncTimer = 0;
  function pulse(msg) {
    if (!statusEl) return;
    statusEl.textContent = "同步中…";
    clearTimeout(syncTimer);
    syncTimer = setTimeout(() => { statusEl.textContent = msg; }, 420);
  }

  function renderWeek() {
    const daysEl = document.getElementById("tk-days");
    const listEl = document.getElementById("tk-list");
    if (!daysEl || !listEl) return;

    daysEl.replaceChildren(
      ...wdLabels.map((lbl, idx) => {
        const d = new Date(monday.getFullYear(), monday.getMonth(), monday.getDate() + idx);
        const has = shows.some((s) => s.day === idx);
        const on = idx === selectedDay;
        return el(
          "button",
          {
            class: `tk-day${on ? " is-active" : ""}`,
            type: "button",
            role: "tab",
            "aria-selected": String(on),
            onclick: () => { selectedDay = idx; renderWeek(); },
          },
          el("small", null, idx === todayIdx ? "今" : lbl),
          el("strong", null, String(d.getDate())),
          el("i", { class: `tk-dot${has ? "" : " is-none"}` }),
        );
      }),
    );

    const items = shows.filter((s) => s.day === selectedDay);
    if (!items.length) {
      listEl.replaceChildren(el("div", { class: "tk-empty" }, "这一天暂无排期"));
      return;
    }
    listEl.replaceChildren(
      ...items.map((item) =>
        el(
          "div",
          { class: "tk-row" },
          el("div", null, el("strong", null, item.name), el("small", null, `${item.code} · ${item.time}`)),
          el(
            "button",
            {
              class: `tk-toggle${item.watched ? " is-on" : ""}`,
              type: "button",
              onclick: () => {
                item.watched = !item.watched;
                if (item.id === "a") {
                  eps[6].watched = item.watched;
                  renderCard();
                }
                renderWeek();
                pulse(item.watched ? `已标记 ${item.code}` : `已取消 ${item.code}`);
              },
            },
            item.watched ? "已看" : "标为已看",
          ),
        ),
      ),
    );
  }

  function renderCard() {
    const grid = document.getElementById("tk-eps");
    const countEl = document.getElementById("tk-count");
    const fill = document.getElementById("tk-progress-fill");
    if (!grid) return;

    const aired = eps.filter((e) => e.aired).length;
    const done = eps.filter((e) => e.aired && e.watched).length;
    if (countEl) countEl.textContent = `${done} / ${aired} 集`;
    if (fill) fill.style.width = `${Math.round((done / aired) * 100)}%`;

    grid.replaceChildren(
      ...eps.map((item) =>
        el(
          "button",
          {
            class: `tk-ep${item.watched ? " is-on" : ""}`,
            type: "button",
            disabled: !item.aired,
            onclick: () => {
              item.watched = !item.watched;
              if (item.ep === 7) {
                const a = shows.find((s) => s.id === "a");
                if (a) a.watched = item.watched;
                renderWeek();
              }
              renderCard();
              pulse(`已同步 E${String(item.ep).padStart(2, "0")}`);
            },
          },
          `E${String(item.ep).padStart(2, "0")}`,
        ),
      ),
    );
  }

  function switchTraktView(view) {
    traktBtns.forEach((b) => {
      const on = b.dataset.traktView === view;
      b.classList.toggle("is-active", on);
      b.setAttribute("aria-selected", String(on));
    });
    if (weekView) weekView.hidden = view !== "week";
    if (cardView) cardView.hidden = view !== "card";
  }

  traktBtns.forEach((b) => b.addEventListener("click", () => switchTraktView(b.dataset.traktView)));
  renderWeek();
  renderCard();

  // Preserve README deep links (?trakt=week / ?trakt=card)
  const param = new URLSearchParams(location.search).get("trakt");
  if (param === "week" || param === "card") {
    selectExp("trakt");
    switchTraktView(param);
    const expSec = document.getElementById("experience");
    revealIn(expSec);
    requestAnimationFrame(() => {
      expSec?.scrollIntoView({ behavior: reducedMotion() ? "auto" : "smooth" });
    });
  }
}

/* ==========================================================================
   Unified Download Center
   ========================================================================== */

function selectDownloadTab(tab) {
  const btns = [...document.querySelectorAll("[data-dl-tab]")];
  const desk = document.getElementById("dl-panel-desktop");
  const andr = document.getElementById("dl-panel-android");
  btns.forEach((b) => {
    const on = b.dataset.dlTab === tab;
    b.classList.toggle("is-active", on);
    b.setAttribute("aria-selected", String(on));
  });
  if (desk) desk.hidden = tab !== "desktop";
  if (andr) andr.hidden = tab !== "android";
}

function initDownloadUI() {
  const isAndroid = state.os === "android";
  const ctaNames = {
    windows: "下载 Windows 版",
    macos: "下载 macOS 版",
    linux: "下载 Linux 版",
    android: "下载 Android 版",
  };
  const lbl = document.getElementById("hero-dl-label");
  if (lbl) lbl.textContent = ctaNames[state.os] || "下载 Koreplay";

  const heroRel = document.getElementById("hero-release-btn");
  if (heroRel) {
    heroRel.href = isAndroid ? LINKS.androidLatestRelease : LINKS.pcReleases;
    heroRel.textContent = isAndroid ? "Android 发行版" : "查看发行版";
  }

  selectDownloadTab(isAndroid ? "android" : "desktop");

  if (!isAndroid) {
    const card = document.querySelector(`[data-os="${state.os}"]`);
    if (card) {
      card.classList.add("is-current");
      const tag = card.querySelector(".os-tag");
      if (tag) tag.hidden = false;
    }
  }

  document.querySelectorAll("[data-dl-tab]").forEach((b) => {
    b.addEventListener("click", () => selectDownloadTab(b.dataset.dlTab));
  });
  document.querySelectorAll("[data-jump-dl]").forEach((a) => {
    a.addEventListener("click", () => selectDownloadTab(a.dataset.jumpDl));
  });

  const abiBtns = [...document.querySelectorAll("[data-abi]")];
  const syncAbi = () => {
    abiBtns.forEach((b) => {
      const on = b.dataset.abi === state.abi;
      b.classList.toggle("is-active", on);
      b.setAttribute("aria-selected", String(on));
    });
  };
  syncAbi();
  abiBtns.forEach((b) => {
    b.addEventListener("click", () => {
      state.abi = b.dataset.abi;
      store.set(ABI_KEY, state.abi);
      syncAbi();
      renderAndroidCatalog();
    });
  });
}

function applyPublicDesktopAssets(releases) {
  if (!Array.isArray(releases)) return;
  const pcRel = releases.find((r) =>
    Array.isArray(r.assets) && r.assets.some((a) => /-(windows-x64|macos-arm64|macos-x64|linux-x64)\./i.test(a.name || "")),
  );
  if (!pcRel) return;

  const tagEl = document.getElementById("pc-tag");
  const dateEl = document.getElementById("pc-date");
  if (tagEl && pcRel.tag_name) tagEl.textContent = pcRel.tag_name;
  if (dateEl && pcRel.published_at) {
    dateEl.textContent = `发布于 ${formatDate(pcRel.published_at)} · 所有平台均内置脚本运行环境`;
  }

  const bind = (linkId, szId, suffix) => {
    const asset = pcRel.assets.find((a) => a.name && a.name.endsWith(suffix));
    if (!asset) return null;
    const aEl = document.getElementById(linkId);
    const sEl = document.getElementById(szId);
    if (aEl && asset.browser_download_url) aEl.href = asset.browser_download_url;
    if (sEl && asset.size) sEl.textContent = formatSize(asset.size);
    return asset;
  };

  bind("pc-win-setup", "pc-win-setup-sz", "-windows-x64-setup.exe");
  bind("pc-win-portable", "pc-win-portable-sz", "-windows-x64-portable.7z");
  bind("pc-mac-arm", "pc-mac-arm-sz", "-macos-arm64.dmg");
  bind("pc-mac-x64", "pc-mac-x64-sz", "-macos-x64.dmg");
  const deb = bind("pc-linux-deb", "pc-linux-deb-sz", "-linux-x64.deb");

  if (deb?.name) {
    const cmdBtn = document.getElementById("pc-linux-cmd");
    if (cmdBtn) {
      const cmd = `sudo apt install ./${deb.name}`;
      cmdBtn.dataset.copy = cmd;
      const code = cmdBtn.querySelector("code");
      if (code) code.textContent = cmd;
    }
  }

  const sha = pcRel.assets.find((a) => a.name === "SHA256SUMS.txt");
  const shaLink = document.getElementById("pc-sha-link");
  if (sha?.browser_download_url && shaLink) {
    shaLink.href = sha.browser_download_url;
    shaLink.textContent = "SHA256SUMS.txt";
  }
}

async function loadPublicReleases() {
  const cached = store.getJson(PC_CACHE_KEY, 5 * 60 * 1000);
  if (cached) applyPublicDesktopAssets(cached);
  try {
    const res = await fetch(LINKS.apiSiteReleases, { headers: { Accept: "application/vnd.github+json" } });
    if (!res.ok) return;
    const data = await res.json();
    if (Array.isArray(data)) {
      store.setJson(PC_CACHE_KEY, data);
      applyPublicDesktopAssets(data);
    }
  } catch (_) {
    // Silent fallback
  }
}

function registerDynamicExtensions(packages) {
  for (const pkg of packages) {
    if (pkg.id === "host" || Object.hasOwn(PLUGINS_META, pkg.id)) continue;
    PLUGINS_META[pkg.id] = {
      name: pkg.name || pkg.id,
      kind: pkg.kind === "extension" ? "extension" : "runtime",
      desc: pkg.description || "独立安装的插件组件",
    };
  }
}

function renderAndroidCatalog() {
  const wrap = document.getElementById("android-catalog");
  if (!wrap) return;
  if (!state.manifest) {
    wrap.replaceChildren(el("div", { class: "catalog-state" }, state.manifestError || "暂时无法读取清单，请前往发布页查看。"));
    return;
  }

  const pkgs = state.manifest.packages.filter((p) => p.id !== "host" && p.abi === state.abi);
  const groups = [];

  for (const g of GROUPS) {
    const items = pkgs.filter((p) => (PLUGINS_META[p.id]?.kind || "runtime") === g.kind);
    if (!items.length) continue;

    groups.push(
      el(
        "div",
        { class: "cat-group" },
        el("h4", null, g.title, el("span", null, g.note)),
        el(
          "div",
          { class: "cat-list" },
          ...items.map((pkg) => {
            const meta = PLUGINS_META[pkg.id] || { name: pkg.id, desc: "独立插件" };
            return el(
              "div",
              { class: "cat-row" },
              el("div", { class: "cat-name" }, el("strong", null, meta.name), el("small", null, meta.desc)),
              el("span", { class: "cat-ver" }, `v${pkg.version} · ${formatSize(pkg.size)}`),
              el(
                "button",
                {
                  class: "cat-sha",
                  type: "button",
                  title: `点击复制 SHA-256：${pkg.sha256}`,
                  onclick: () => copyText(pkg.sha256, `已复制 ${meta.name} SHA-256`),
                },
                `SHA-256 ${pkg.sha256.slice(0, 10)}…`,
              ),
              el(
                "a",
                { class: "cat-dl", href: LINKS.androidLatestRelease, target: "_blank", rel: "noreferrer" },
                "前往发布页",
              ),
            );
          }),
        ),
      ),
    );
  }

  wrap.replaceChildren(...groups);
}

async function loadAndroidManifest() {
  try {
    const res = await fetch("./data/latest.json", { cache: "no-store" });
    if (!res.ok) throw new Error(`HTTP ${res.status}`);
    const data = await res.json();
    if (!Array.isArray(data?.packages)) throw new Error("清单格式无效");

    registerDynamicExtensions(data.packages);
    state.manifest = data;

    const host = data.packages.find((p) => p.id === "host");
    const tagEl = document.getElementById("and-tag");
    const dateEl = document.getElementById("and-date");
    const hostMeta = document.getElementById("and-host-meta");
    const hostSha = document.getElementById("and-host-sha");
    const shaLink = document.getElementById("and-sha-link");
    const heroMeta = document.getElementById("hero-meta");

    if (tagEl && data.releaseTag) tagEl.textContent = data.releaseTag;
    if (dateEl && data.publishedAt) {
      dateEl.textContent = `发布于 ${formatDate(data.publishedAt)} · Host API v${data.hostApi ?? 1}`;
    }
    if (shaLink && data.checksums) shaLink.href = data.checksums;

    if (host) {
      if (hostMeta) hostMeta.textContent = `v${host.version} · ${formatSize(host.size)} · ARM64 / ARM32 通用`;
      if (heroMeta) heroMeta.textContent = `支持 Windows · macOS · Linux · Android v${host.version} · AGPL-3.0 开源`;
      if (hostSha && host.sha256) {
        hostSha.hidden = false;
        hostSha.textContent = `SHA-256 ${host.sha256.slice(0, 10)}…`;
        hostSha.title = `点击复制完整 SHA-256：${host.sha256}`;
        hostSha.onclick = () => copyText(host.sha256, "已复制本体 APK SHA-256");
      }
    }

    renderAndroidCatalog();
  } catch (err) {
    state.manifestError = `无法读取版本清单（${err?.message || "网络错误"}）`;
    renderAndroidCatalog();
  }
}

/* ==========================================================================
   Live Public Repository Stars (GitHub API + Shields.io + Stale Cache)
   ========================================================================== */

async function fetchStars(repo) {
  const fresh = store.getJson(STAR_CACHE_PREFIX + repo, 10 * 60 * 1000);
  if (fresh && typeof fresh.count === "number") return fresh;

  const stale = store.getJson(STAR_CACHE_PREFIX + repo, null);

  try {
    const res = await fetch(`https://api.github.com/repos/${repo}`, {
      headers: { Accept: "application/vnd.github+json" },
      cache: "no-store",
    });
    if (res.ok) {
      const data = await res.json();
      if (typeof data?.stargazers_count === "number" && Number.isFinite(data.stargazers_count)) {
        const result = { count: data.stargazers_count, exact: true, display: data.stargazers_count.toLocaleString("zh-CN") };
        store.setJson(STAR_CACHE_PREFIX + repo, result);
        return result;
      }
    }
  } catch (_) {
    // Fall through
  }

  try {
    const res = await fetch(`https://img.shields.io/github/stars/${repo}.json`, { cache: "no-store" });
    if (res.ok) {
      const data = await res.json();
      const raw = String(data?.value ?? data?.message ?? "").trim();
      const m = raw.toLowerCase().replace(/,/g, "").match(/^([\d.]+)\s*([km])?$/);
      if (m) {
        const suffix = m[2];
        const mul = suffix === "m" ? 1e6 : suffix === "k" ? 1e3 : 1;
        const count = Math.round(Number(m[1]) * mul);
        const exact = !suffix;
        const result = { count, exact, display: exact ? count.toLocaleString("zh-CN") : `${raw}+` };
        store.setJson(STAR_CACHE_PREFIX + repo, result);
        return result;
      }
    }
  } catch (_) {
    // Fall through
  }

  if (stale && typeof stale.count === "number") return stale;
  throw new Error("Unable to fetch stars");
}

function updateStarStrip(starData) {
  const strip = document.getElementById("star-strip");
  const textEl = document.getElementById("star-strip-text");
  const fillEl = document.getElementById("star-strip-fill");
  const countEl = document.getElementById("star-strip-count");
  const linkEl = document.getElementById("star-strip-link");
  if (!strip || !starData || typeof starData.count !== "number") return;

  const { count, display } = starData;
  const unlocked = count >= PC_UNLOCK_GOAL;
  const pct = Math.min(100, Math.max(0, (count / PC_UNLOCK_GOAL) * 100));
  strip.classList.toggle("is-unlocked", unlocked);
  if (fillEl) fillEl.style.width = `${pct.toFixed(1)}%`;
  if (countEl) countEl.textContent = `${display} / ${PC_UNLOCK_GOAL}`;

  if (unlocked) {
    if (textEl) textEl.innerHTML = "已达成 <strong>888 Star</strong> · PC 端源码现已开放";
    if (linkEl) linkEl.textContent = "查看源码仓库";
  } else {
    const left = PC_UNLOCK_GOAL - count;
    if (textEl) {
      textEl.innerHTML = `Android 端已开源 · 满 <strong>${PC_UNLOCK_GOAL} Star</strong> 开放 PC 端源码（还差 ${left.toLocaleString("zh-CN")}）`;
    }
    if (linkEl) linkEl.textContent = "前往 Star";
  }
}

function initStars() {
  const starPromiseByRepo = new Map();
  const loadRepo = (repo) => {
    if (!starPromiseByRepo.has(repo)) {
      starPromiseByRepo.set(repo, fetchStars(repo));
    }
    return starPromiseByRepo.get(repo);
  };

  loadRepo(ANDROID_REPO)
    .then((data) => updateStarStrip(data))
    .catch(() => {});

  document.querySelectorAll("[data-star]").forEach((node) => {
    const repo = node.dataset.star;
    const goal = Number(node.dataset.starGoal || 0);
    loadRepo(repo)
      .then((data) => {
        node.textContent = goal > 0
          ? `★ ${data.display} / ${goal} →`
          : `★ ${data.display} →`;
      })
      .catch(() => {});
  });
}

/* ==========================================================================
   Boot
   ========================================================================== */

function boot() {
  initNav();
  initReveals();
  initHeroScrollFade();
  initHeroReel();
  initTmdbShowcase();
  initReadingModes();
  initExperience();
  initDownloadUI();

  document.addEventListener("click", (e) => {
    const btn = e.target.closest("[data-copy]");
    if (!btn) return;
    copyText(btn.dataset.copy, btn.dataset.copyMsg || "已复制");
  });

  loadAndroidManifest();
  loadPublicReleases();
  initStars();
}

boot();
