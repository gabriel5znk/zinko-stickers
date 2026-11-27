(function () {
  "use strict";

  const REPO_OWNER = "gabriel5znk";
  const REPO_NAME = "zinko-stickers";
  const LATEST_API_URL =
    "https://api.github.com/repos/" + REPO_OWNER + "/" + REPO_NAME + "/releases/latest";
  const FALLBACK_APK_URL =
    "https://github.com/" + REPO_OWNER + "/" + REPO_NAME + "/releases/latest/download/app-release.apk";
  const FALLBACK_RELEASE_URL =
    "https://github.com/" + REPO_OWNER + "/" + REPO_NAME + "/releases/latest";
  const LOCAL_APK_PATH = "./app-release.apk";
  const LANG_STORAGE_KEY = "zinko_docs_lang";

  const ALLOWED_HOSTS = new Set([
    "github.com",
    "objects.githubusercontent.com",
    "release-assets.githubusercontent.com"
  ]);

  const EN_TRANSLATIONS = {
    page_title: "Zinko Stickers — Create WhatsApp stickers with no ads or limits",
    meta_desc: "Free, ad-free Android app. Turn photos, videos, GIFs, and links from TikTok, YouTube, Instagram, X, and Facebook into WhatsApp-ready stickers.",
    nav_advantages: "Advantages",
    nav_features: "Features",
    nav_install: "How to install",
    nav_release: "Latest version",
    nav_download: "Download APK",
    hero_title: "WhatsApp stickers without ads or rejections.",
    hero_subtitle: "Turn photos, videos, GIFs, or links from your favorite social networks into WhatsApp sticker packs. Fast, private, and built to work the first time.",
    hero_how_to: "How to install on Android",
    hero_mit: "Open source (MIT)",
    pp_mobile_pill: "Play Protect warning?",
    mock_sub: "512x512 px • Transparent WebP",
    mock_static_k: "Static",
    mock_static_v: "< 100 KB guaranteed",
    mock_anim_k: "Animated",
    mock_anim_v: "Up to 9.6s • < 500 KB",
    mock_speed_k: "Speed",
    mock_speed_v: "0.5x to 3.0x live",
    mock_backup_k: "Backup",
    mock_backup_v: ".zip export",
    mock_gallery: "Gallery",
    adv_title: "Designed to save time, no strings attached.",
    adv_desc: "Many sticker apps are packed with intrusive ads, watermarks, or fail when exporting to WhatsApp. Zinko Stickers handles everything locally.",
    adv1_title: "0 ads and 100% private",
    adv1_body: "No ad screens, no mandatory accounts, and no uploading personal photos to external servers. Everything is processed right on your phone.",
    adv2_title: "Direct import from social networks",
    adv2_body: "Share a link from YouTube, TikTok, Instagram, Twitter/X, or Facebook directly to Zinko Stickers and turn videos or photos into stickers in seconds.",
    adv3_title: "Smooth animated stickers up to 9.6s",
    adv3_body: "Hardware-accelerated encoding prevents frame freezes and automatically optimizes compression to meet WhatsApp's strict file limit.",
    feat_title: "Full control when you want it, automatic when you don't.",
    feat_desc: "Explore tools built both for creating a sticker in 10 seconds and for fine-tuning every detail.",
    tab_edit: "Editing & Crop",
    tab_video: "Video & Speed",
    tab_packs: "Packs & WhatsApp",
    feat_e1_title: "Smart crop, zoom, and X / Y axes",
    feat_e1_body: "Automatically snap transparent margins to width or height, or switch to exact X and Y crop mode to trim unwanted edges without stretching.",
    feat_e2_title: "Fast background removal",
    feat_e2_body: "Optionally enable the background remover with tolerance control to clean uniform backgrounds instantly and preview transparency before saving.",
    feat_v1_title: "0.5x to 3.0x speed with live preview",
    feat_v1_body: "Use the slider or quick presets to slow down or speed up animated stickers and see exactly how many seconds of the source video are captured before saving.",
    feat_v2_title: "Custom duration per pack",
    feat_v2_body: "Set a custom max limit under 9.6s when creating an animated pack, or adjust each sticker's duration while always staying compliant with WhatsApp rules.",
    feat_p1_title: "Export even with 1 or 2 stickers",
    feat_p1_body: "If you haven't reached 3 stickers yet, Zinko automatically adds temporary transparent fillers so you can export your pack to WhatsApp right away and update it later.",
    feat_p2_title: ".zip backups and batch management",
    feat_p2_body: "Move stickers between packs, customize your tray icon, sort or search collections, and export portable .zip backups.",
    inst_title: "How to install on Android in 3 steps.",
    inst_desc: "Because it downloads directly from GitHub, Android will ask you to confirm installation once.",
    inst_s1_title: "Download the APK file",
    inst_s1_body: "Tap the green download button above to get the latest app-release.apk file on your device.",
    inst_s2_title: "Open the downloaded file",
    inst_s2_body: "Tap the download notification or open it from your Downloads folder. If Android asks, allow installing apps from your browser.",
    inst_s3_title: "Install and update in-app",
    inst_s3_body: "Confirm the installation on your phone (if Play Protect shows a prompt, check the note right below). Future updates will notify you inside the app.",
    pp_title: "Why does Google Play Protect show a warning?",
    pp_body: "Even though Zinko Stickers is safe and open source, Google places increasingly strict preventive warnings on free apps distributed outside the Play Store. You can read more at",
    pp_step1: "If you see the \"Harmful app blocked\" prompt, tap \"More details\" (instead of \"Got it\").",
    pp_step2: "Inside More details, \"Install anyway\" will appear: tap it to finish installing. (Exact wording may vary slightly by device).",
    release_btn: "View release on GitHub",
    release_loading: "Loading latest release notes from GitHub Releases...",
    cta_title: "Start creating your stickers today.",
    cta_desc: "Free, ad-free, and compatible with WhatsApp and WhatsApp Business on Android 8.0 or higher.",
    cta_btn: "Download latest version (APK)",
    footer_desc: "Native Android app built with Kotlin and Jetpack Compose to create and export WhatsApp stickers.",
    footer_col_dl: "Download",
    footer_latest_apk: "Latest APK",
    footer_all_releases: "All releases",
    footer_install_guide: "Install guide",
    footer_col_proj: "Project",
    footer_repo: "GitHub repository",
    footer_issues: "Report an issue",
    footer_license: "MIT License",
    footer_col_req: "Requirements",
    footer_req1: "Android 8.0 (API 26) or higher",
    footer_req2: "WhatsApp or WhatsApp Business",
    footer_copy: "Zinko Stickers — Open source under the MIT License.",
    footer_disclaimer: "Independent project not affiliated with WhatsApp LLC or Meta Platforms."
  };

  const ES_CACHE = {};
  let currentLang = "es";
  let lastVersionLabel = "";
  let lastSizeLabel = "";
  let lastReleaseName = "";
  let lastReleaseBody = null;

  function detectInitialLang() {
    try {
      const saved = localStorage.getItem(LANG_STORAGE_KEY);
      if (saved === "es" || saved === "en") return saved;
    } catch (_) {}

    const langs = Array.isArray(navigator.languages) && navigator.languages.length > 0
      ? navigator.languages
      : [navigator.language || "en"];
    const first = String(langs[0] || "en").toLowerCase();
    return first.startsWith("es") ? "es" : "en";
  }

  function cacheSpanishDefaults() {
    ES_CACHE.page_title = document.title;
    const metaDesc = document.getElementById("meta-description");
    if (metaDesc) ES_CACHE.meta_desc = metaDesc.getAttribute("content") || "";

    document.querySelectorAll("[data-i18n]").forEach(function (el) {
      const key = el.getAttribute("data-i18n");
      if (key && !(key in ES_CACHE)) {
        ES_CACHE[key] = el.textContent;
      }
    });
  }

  function applyLanguage(lang) {
    currentLang = lang === "en" ? "en" : "es";
    document.documentElement.lang = currentLang;

    const dict = currentLang === "en" ? EN_TRANSLATIONS : ES_CACHE;
    if (dict.page_title) document.title = dict.page_title;
    const metaDesc = document.getElementById("meta-description");
    if (metaDesc && dict.meta_desc) {
      metaDesc.setAttribute("content", dict.meta_desc);
    }

    document.querySelectorAll("[data-i18n]").forEach(function (el) {
      const key = el.getAttribute("data-i18n");
      if (key && typeof dict[key] === "string") {
        el.textContent = dict[key];
      }
    });

    const keepLink = document.getElementById("keep-android-open-link");
    if (keepLink) {
      const url = currentLang === "en" ? "https://keepandroidopen.org/" : "https://keepandroidopen.org/es/";
      keepLink.setAttribute("href", url);
      keepLink.textContent = currentLang === "en" ? "keepandroidopen.org" : "keepandroidopen.org/es";
    }

    document.querySelectorAll(".lang-switch__btn").forEach(function (btn) {
      btn.classList.toggle("is-active", btn.getAttribute("data-lang") === currentLang);
    });

    refreshDynamicReleaseLabels();
  }

  function refreshDynamicReleaseLabels() {
    const heroLabel = document.getElementById("hero-download-label");
    if (heroLabel) {
      if (lastVersionLabel) {
        heroLabel.textContent = currentLang === "en"
          ? "Download " + lastVersionLabel + " (APK)"
          : "Descargar " + lastVersionLabel + " (APK)";
      } else {
        heroLabel.textContent = currentLang === "en"
          ? "Download Zinko Stickers (APK)"
          : "Descargar Zinko Stickers (APK)";
      }
    }

    const versionMeta = document.getElementById("release-version-meta");
    if (versionMeta) {
      if (lastVersionLabel) {
        versionMeta.textContent = (currentLang === "en" ? "Latest version: " : "Última versión: ") + lastVersionLabel;
      } else {
        versionMeta.textContent = currentLang === "en"
          ? "Latest version available on GitHub"
          : "Última versión disponible en GitHub";
      }
    }

    const sizeMeta = document.getElementById("release-size-meta");
    if (sizeMeta) {
      sizeMeta.textContent = lastSizeLabel
        ? "app-release.apk (" + lastSizeLabel + ")"
        : (currentLang === "en" ? "File: app-release.apk" : "Archivo: app-release.apk");
    }

    const titleEl = document.getElementById("release-title");
    if (titleEl) {
      titleEl.textContent = lastReleaseName || (
        currentLang === "en" ? "Latest version available on GitHub" : "Última versión disponible en GitHub"
      );
    }

    const notesListEl = document.getElementById("release-notes-list");
    if (lastReleaseBody !== null) {
      renderReleaseNotes(notesListEl, lastReleaseBody);
    }
  }

  function isSafeHttpsUrl(rawUrl) {
    if (typeof rawUrl !== "string" || !rawUrl) return false;
    try {
      const parsed = new URL(rawUrl);
      return parsed.protocol === "https:" && ALLOWED_HOSTS.has(parsed.hostname);
    } catch (_) {
      return false;
    }
  }

  function isSafeDownloadTarget(rawUrl) {
    return rawUrl === LOCAL_APK_PATH || isSafeHttpsUrl(rawUrl);
  }

  async function checkLocalApkAvailable() {
    try {
      const res = await fetch(LOCAL_APK_PATH, { method: "HEAD" });
      return res.ok;
    } catch (_) {
      return false;
    }
  }

  function formatBytesToMb(bytes) {
    if (typeof bytes !== "number" || !Number.isFinite(bytes) || bytes <= 0) {
      return "";
    }
    return (bytes / (1024 * 1024)).toFixed(1) + " MB";
  }

  function cleanMarkdownLine(line) {
    return line
      .replace(/^#{1,6}\s*/, "")
      .replace(/^[-*+]\s+/, "")
      .replace(/\*\*(.*?)\*\*/g, "$1")
      .replace(/`([^`]+)`/g, "$1")
      .trim();
  }

  function renderReleaseNotes(listEl, bodyText) {
    if (!listEl) return;
    listEl.replaceChildren();

    const lines = typeof bodyText === "string"
      ? bodyText
          .split(/\r?\n/)
          .map(cleanMarkdownLine)
          .filter(function (line) {
            return line.length > 0 && !line.startsWith("---");
          })
          .slice(0, 10)
      : [];

    if (lines.length === 0) {
      const li = document.createElement("li");
      li.textContent = currentLang === "en"
        ? "See all release details directly on the GitHub Releases page."
        : "Consulta todos los detalles directamente en la página de releases de GitHub.";
      listEl.appendChild(li);
      return;
    }

    lines.forEach(function (line) {
      const li = document.createElement("li");
      li.textContent = line;
      listEl.appendChild(li);
    });
  }

  function updateDownloadTargets(apkUrl, versionLabel, sizeLabel) {
    const safeUrl = isSafeDownloadTarget(apkUrl) ? apkUrl : FALLBACK_APK_URL;
    const downloadIds = [
      "hero-download-btn",
      "nav-download-btn",
      "bottom-download-btn",
      "footer-download-link"
    ];

    downloadIds.forEach(function (id) {
      const el = document.getElementById(id);
      if (el) {
        el.setAttribute("href", safeUrl);
      }
    });

    if (versionLabel) lastVersionLabel = versionLabel;
    if (sizeLabel) lastSizeLabel = sizeLabel;
    refreshDynamicReleaseLabels();
  }

  async function loadLatestRelease() {
    const githubLinkEl = document.getElementById("release-github-link");
    const notesListEl = document.getElementById("release-notes-list");

    const localApkReady = await checkLocalApkAvailable();
    if (localApkReady) {
      updateDownloadTargets(LOCAL_APK_PATH, "", "");
    }

    try {
      const response = await fetch(LATEST_API_URL, {
        headers: {
          Accept: "application/vnd.github.v3+json"
        }
      });

      if (!response.ok) {
        throw new Error("HTTP " + response.status);
      }

      const data = await response.json();
      const tagName = typeof data.tag_name === "string" ? data.tag_name.trim() : "";
      const releaseName = typeof data.name === "string" && data.name.trim()
        ? data.name.trim()
        : tagName || "";
      const assets = Array.isArray(data.assets) ? data.assets : [];

      const apkAsset =
        assets.find(function (a) {
          return a && typeof a.name === "string" && a.name.toLowerCase() === "app-release.apk";
        }) ||
        assets.find(function (a) {
          return a && typeof a.name === "string" && a.name.toLowerCase().endsWith(".apk");
        });

      const remoteApkUrl = apkAsset && typeof apkAsset.browser_download_url === "string"
        ? apkAsset.browser_download_url
        : FALLBACK_APK_URL;
      const apkUrl = localApkReady ? LOCAL_APK_PATH : remoteApkUrl;
      const sizeLabel = apkAsset ? formatBytesToMb(apkAsset.size) : "";

      lastReleaseName = releaseName;
      lastReleaseBody = typeof data.body === "string" ? data.body : "";
      updateDownloadTargets(apkUrl, tagName || releaseName, sizeLabel);

      if (githubLinkEl && isSafeHttpsUrl(data.html_url)) {
        githubLinkEl.setAttribute("href", data.html_url);
      }
    } catch (_) {
      updateDownloadTargets(localApkReady ? LOCAL_APK_PATH : FALLBACK_APK_URL, "", "");
      if (githubLinkEl) {
        githubLinkEl.setAttribute("href", FALLBACK_RELEASE_URL);
      }
      if (notesListEl) {
        notesListEl.replaceChildren();
        const li = document.createElement("li");
        li.textContent = currentLang === "en"
          ? "Direct download ready. You can check the full history on GitHub Releases."
          : "Descarga directa lista. Puedes consultar el historial completo en GitHub Releases.";
        notesListEl.appendChild(li);
      }
    }
  }

  function initFeatureTabs() {
    const tabs = document.querySelectorAll(".pill-tab");
    const panels = document.querySelectorAll(".tab-panel");

    tabs.forEach(function (tab) {
      tab.addEventListener("click", function () {
        const target = tab.getAttribute("data-tab");
        tabs.forEach(function (btn) {
          const isMatch = btn === tab;
          btn.classList.toggle("is-active", isMatch);
          btn.setAttribute("aria-selected", isMatch ? "true" : "false");
        });
        panels.forEach(function (panel) {
          panel.classList.toggle("is-active", panel.id === "tab-" + target);
        });
      });
    });
  }

  function initLanguageSwitcher() {
    document.querySelectorAll(".lang-switch__btn").forEach(function (btn) {
      btn.addEventListener("click", function () {
        const chosen = btn.getAttribute("data-lang");
        if (chosen !== "es" && chosen !== "en") return;
        try {
          localStorage.setItem(LANG_STORAGE_KEY, chosen);
        } catch (_) {}
        applyLanguage(chosen);
      });
    });
  }

  document.addEventListener("DOMContentLoaded", function () {
    cacheSpanishDefaults();
    initFeatureTabs();
    initLanguageSwitcher();
    applyLanguage(detectInitialLang());
    loadLatestRelease();
  });
})();
