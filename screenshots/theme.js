(function () {
  "use strict";

  const root = document.documentElement;
  const storageKey = "retrackr-coui-theme";
  const systemDark = window.matchMedia && window.matchMedia("(prefers-color-scheme: dark)");

  function readTheme() {
    try {
      const saved = localStorage.getItem(storageKey);
      if (saved === "day" || saved === "night") return saved;
    } catch (_) {
      // ignore storage restriction
    }
    return systemDark && systemDark.matches ? "night" : "day";
  }

  root.dataset.theme = readTheme();

  document.addEventListener("DOMContentLoaded", () => {
    const button = document.getElementById("theme-toggle-btn");
    if (!button) return;

    // 复用 COUI-Kit 原厂 DarkLight 图标路径
    button.innerHTML =
      '<svg viewBox="0 0 24 24" fill="currentColor" aria-hidden="true" focusable="false">' +
      '<path d="M12,22C17.52,22 22,17.52 22,12 22,6.48 17.52,2 12,2 6.48,2 2,6.48 2,12 2,17.52 6.48,22 12,22ZM12,3.915c3.889,0 8,4.005 8,8.085 0,4.08 -3.927,7.992 -7.928,7.992z"/>' +
      "</svg>";
    button.hidden = false;

    function applyTheme(theme) {
      root.dataset.theme = theme;
      const label = theme === "day" ? "切换到夜间模式" : "切换到日间模式";
      button.setAttribute("aria-label", label);
      button.setAttribute("title", label);
      button.setAttribute("aria-pressed", String(theme === "night"));
      document.dispatchEvent(new CustomEvent("coui-theme-change", { detail: theme }));
    }

    button.addEventListener("click", () => {
      const next = root.dataset.theme === "day" ? "night" : "day";
      applyTheme(next);
      try {
        localStorage.setItem(storageKey, next);
      } catch (_) {
        // ignore storage restriction
      }
    });

    if (systemDark && typeof systemDark.addEventListener === "function") {
      systemDark.addEventListener("change", (event) => {
        try {
          if (localStorage.getItem(storageKey)) return;
        } catch (_) {
          // ignore
        }
        applyTheme(event.matches ? "night" : "day");
      });
    }

    applyTheme(root.dataset.theme);
    window.addEventListener("pageshow", () => applyTheme(readTheme()));
  });
})();
