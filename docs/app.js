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

  const ALLOWED_HOSTS = new Set([
    "github.com",
    "objects.githubusercontent.com",
    "release-assets.githubusercontent.com"
  ]);
  const LOCAL_APK_PATH = "./app-release.apk";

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

  function formatDateEs(isoString) {
    if (typeof isoString !== "string" || !isoString) return "";
    const date = new Date(isoString);
    if (Number.isNaN(date.getTime())) return "";
    return date.toLocaleDateString("es-ES", {
      year: "numeric",
      month: "short",
      day: "numeric"
    });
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
      li.textContent = "Consulta todos los detalles directamente en la página de releases de GitHub.";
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

    const heroLabel = document.getElementById("hero-download-label");
    if (heroLabel && versionLabel) {
      heroLabel.textContent = "Descargar " + versionLabel + " (APK)";
    }

    const versionMeta = document.getElementById("release-version-meta");
    if (versionMeta && versionLabel) {
      versionMeta.textContent = "Última versión: " + versionLabel;
    }

    const sizeMeta = document.getElementById("release-size-meta");
    if (sizeMeta && sizeLabel) {
      sizeMeta.textContent = "app-release.apk (" + sizeLabel + ")";
    }
  }

  async function loadLatestRelease() {
    const titleEl = document.getElementById("release-title");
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
        : tagName || "Última versión";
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

      updateDownloadTargets(apkUrl, tagName || releaseName, sizeLabel);

      if (titleEl) {
        titleEl.textContent = releaseName;
      }
      if (githubLinkEl && isSafeHttpsUrl(data.html_url)) {
        githubLinkEl.setAttribute("href", data.html_url);
      }

      renderReleaseNotes(notesListEl, data.body);
    } catch (_) {
      updateDownloadTargets(localApkReady ? LOCAL_APK_PATH : FALLBACK_APK_URL, "", "");
      const versionMeta = document.getElementById("release-version-meta");
      if (versionMeta) {
        versionMeta.textContent = "Última versión disponible en GitHub";
      }
      if (githubLinkEl) {
        githubLinkEl.setAttribute("href", FALLBACK_RELEASE_URL);
      }
      if (notesListEl) {
        notesListEl.replaceChildren();
        const li = document.createElement("li");
        li.textContent = "Descarga directa lista. Puedes consultar el historial completo en GitHub Releases.";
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

  document.addEventListener("DOMContentLoaded", function () {
    initFeatureTabs();
    loadLatestRelease();
  });
})();
