(function () {
  "use strict";

  const root = document.documentElement;
  const themeKey = "retrackr-coui-theme";
  const presetKey = "retrackr-coui-preset";
  const systemDark = window.matchMedia && window.matchMedia("(prefers-color-scheme: dark)");

  // 与 App 源码 ThemeColors.kt (ThemeSeed) 及 values/theme.xml 保持一致
  const PRESETS = [
    { id: "coui", label: "COUI 默认", swatch: "#0080FF", desc: "COUI-Kit 默认配色" },
    { id: "gray", label: "岩灰", swatch: "#66717E", desc: "#66717E" },
    { id: "blue", label: "蓝色", swatch: "#1F5FD6", desc: "#1F5FD6" },
    { id: "teal", label: "青绿", swatch: "#00796B", desc: "#00796B" },
    { id: "purple", label: "雾紫", swatch: "#7954A1", desc: "#7954A1" },
    { id: "rose", label: "樱粉", swatch: "#B34F78", desc: "#B34F78" },
    { id: "orange", label: "暖橙", swatch: "#AA5C12", desc: "#AA5C12" },
  ];
  const PRESET_IDS = new Set(PRESETS.map((p) => p.id));

  function readTheme() {
    try {
      const saved = localStorage.getItem(themeKey);
      if (saved === "day" || saved === "night") return saved;
    } catch (_) {
      // ignore storage restriction
    }
    return systemDark && systemDark.matches ? "night" : "day";
  }

  function readPreset() {
    try {
      const saved = localStorage.getItem(presetKey);
      if (saved && PRESET_IDS.has(saved)) return saved;
    } catch (_) {
      // ignore storage restriction
    }
    return "coui";
  }

  // 首帧渲染前同步写入，避免闪烁
  root.dataset.theme = readTheme();
  root.dataset.preset = readPreset();

  let syncToggleUi = () => {};
  let syncColorUi = () => {};

  function setTheme(theme, persist = true) {
    const next = theme === "night" ? "night" : "day";
    root.dataset.theme = next;
    if (persist) {
      try {
        localStorage.setItem(themeKey, next);
      } catch (_) {
        // ignore storage restriction
      }
    }
    syncToggleUi();
    syncColorUi();
    document.dispatchEvent(
      new CustomEvent("coui-theme-change", { detail: { theme: next, preset: root.dataset.preset } })
    );
  }

  function setPreset(presetId, persist = true) {
    const next = PRESET_IDS.has(presetId) ? presetId : "coui";
    root.dataset.preset = next;
    if (persist) {
      try {
        localStorage.setItem(presetKey, next);
      } catch (_) {
        // ignore storage restriction
      }
    }
    syncColorUi();
    document.dispatchEvent(
      new CustomEvent("coui-theme-change", { detail: { theme: root.dataset.theme, preset: next } })
    );
  }

  window.CouiThemeManager = {
    PRESETS,
    getTheme: () => root.dataset.theme || "day",
    setTheme,
    getPreset: () => root.dataset.preset || "coui",
    setPreset,
    getPresetMeta: (id) => PRESETS.find((p) => p.id === (id || root.dataset.preset)) || PRESETS[0],
  };

  document.addEventListener("DOMContentLoaded", () => {
    const toggleBtn = document.getElementById("theme-toggle-btn");
    const colorBtn = document.getElementById("theme-color-btn");
    const colorPopover = document.getElementById("theme-color-popover");
    const swatchGrid = document.getElementById("theme-swatch-grid");
    const colorCurrentLabel = document.getElementById("theme-color-current");

    // 1. 日夜切换按钮（复用 COUI-Kit 原厂 DarkLight 图标路径）
    if (toggleBtn) {
      toggleBtn.innerHTML =
        '<svg viewBox="0 0 24 24" fill="currentColor" aria-hidden="true" focusable="false">' +
        '<path d="M12,22C17.52,22 22,17.52 22,12 22,6.48 17.52,2 12,2 6.48,2 2,6.48 2,12 2,17.52 6.48,22 12,22ZM12,3.915c3.889,0 8,4.005 8,8.085 0,4.08 -3.927,7.992 -7.928,7.992z"/>' +
        "</svg>";
      toggleBtn.hidden = false;

      syncToggleUi = () => {
        const isNight = root.dataset.theme === "night";
        const label = isNight ? "切换到日间模式" : "切换到夜间模式";
        toggleBtn.setAttribute("aria-label", label);
        toggleBtn.setAttribute("title", label);
        toggleBtn.setAttribute("aria-pressed", String(isNight));
      };

      toggleBtn.addEventListener("click", () => {
        setTheme(root.dataset.theme === "day" ? "night" : "day", true);
      });
    }

    // 2. App 预制主题色切换弹层
    if (colorBtn && colorPopover && swatchGrid) {
      colorBtn.innerHTML = '<span class="theme-color-dot" aria-hidden="true"></span>';
      colorBtn.hidden = false;

      const checkSvg =
        '<svg width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.6" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">' +
        '<path d="M20 6 9 17l-5-5"/></svg>';

      swatchGrid.innerHTML = PRESETS.map(
        (p) =>
          `<button type="button" class="theme-swatch-item" role="radio" aria-checked="false" data-preset-id="${p.id}" title="${p.label}（${p.desc}）">` +
          `<span class="theme-swatch-ring">` +
          `<span class="theme-swatch-circle" style="background:${p.swatch}">${checkSvg}</span>` +
          `</span>` +
          `<span class="theme-swatch-name">${p.label}</span>` +
          `</button>`
      ).join("");

      const swatchBtns = Array.from(swatchGrid.querySelectorAll(".theme-swatch-item"));

      const closePopover = () => {
        if (colorPopover.hidden) return;
        colorPopover.hidden = true;
        colorBtn.setAttribute("aria-expanded", "false");
      };

      const openPopover = () => {
        colorPopover.hidden = false;
        colorBtn.setAttribute("aria-expanded", "true");
      };

      syncColorUi = () => {
        const cur = root.dataset.preset || "coui";
        const meta = PRESETS.find((p) => p.id === cur) || PRESETS[0];
        const dot = colorBtn.querySelector(".theme-color-dot");
        if (dot) dot.style.backgroundColor = meta.swatch;
        const tip = `切换主题预制色（当前：${meta.label}）`;
        colorBtn.setAttribute("aria-label", tip);
        colorBtn.setAttribute("title", tip);
        if (colorCurrentLabel) colorCurrentLabel.textContent = meta.label;
        swatchBtns.forEach((btn) => {
          const active = btn.dataset.presetId === cur;
          btn.classList.toggle("is-active", active);
          btn.setAttribute("aria-checked", String(active));
        });
      };

      colorBtn.addEventListener("click", (e) => {
        e.stopPropagation();
        if (colorPopover.hidden) openPopover();
        else closePopover();
      });

      swatchBtns.forEach((btn) => {
        btn.addEventListener("click", () => {
          setPreset(btn.dataset.presetId, true);
        });
      });

      document.addEventListener("click", (e) => {
        if (!colorPopover.hidden && !colorPopover.contains(e.target) && !colorBtn.contains(e.target)) {
          closePopover();
        }
      });

      document.addEventListener("keydown", (e) => {
        if (e.key === "Escape") closePopover();
      });
    }

    if (systemDark && typeof systemDark.addEventListener === "function") {
      systemDark.addEventListener("change", (event) => {
        try {
          if (localStorage.getItem(themeKey)) return;
        } catch (_) {
          // ignore
        }
        setTheme(event.matches ? "night" : "day", false);
      });
    }

    syncToggleUi();
    syncColorUi();
    document.dispatchEvent(
      new CustomEvent("coui-theme-change", { detail: { theme: root.dataset.theme, preset: root.dataset.preset } })
    );
    window.addEventListener("pageshow", () => {
      root.dataset.theme = readTheme();
      root.dataset.preset = readPreset();
      syncToggleUi();
      syncColorUi();
      document.dispatchEvent(
        new CustomEvent("coui-theme-change", { detail: { theme: root.dataset.theme, preset: root.dataset.preset } })
      );
    });
  });
})();
