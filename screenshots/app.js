(function () {
  "use strict";

  const reducedMotion = window.matchMedia && window.matchMedia("(prefers-reduced-motion: reduce)").matches;

  /* ==================== 1. COUI SegmentedControl 滑动指示器 ==================== */
  function initSegmentedControls() {
    const groups = document.querySelectorAll("[data-coui-segmented]");
    const updaters = [];

    groups.forEach((group) => {
      const thumb = group.querySelector(".coui-segmented-thumb");
      const buttons = Array.from(group.querySelectorAll(".coui-segmented-btn"));
      if (!thumb || buttons.length === 0) return;

      const updateThumb = () => {
        const active = buttons.find((b) => b.classList.contains("is-active")) || buttons[0];
        if (!active) return;
        thumb.style.width = `${active.offsetWidth}px`;
        thumb.style.transform = `translateX(${active.offsetLeft}px)`;
      };

      buttons.forEach((btn) => {
        btn.addEventListener("click", () => {
          buttons.forEach((b) => {
            const isTarget = b === btn;
            b.classList.toggle("is-active", isTarget);
            b.setAttribute("aria-selected", String(isTarget));
          });
          updateThumb();
          group.dispatchEvent(new CustomEvent("coui-segment-change", { detail: btn.dataset.value }));
        });
      });

      updaters.push(updateThumb);
      requestAnimationFrame(updateThumb);
    });

    let rafId = 0;
    window.addEventListener("resize", () => {
      cancelAnimationFrame(rafId);
      rafId = requestAnimationFrame(() => updaters.forEach((fn) => fn()));
    });

    if (document.fonts && document.fonts.ready) {
      document.fonts.ready.then(() => updaters.forEach((fn) => fn()));
    }
  }

  /* ==================== 2. Hero 真实 ColorOS 流体云 + 线路走向条互动 ==================== */
  function initHeroDemo() {
    const fcShell = document.getElementById("fluid-cloud-shell");
    const fcCapsule = document.getElementById("fluid-cloud-capsule");
    const fcCard = document.getElementById("fluid-cloud-card");
    const fcShort = document.getElementById("fc-short");
    const fcSub = document.getElementById("fc-sub");
    const fcTitle = document.getElementById("fc-title");
    const fcContent = document.getElementById("fc-content");
    const fcFill = document.getElementById("fc-progress-fill");
    const fcBus = document.getElementById("fc-tracker-bus");
    const fcDots = Array.from(document.querySelectorAll("#fc-progress-dots span"));
    const fcAlertBtn = document.getElementById("fc-alert-btn");
    const fcStopBtn = document.getElementById("fc-stop-btn");

    const dirBtn = document.getElementById("demo-swap-btn");
    const trackBtn = document.getElementById("demo-track-btn");
    const routeDir = document.getElementById("demo-route-dir");
    const stopPill = document.getElementById("demo-stop-pill");
    const stopOrder = document.getElementById("demo-stop-order");
    const etaMain = document.getElementById("demo-eta-main");
    const etaSub = document.getElementById("demo-eta-sub");
    const badgesWrap = document.getElementById("demo-badges-inline");
    const busChipsWrap = document.getElementById("demo-bus-chips");
    const stopsWrap = document.getElementById("demo-stops");

    if (!dirBtn || !trackBtn || !stopsWrap) return;

    const svgBus =
      '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.1" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">' +
      '<rect width="16" height="16" x="4" y="3" rx="2"/><path d="M4 11h16"/><path d="M8 15h.01"/><path d="M16 15h.01"/></svg>';
    const svgAcc =
      '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.1" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">' +
      '<path d="M13.76 17.5a5 5 0 0 0-6.88-6"/><path d="M18 19v-5.78a1 1 0 0 0-1.196-.98L13 13"/>' +
      '<path d="M4.24 14.5a5 5 0 0 0 6.88 6"/><path d="m5 8 2.527-2.527a1 1 0 0 1 1.091-.215l4.802 2a.5.5 0 0 1 .215.753L11.14 11.5"/>' +
      '<circle cx="16" cy="4" r="1" fill="currentColor"/></svg>';

    const directions = [
      {
        dir: "火车站南广场站 → 厦大（南普陀）站",
        endStop: "厦大（南普陀）站",
        buses: [
          { plate: "9168D", left: "16%", accessible: true, arrived: false, crowd: true },
          { plate: "到站", left: "63%", accessible: true, arrived: true, crowd: false },
        ],
        stops: [
          { name: "火车站南", order: 1, metro: "", eta: "下一班", unit: "11:54", sub: "从 火车站南广场站 发车", short: "1路 等车", fcText: "火车站南：下一班 11:54 发车", pct: 18, tags: ["无障碍"] },
          { name: "梧村站", order: 2, metro: "3号线", cls: "metro-cyan", eta: "1", unit: "分钟", sub: "即将进站 · 约 180 米", short: "即将到站", fcText: "梧村站：即将进站，准备上车", pct: 86, tags: ["舒适", "无障碍"] },
          { name: "金榜公园", order: 3, metro: "", eta: "到站了", unit: "", sub: "9168D 已停靠本站", short: "到站了", fcText: "金榜公园：到站了，快去上车", pct: 100, tags: ["无障碍"] },
          { name: "文灶站", order: 4, metro: "1号线", cls: "metro-orange", eta: "3", unit: "分钟", sub: "还有 2 站 · 约 640 米", short: "1路 2站", fcText: "文灶站：3 分钟 · 还有 2 站", pct: 62, tags: ["舒适", "无障碍"] },
        ],
        defaultStop: 3,
      },
      {
        dir: "厦大（南普陀）站 → 火车站南广场站",
        endStop: "火车站南广场站",
        buses: [
          { plate: "8205F", left: "34%", accessible: false, arrived: false, crowd: true },
          { plate: "到站", left: "86%", accessible: true, arrived: true, crowd: false },
        ],
        stops: [
          { name: "厦大西村", order: 2, metro: "", eta: "4", unit: "分钟", sub: "还有 3 站 · 约 920 米", short: "1路 3站", fcText: "厦大西村：4 分钟 · 还有 3 站", pct: 34, tags: ["舒适"] },
          { name: "镇海路", order: 5, metro: "1号线", cls: "metro-orange", eta: "2", unit: "分钟", sub: "还有 1 站 · 约 380 米", short: "1路 1站", fcText: "镇海路：2 分钟 · 还有 1 站", pct: 74, tags: ["舒适"] },
          { name: "中山公园", order: 7, metro: "", eta: "1", unit: "分钟", sub: "即将进站 · 约 160 米", short: "即将到站", fcText: "中山公园：即将进站，准备上车", pct: 90, tags: ["舒适"] },
          { name: "文灶站", order: 9, metro: "1号线", cls: "metro-orange", eta: "到站了", unit: "", sub: "已停靠本站", short: "到站了", fcText: "文灶站：到站了，快去上车", pct: 100, tags: ["无障碍"] },
        ],
        defaultStop: 2,
      },
    ];

    let dirIndex = 0;
    let stopIndex = directions[0].defaultStop;
    let isTracking = true;
    let fcExpanded = false;
    let alertStops = 2;

    function renderHero() {
      const dir = directions[dirIndex];
      const stop = dir.stops[stopIndex];

      routeDir.textContent = dir.dir;
      stopPill.textContent = stop.name;
      stopOrder.textContent = `第 ${stop.order} 站`;
      etaMain.innerHTML = stop.unit ? `${stop.eta}<small>${stop.unit}</small>` : stop.eta;
      etaSub.textContent = stop.sub;

      badgesWrap.innerHTML = stop.tags
        .map((tag) => {
          const cls = tag === "舒适" ? "coui-pill coui-pill-green" : "coui-pill";
          return `<span class="${cls}">${tag}</span>`;
        })
        .join("");

      busChipsWrap.innerHTML = dir.buses
        .map((b) => {
          const icon = b.accessible ? svgAcc : svgBus;
          const dot = b.crowd ? '<span class="rail-crowd-dot" aria-hidden="true"></span>' : "";
          return `<span class="rail-bus-chip${b.arrived ? " is-arrived" : ""}" style="left:${b.left}">${dot}${icon}${b.plate}</span>`;
        })
        .join("");

      stopsWrap.innerHTML = dir.stops
        .map((s, idx) => {
          const badge = s.metro ? `<span class="metro-badge ${s.cls}">${s.metro}</span>` : "";
          return (
            `<button type="button" class="demo-stop-btn${idx === stopIndex ? " is-current" : ""}" data-stop-idx="${idx}">` +
            `<span class="demo-stop-dot"></span>` +
            `<span class="demo-stop-name">${s.name}</span>` +
            badge +
            `</button>`
          );
        })
        .join("");

      stopsWrap.querySelectorAll(".demo-stop-btn").forEach((btn) => {
        btn.addEventListener("click", () => {
          stopIndex = Number(btn.dataset.stopIdx);
          renderHero();
        });
      });

      trackBtn.classList.toggle("is-tracking", isTracking);
      trackBtn.setAttribute("aria-pressed", String(isTracking));
      trackBtn.innerHTML = isTracking
        ? '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><rect x="6" y="6" width="12" height="12" rx="2"/></svg>结束追踪'
        : '<svg viewBox="0 0 24 24" fill="currentColor" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="M5 5a2 2 0 0 1 3.008-1.728l11.997 6.998a2 2 0 0 1 .003 3.458l-12 7A2 2 0 0 1 5 19z"/></svg>追踪这班车';

      // 更新真实 ColorOS 流体云状态
      fcCapsule.classList.toggle("is-tracking", isTracking);
      fcShell.classList.toggle("is-expanded", fcExpanded && isTracking);
      fcCapsule.setAttribute("aria-expanded", String(fcExpanded && isTracking));
      fcCard.hidden = !(fcExpanded && isTracking);

      fcShort.textContent = isTracking ? stop.short : "点击追踪";
      fcSub.textContent = `乐追 · 候车追踪 · 第${stop.order}站`;
      fcTitle.textContent = `1路 开往 ${dir.endStop}`;
      fcContent.textContent = stop.fcText;
      fcFill.style.width = `${stop.pct}%`;
      fcBus.style.left = `${stop.pct}%`;
      fcAlertBtn.textContent = `提前${alertStops}站提醒`;
      fcDots.forEach((dot, idx) => {
        const threshold = (idx + 1) * 20;
        dot.classList.toggle("is-passed", stop.pct >= threshold);
      });
    }

    fcCapsule.addEventListener("click", () => {
      if (!isTracking) {
        isTracking = true;
        fcExpanded = true;
      } else {
        fcExpanded = !fcExpanded;
      }
      renderHero();
    });

    fcAlertBtn.addEventListener("click", () => {
      alertStops = (alertStops % 3) + 1;
      renderHero();
    });

    fcStopBtn.addEventListener("click", () => {
      isTracking = false;
      fcExpanded = false;
      renderHero();
    });

    dirBtn.addEventListener("click", () => {
      dirIndex = (dirIndex + 1) % directions.length;
      stopIndex = directions[dirIndex].defaultStop;
      renderHero();
    });

    trackBtn.addEventListener("click", () => {
      isTracking = !isTracking;
      if (!isTracking) fcExpanded = false;
      renderHero();
    });

    renderHero();
  }

  /* ==================== 3. 特色交互体验馆（#playground） ==================== */
  function initPlayground() {
    // 顶层 4 体验 Tab
    const pgSeg = document.getElementById("pg-segmented");
    const pgPanels = Array.from(document.querySelectorAll("[data-pg-panel]"));
    if (pgSeg) {
      pgSeg.addEventListener("coui-segment-change", (e) => {
        const target = e.detail;
        pgPanels.forEach((p) => {
          p.hidden = p.dataset.pgPanel !== target;
        });
      });
    }

    // ---- (A) COUI-Kit 融球底栏体验 ----
    const mbWrap = document.getElementById("mb-bar-wrap");
    const mbIndicator = document.getElementById("mb-tab-indicator");
    const mbTabs = Array.from(document.querySelectorAll(".mb-tab-btn"));
    const mbRightFab = document.getElementById("mb-fab-right-ui");
    const mbLeftFab = document.getElementById("mb-fab-left-ui");
    const mbSwitchLeft = document.getElementById("mb-switch-left");
    const mbSwitchRight = document.getElementById("mb-switch-right");
    const mbStatusPill = document.getElementById("mb-status-pill");
    const mbPreviewTitle = document.getElementById("mb-preview-title");
    const mbPreviewBadge = document.getElementById("mb-preview-badge");
    const mbPreviewDesc = document.getElementById("mb-preview-desc");
    const mbPreviewChips = document.getElementById("mb-preview-chips");
    const mbToast = document.getElementById("mb-toast");

    if (mbWrap && mbTabs.length === 4) {
      let currentTab = 0;
      let allowLeft = true;
      let allowRight = true;
      let widenTimer = 0;
      let toastTimer = 0;

      const svgQr =
        '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">' +
        '<rect width="5" height="5" x="3" y="3" rx="1"/><rect width="5" height="5" x="16" y="3" rx="1"/><rect width="5" height="5" x="3" y="16" rx="1"/>' +
        '<path d="M21 16h-3a2 2 0 0 0-2 2v3"/><path d="M21 21v.01"/><path d="M12 7v3a2 2 0 0 1-2 2H7"/><path d="M12 21v-1"/></svg>';
      const svgPlus =
        '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.4" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">' +
        '<path d="M5 12h14"/><path d="M12 5v14"/></svg>';

      const tabPages = [
        {
          title: "公交首页",
          badge: "双侧融球",
          desc: "左右两侧分别融出「搜索」无色玻璃球与「乘车码」彩色球，兼顾高频检索与刷码乘车。",
          chips: ["左侧：透明搜索融球", "右侧：彩色乘车码融球"],
        },
        {
          title: "路线规划",
          badge: "无 FAB 宽底栏",
          desc: "切至路线页后，两侧 FAB 先平滑融入中间胶囊，随后底栏自动拉宽至完整比例，视野更舒展。",
          chips: ["无 FAB 自动拉宽", "3D 地图常驻不重建"],
        },
        {
          title: "定时提醒",
          badge: "右侧新建融球",
          desc: "左侧搜索球融入底栏，右侧切换为 COUI 原厂加号融球，一键新建通勤定时与自动追踪。",
          chips: ["右侧：COUI 加号融球", "内联时分滚轮"],
        },
        {
          title: "设置",
          badge: "无 FAB 宽底栏",
          desc: "设置页同样自动收起左右融球并展开宽底栏；设置图标采用 COUI 原厂 Filled / Outlined 选中配对。",
          chips: ["无 FAB 自动拉宽", "COUI Setting 选中配对"],
        },
      ];

      function showMbToast(text) {
        if (!mbToast) return;
        mbToast.textContent = text;
        mbToast.classList.add("is-show");
        clearTimeout(toastTimer);
        toastTimer = setTimeout(() => mbToast.classList.remove("is-show"), 1800);
      }

      function syncMetaball() {
        clearTimeout(widenTimer);
        const showLeft = currentTab === 0 && allowLeft;
        const showRight = (currentTab === 0 && allowRight) || currentTab === 2;
        const wantWide = !showLeft && !showRight;

        // 先更新选中页签与指示器
        mbTabs.forEach((btn, idx) => {
          const active = idx === currentTab;
          btn.classList.toggle("is-active", active);
          btn.setAttribute("aria-selected", String(active));
        });
        mbIndicator.style.transform = `translateX(${currentTab * 100}%)`;

        // 更新右侧 FAB 图标（首页乘车码，定时页 COUI 加号）
        if (currentTab === 2) {
          mbRightFab.innerHTML = svgPlus;
          mbRightFab.setAttribute("aria-label", "新建定时");
        } else {
          mbRightFab.innerHTML = svgQr;
          mbRightFab.setAttribute("aria-label", "乘车码");
        }

        // 严格复现 App 时序：无 FAB 时先让融球吸入胶囊再拉宽；有 FAB 时先收窄再吐出融球
        if (wantWide) {
          mbWrap.classList.add("no-left", "no-right");
          widenTimer = setTimeout(() => {
            mbWrap.classList.add("is-wide");
          }, 220);
        } else {
          const wasWide = mbWrap.classList.contains("is-wide");
          mbWrap.classList.remove("is-wide");
          const applyFabs = () => {
            mbWrap.classList.toggle("no-left", !showLeft);
            mbWrap.classList.toggle("no-right", !showRight);
          };
          if (wasWide) {
            widenTimer = setTimeout(applyFabs, 160);
          } else {
            applyFabs();
          }
        }

        const page = tabPages[currentTab];
        mbPreviewTitle.textContent = page.title;
        mbPreviewBadge.textContent = wantWide ? "无 FAB · 已拉宽" : showLeft && showRight ? "双侧融球展开" : "单侧融球展开";
        mbPreviewDesc.textContent = page.desc;
        mbPreviewChips.innerHTML = page.chips.map((c) => `<span class="coui-pill coui-pill-neutral">${c}</span>`).join("");
        mbStatusPill.textContent = wantWide
          ? "当前：无 FAB · 胶囊底栏已自动拉宽"
          : showLeft && showRight
          ? "当前：左右双融球已从底栏融出"
          : showLeft
          ? "当前：仅左侧搜索融球展开"
          : "当前：仅右侧彩色融球展开";
      }

      mbTabs.forEach((btn, idx) => {
        btn.addEventListener("click", () => {
          currentTab = idx;
          syncMetaball();
        });
      });

      mbLeftFab.addEventListener("click", () => showMbToast("已触发「搜索」悬浮融球"));
      mbRightFab.addEventListener("click", () =>
        showMbToast(currentTab === 2 ? "已触发「新建定时」COUI 加号融球" : "已触发「快捷乘车码」彩色融球")
      );

      if (mbSwitchLeft) {
        mbSwitchLeft.addEventListener("click", () => {
          allowLeft = !allowLeft;
          mbSwitchLeft.setAttribute("aria-checked", String(allowLeft));
          if (currentTab !== 0) currentTab = 0;
          syncMetaball();
        });
      }
      if (mbSwitchRight) {
        mbSwitchRight.addEventListener("click", () => {
          allowRight = !allowRight;
          mbSwitchRight.setAttribute("aria-checked", String(allowRight));
          if (currentTab !== 0) currentTab = 0;
          syncMetaball();
        });
      }

      syncMetaball();
    }

    // ---- (B) 切换城市双箭头呼吸（无旋转）----
    const cityTrigger = document.getElementById("city-trigger");
    const cityTitleRoll = document.getElementById("city-title-roll");
    const cityChips = Array.from(document.querySelectorAll(".city-chip-btn"));
    if (cityTrigger && cityTitleRoll && cityChips.length > 0) {
      let cityOpen = false;
      cityTrigger.addEventListener("click", () => {
        cityOpen = !cityOpen;
        cityTrigger.classList.toggle("is-open", cityOpen);
        cityTrigger.setAttribute("aria-expanded", String(cityOpen));
      });

      cityChips.forEach((chip) => {
        chip.addEventListener("click", () => {
          const nextCity = chip.dataset.city;
          cityChips.forEach((c) => c.classList.toggle("is-active", c === chip));
          cityOpen = false;
          cityTrigger.classList.remove("is-open");
          cityTrigger.setAttribute("aria-expanded", "false");

          cityTitleRoll.classList.add("is-rolling");
          cityTrigger.classList.add("is-ripple");
          setTimeout(() => {
            cityTitleRoll.textContent = nextCity;
            cityTitleRoll.classList.remove("is-rolling");
          }, 150);
          setTimeout(() => {
            cityTrigger.classList.remove("is-ripple");
          }, 420);
        });
      });
    }

    // ---- (C) 同站多线「一起等」+ 定时内联滚轮 ----
    const watchRows = Array.from(document.querySelectorAll(".watch-row"));
    const watchSummary = document.getElementById("watch-summary-text");
    if (watchRows.length > 0 && watchSummary) {
      function updateWatchSummary() {
        const picked = watchRows.filter((r) => r.classList.contains("is-checked"));
        if (picked.length === 0) {
          watchSummary.textContent = "请勾选至少 1 条经停本站的线路";
          return;
        }
        const fastest = picked.reduce((best, r) =>
          Number(r.dataset.eta) < Number(best.dataset.eta) ? r : best
        );
        watchSummary.textContent = `一起等 ${picked.length} 条 · 最快 ${fastest.dataset.line}（${fastest.dataset.eta} 分钟到站）`;
      }
      watchRows.forEach((row) => {
        row.addEventListener("click", () => {
          row.classList.toggle("is-checked");
          row.setAttribute("aria-pressed", String(row.classList.contains("is-checked")));
          updateWatchSummary();
        });
      });
      updateWatchSummary();
    }

    const hourVal = document.getElementById("wheel-hour-val");
    const minVal = document.getElementById("wheel-min-val");
    const wheelButtons = Array.from(document.querySelectorAll("[data-wheel-delta]"));
    if (hourVal && minVal) {
      let h = 7;
      let m = 30;
      const pad = (n) => String(n).padStart(2, "0");
      wheelButtons.forEach((btn) => {
        btn.addEventListener("click", () => {
          const target = btn.dataset.wheelTarget;
          const delta = Number(btn.dataset.wheelDelta);
          if (target === "hour") {
            h = (h + delta + 24) % 24;
            hourVal.textContent = pad(h);
          } else {
            m = (m + delta + 60) % 60;
            minVal.textContent = pad(m);
          }
        });
      });
    }

    document.querySelectorAll(".day-chip").forEach((chip) => {
      chip.addEventListener("click", () => {
        chip.classList.toggle("is-on");
        chip.setAttribute("aria-pressed", String(chip.classList.contains("is-on")));
      });
    });

    const reminderAutoSwitch = document.getElementById("reminder-auto-switch");
    if (reminderAutoSwitch) {
      reminderAutoSwitch.addEventListener("click", () => {
        const next = reminderAutoSwitch.getAttribute("aria-checked") !== "true";
        reminderAutoSwitch.setAttribute("aria-checked", String(next));
      });
    }

    // ---- (D) 长辈关怀模式对比 ----
    const elderSwitch = document.getElementById("elder-mode-switch");
    const elderPreview = document.getElementById("elder-preview");
    const elderHeadline = document.getElementById("elder-headline");
    const elderSub = document.getElementById("elder-sub");
    if (elderSwitch && elderPreview) {
      elderSwitch.addEventListener("click", () => {
        const isElder = elderSwitch.getAttribute("aria-checked") !== "true";
        elderSwitch.setAttribute("aria-checked", String(isElder));
        elderPreview.classList.toggle("is-elder", isElder);
        elderHeadline.textContent = isElder ? "1路 车到站了！快去文灶站上车" : "1路 · 文灶站 · 3 分钟";
        elderSub.textContent = isElder
          ? "整屏绿幕强提醒 · 2 倍大字不裁切 · 64dp 超大触控按钮"
          : "标准 COUI 模式：卡片紧凑展示剩余站数、拥挤度与走向条";
      });
    }
  }

  /* ==================== 4. 深度特性 Tab 切换 ==================== */
  function initDeepTabs() {
    const seg = document.getElementById("deep-segmented");
    if (!seg) return;
    const panels = Array.from(document.querySelectorAll("[data-deep-panel]"));

    seg.addEventListener("coui-segment-change", (e) => {
      const target = e.detail;
      panels.forEach((panel) => {
        panel.hidden = panel.dataset.deepPanel !== target;
      });
    });
  }

  /* ==================== 5. COUI 下载地址弹层（蓝奏云 + Release） ==================== */
  function initDownloadSheet() {
    const backdrop = document.getElementById("download-sheet-backdrop");
    const closeBtn = document.getElementById("dl-sheet-close-btn");
    const copyPwdBtn = document.getElementById("dl-copy-pwd-btn");
    const copyAndOpenBtn = document.getElementById("dl-copy-open-btn");
    const triggers = Array.from(document.querySelectorAll("[data-open-download]"));
    if (!backdrop || !closeBtn) return;

    let lastFocused = null;
    let copyTimer = 0;

    function openDownloadSheet() {
      lastFocused = document.activeElement;
      backdrop.hidden = false;
      document.body.style.overflow = "hidden";
      closeBtn.focus();
    }

    function closeDownloadSheet() {
      if (backdrop.hidden) return;
      backdrop.hidden = true;
      document.body.style.overflow = "";
      if (lastFocused && typeof lastFocused.focus === "function") {
        lastFocused.focus();
      }
    }

    async function copyPassword(showFeedback) {
      const pwd = "zyoux";
      let ok = false;
      if (navigator.clipboard && navigator.clipboard.writeText) {
        try {
          await navigator.clipboard.writeText(pwd);
          ok = true;
        } catch (_) {
          ok = false;
        }
      }
      if (!ok) {
        const ta = document.createElement("textarea");
        ta.value = pwd;
        ta.style.position = "fixed";
        ta.style.opacity = "0";
        document.body.appendChild(ta);
        ta.select();
        try { ok = document.execCommand("copy"); } catch (_) { ok = false; }
        document.body.removeChild(ta);
      }
      if (showFeedback && copyPwdBtn) {
        copyPwdBtn.textContent = ok ? "已复制 zyoux ✓" : "密码：zyoux";
        copyPwdBtn.classList.add("is-copied");
        clearTimeout(copyTimer);
        copyTimer = setTimeout(() => {
          copyPwdBtn.textContent = "复制密码";
          copyPwdBtn.classList.remove("is-copied");
        }, 2200);
      }
    }

    triggers.forEach((el) => {
      el.addEventListener("click", (e) => {
        e.preventDefault();
        openDownloadSheet();
      });
    });

    closeBtn.addEventListener("click", closeDownloadSheet);
    backdrop.addEventListener("click", (e) => {
      if (e.target === backdrop) closeDownloadSheet();
    });
    if (copyPwdBtn) {
      copyPwdBtn.addEventListener("click", () => copyPassword(true));
    }
    if (copyAndOpenBtn) {
      copyAndOpenBtn.addEventListener("click", () => {
        copyPassword(true);
      });
    }

    document.addEventListener("keydown", (e) => {
      if (!backdrop.hidden && e.key === "Escape") closeDownloadSheet();
    });
  }

  /* ==================== 6. 界面预览画廊筛选 + COUI Sheet Lightbox ==================== */
  function initGalleryAndSheet() {
    const seg = document.getElementById("gallery-segmented");
    const cards = Array.from(document.querySelectorAll(".shot-card"));
    const backdrop = document.getElementById("shot-sheet-backdrop");
    const closeBtn = document.getElementById("sheet-close-btn");
    const downloadLink = document.getElementById("sheet-download-link");
    const titleEl = document.getElementById("sheet-title");
    const imgEl = document.getElementById("sheet-img");
    const captionEl = document.getElementById("sheet-caption");
    const prevBtn = document.getElementById("sheet-prev-btn");
    const nextBtn = document.getElementById("sheet-next-btn");

    if (!backdrop || cards.length === 0) return;

    let visibleCards = cards.slice();
    let activeIdx = 0;
    let lastFocused = null;

    if (seg) {
      seg.addEventListener("coui-segment-change", (e) => {
        const filter = e.detail;
        visibleCards = [];
        cards.forEach((card) => {
          const match = filter === "all" || card.dataset.mode === filter;
          card.hidden = !match;
          if (match) visibleCards.push(card);
        });
      });
    }

    function showCard(index) {
      if (visibleCards.length === 0) return;
      activeIdx = (index + visibleCards.length) % visibleCards.length;
      const card = visibleCards[activeIdx];
      titleEl.textContent = `${card.dataset.title} (${activeIdx + 1}/${visibleCards.length})`;
      imgEl.src = card.dataset.src;
      imgEl.alt = card.dataset.title;
      captionEl.textContent = card.dataset.desc;
      downloadLink.href = card.dataset.src;
    }

    function openSheet(card) {
      lastFocused = document.activeElement;
      const idx = visibleCards.indexOf(card);
      showCard(idx >= 0 ? idx : 0);
      backdrop.hidden = false;
      document.body.style.overflow = "hidden";
      closeBtn.focus();
    }

    function closeSheet() {
      if (backdrop.hidden) return;
      backdrop.hidden = true;
      document.body.style.overflow = "";
      if (lastFocused && typeof lastFocused.focus === "function") {
        lastFocused.focus();
      }
    }

    cards.forEach((card) => card.addEventListener("click", () => openSheet(card)));
    closeBtn.addEventListener("click", closeSheet);
    prevBtn.addEventListener("click", () => showCard(activeIdx - 1));
    nextBtn.addEventListener("click", () => showCard(activeIdx + 1));

    backdrop.addEventListener("click", (e) => {
      if (e.target === backdrop) closeSheet();
    });

    document.addEventListener("keydown", (e) => {
      if (backdrop.hidden) return;
      if (e.key === "Escape") closeSheet();
      if (e.key === "ArrowLeft") showCard(activeIdx - 1);
      if (e.key === "ArrowRight") showCard(activeIdx + 1);
    });
  }

  /* ==================== 7. FAQ 手风琴 ==================== */
  function initFaq() {
    document.querySelectorAll(".faq-row").forEach((row) => {
      const btn = row.querySelector(".faq-item");
      if (!btn) return;
      btn.addEventListener("click", () => {
        const nextOpen = !row.classList.contains("is-open");
        row.classList.toggle("is-open", nextOpen);
        btn.setAttribute("aria-expanded", String(nextOpen));
      });
    });
  }

  /* ==================== 8. 顶栏导航高亮与移动端菜单 ==================== */
  function initNavigation() {
    const menuBtn = document.getElementById("mobile-menu-btn");
    const mobileSheet = document.getElementById("mobile-nav-sheet");
    const navLinks = Array.from(document.querySelectorAll(".nav-links .nav-link"));

    if (menuBtn && mobileSheet) {
      const closeMenu = () => {
        mobileSheet.hidden = true;
        menuBtn.setAttribute("aria-expanded", "false");
      };

      menuBtn.addEventListener("click", (e) => {
        e.stopPropagation();
        const willOpen = mobileSheet.hidden;
        mobileSheet.hidden = !willOpen;
        menuBtn.setAttribute("aria-expanded", String(willOpen));
      });

      mobileSheet.querySelectorAll("a, button").forEach((el) => {
        el.addEventListener("click", closeMenu);
      });

      document.addEventListener("click", (e) => {
        if (!mobileSheet.hidden && !mobileSheet.contains(e.target) && e.target !== menuBtn) {
          closeMenu();
        }
      });
    }

    if ("IntersectionObserver" in window && navLinks.length > 0) {
      const sections = navLinks.map((a) => document.querySelector(a.getAttribute("href"))).filter(Boolean);
      const observer = new IntersectionObserver(
        (entries) => {
          entries.forEach((entry) => {
            if (!entry.isIntersecting) return;
            const id = `#${entry.target.id}`;
            navLinks.forEach((link) => {
              link.classList.toggle("is-active", link.getAttribute("href") === id);
            });
          });
        },
        { rootMargin: "-25% 0px -60% 0px", threshold: 0 }
      );
      sections.forEach((sec) => observer.observe(sec));
    }
  }

  /* ==================== 9. 滚动渐显 + 作者头像长按加速彩蛋 ==================== */
  function initRevealAndAvatar() {
    const reveals = document.querySelectorAll(".reveal");
    if (!reducedMotion && "IntersectionObserver" in window) {
      const observer = new IntersectionObserver(
        (entries) => {
          entries.forEach((entry) => {
            if (entry.isIntersecting) {
              entry.target.classList.add("is-visible");
              observer.unobserve(entry.target);
            }
          });
        },
        { threshold: 0.08 }
      );
      reveals.forEach((el) => observer.observe(el));
    } else {
      reveals.forEach((el) => el.classList.add("is-visible"));
    }

    const avatarWrap = document.getElementById("author-avatar");
    const avatarImg = avatarWrap && avatarWrap.querySelector("img");
    if (!avatarWrap || !avatarImg || reducedMotion) return;

    let angle = 0;
    let speed = 30;
    let pressing = false;
    let lastTime = performance.now();

    function tick(now) {
      const dt = Math.min((now - lastTime) / 1000, 0.05);
      lastTime = now;
      const targetSpeed = pressing ? 960 : 30;
      speed += (targetSpeed - speed) * Math.min(1, dt * (pressing ? 3.5 : 4.2));
      angle = (angle + speed * dt) % 360;
      avatarImg.style.transform = `rotate(${angle.toFixed(2)}deg)`;
      requestAnimationFrame(tick);
    }

    avatarWrap.addEventListener("pointerdown", () => { pressing = true; });
    window.addEventListener("pointerup", () => { pressing = false; });
    window.addEventListener("pointercancel", () => { pressing = false; });
    requestAnimationFrame(tick);
  }

  document.addEventListener("DOMContentLoaded", () => {
    initSegmentedControls();
    initHeroDemo();
    initPlayground();
    initDeepTabs();
    initDownloadSheet();
    initGalleryAndSheet();
    initFaq();
    initNavigation();
    initRevealAndAvatar();
  });
})();
