(function () {
  "use strict";

  const C = window.CouiWeb;
  const reducedMotion = window.matchMedia && window.matchMedia("(prefers-reduced-motion: reduce)").matches;

  // 100% 源自 ReTrackr ic_qr_code.xml（Lucide qr-code v1.96.0）
  const SVG_QR =
    '<svg width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">' +
    '<path d="M 4 3 h 3 a 1 1 0 0 1 1 1 v 3 a 1 1 0 0 1 -1 1 h -3 a 1 1 0 0 1 -1 -1 v -3 a 1 1 0 0 1 1 -1 z"/>' +
    '<path d="M 17 3 h 3 a 1 1 0 0 1 1 1 v 3 a 1 1 0 0 1 -1 1 h -3 a 1 1 0 0 1 -1 -1 v -3 a 1 1 0 0 1 1 -1 z"/>' +
    '<path d="M 4 16 h 3 a 1 1 0 0 1 1 1 v 3 a 1 1 0 0 1 -1 1 h -3 a 1 1 0 0 1 -1 -1 v -3 a 1 1 0 0 1 1 -1 z"/>' +
    '<path d="M21 16h-3a2 2 0 0 0-2 2v3"/><path d="M21 21v.01"/><path d="M12 7v3a2 2 0 0 1-2 2H7"/>' +
    '<path d="M3 12h.01"/><path d="M12 3h.01"/><path d="M12 16v.01"/><path d="M16 12h1"/><path d="M21 12v.01"/><path d="M12 21v-1"/></svg>';

  // 100% 源自 COUI-Kit coui_add_filled.xml（CouiIcons.Filled.Add）
  const SVG_COUI_ADD =
    '<svg width="20" height="20" viewBox="0 0 24 24" fill="currentColor" aria-hidden="true">' +
    '<path fill-rule="evenodd" d="M12.3,1.8C12.852,1.8 13.3,2.248 13.3,2.8V11.3H21.8C22.352,11.3 22.8,11.748 22.8,12.3C22.8,12.852 22.352,13.3 21.8,13.3H13.3V21.8C13.3,22.352 12.852,22.8 12.3,22.8C11.748,22.8 11.3,22.352 11.3,21.8V13.3H2.8C2.248,13.3 1.8,12.852 1.8,12.3C1.8,11.748 2.248,11.3 2.8,11.3H11.3V2.8C11.3,2.248 11.748,1.8 12.3,1.8Z"/></svg>';

  // 100% 源自 ReTrackr ic_bus.xml（Lucide bus-front）
  const SVG_BUS =
    '<svg width="12" height="12" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">' +
    '<path d="M4 6 2 7"/><path d="M10 6h4"/><path d="m22 7-2-1"/><rect width="16" height="16" x="4" y="3" rx="2"/>' +
    '<path d="M4 11h16"/><path d="M8 15h.01"/><path d="M16 15h.01"/><path d="M6 19v2"/><path d="M18 21v-2"/></svg>';

  // 100% 源自 ReTrackr ic_accessible.xml（Lucide accessibility）
  const SVG_ACC =
    '<svg width="12" height="12" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">' +
    '<path d="M13.76 17.5a5 5 0 0 0-6.88-6"/><path d="M18 19v-5.78a1 1 0 0 0-1.196-.98L13 13"/>' +
    '<path d="M4.24 14.5a5 5 0 0 0 6.88 6"/><path d="m5 8 2.527-2.527a1 1 0 0 1 1.091-.215l4.802 2a.5.5 0 0 1 .215.753L11.14 11.5"/>' +
    '<circle cx="16" cy="4" r="1" fill="currentColor"/></svg>';

  // 100% 源自 ReTrackr ic_place.xml（Lucide map-pin）
  const SVG_PIN =
    '<svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">' +
    '<path d="M20 10c0 4.993-5.539 10.193-7.399 11.799a1 1 0 0 1-1.202 0C9.539 20.193 4 14.993 4 10a8 8 0 0 1 16 0"/>' +
    '<circle cx="12" cy="10" r="3"/></svg>';

  /* ==================== 1. ReTrackr 功能与布局演示机（非 1:1 效果） ==================== */
  function initPhoneSimulator() {
    const phoneScreen = document.getElementById("phone-screen");
    const phoneNavRoot = document.getElementById("phone-cnb");
    if (!phoneScreen || !phoneNavRoot) return;

    const pages = Array.from(phoneScreen.querySelectorAll(".app-page"));
    const phoneToast = document.getElementById("phone-toast");
    let toastTimer = 0;

    function showToast(msg) {
      if (!phoneToast) return;
      phoneToast.textContent = msg;
      phoneToast.classList.add("is-show");
      clearTimeout(toastTimer);
      toastTimer = setTimeout(() => phoneToast.classList.remove("is-show"), 1900);
    }

    const appState = {
      tab: 0, // 0 公交, 1 路线, 2 定时, 3 设置
      city: "厦门",
      isSearching: false,
      favGroup: "all",
      tracking: true,
      watchLinesText: null, // 若开启「一起等」则显示多线标题
      alertStops: 2,
      favLimit: 4,
      railMode: "横向走向条",
      accuracy: "模糊（约 100 米）",
      showSearchFab: true,
      showTransitFab: true,
      elderMode: false,
      dirIdx: 0,
      stopIdx: 3,
      lineFav: true,
      fcExpanded: false,
      rpOrigin: "我的位置",
      rpDest: "厦大（南普陀）",
      rpSchemeIdx: 0,
    };

    const lineDirs = [
      {
        dir: "火车站南广场站 → 厦大（南普陀）站",
        end: "厦大（南普陀）站",
        buses: [
          { plate: "9168D", left: "14%", stopOrder: 1, acc: true, arrived: false },
          { plate: "到站", left: "50%", stopOrder: 3, acc: true, arrived: true },
        ],
        stops: [
          { name: "火车站南广场", order: 1, metro: "", eta: "下一班", unit: "11:54", detail: "从始发站发车", facts: ["28km/h"], next: "下一辆 12:02 发车", short: "1路 等车", fc: "火车站南广场：下一班 11:54", pct: 16 },
          { name: "梧村站", order: 2, metro: "3号线", cls: "metro-cyan", eta: "1", unit: "分钟", detail: "即将进站", facts: ["180米", "9168D", "舒适"], next: "下一辆 6 分钟 · 4 站", short: "即将到站", fc: "梧村站：即将进站，准备上车", pct: 86 },
          { name: "金榜公园", order: 3, metro: "", eta: "到站了", unit: "", detail: "已停靠本站", facts: ["9168D", "无障碍"], next: "下一辆 7 分钟 · 5 站", short: "到站了", fc: "金榜公园：到站了，快去上车", pct: 100 },
          { name: "文灶站", order: 4, metro: "1号线", cls: "metro-orange", eta: "3", unit: "分钟", detail: "还有 2 站", facts: ["640米", "9168D", "28km/h", "无障碍"], next: "下一辆 8 分钟 · 5 站", short: "1路 2站", fc: "文灶站：3 分钟 · 还有 2 站", pct: 62 },
          { name: "将军祠站", order: 5, metro: "", eta: "5", unit: "分钟", detail: "还有 3 站", facts: ["1.2公里", "9168D"], next: "下一辆 11 分钟 · 6 站", short: "1路 3站", fc: "将军祠站：5 分钟 · 还有 3 站", pct: 46 },
        ],
      },
      {
        dir: "厦大（南普陀）站 → 火车站南广场站",
        end: "火车站南广场站",
        buses: [
          { plate: "8205F", left: "30%", stopOrder: 5, acc: false, arrived: false },
          { plate: "到站", left: "70%", stopOrder: 9, acc: true, arrived: true },
        ],
        stops: [
          { name: "厦大西村", order: 2, metro: "", eta: "4", unit: "分钟", detail: "还有 3 站", facts: ["920米", "8205F"], next: "下一辆 9 分钟", short: "1路 3站", fc: "厦大西村：4 分钟 · 还有 3 站", pct: 34 },
          { name: "镇海路站", order: 5, metro: "1号线", cls: "metro-orange", eta: "2", unit: "分钟", detail: "还有 1 站", facts: ["380米", "8205F", "舒适"], next: "下一辆 7 分钟", short: "1路 1站", fc: "镇海路站：2 分钟 · 还有 1 站", pct: 74 },
          { name: "中山公园", order: 7, metro: "", eta: "1", unit: "分钟", detail: "即将进站", facts: ["160米", "8205F"], next: "下一辆 6 分钟", short: "即将到站", fc: "中山公园：即将进站，准备上车", pct: 90 },
          { name: "文灶站", order: 9, metro: "1号线", cls: "metro-orange", eta: "到站了", unit: "", detail: "已停靠本站", facts: ["8205F", "无障碍"], next: "下一辆 5 分钟", short: "到站了", fc: "文灶站：到站了，快去上车", pct: 100 },
          { name: "火车站南", order: 12, metro: "3号线", cls: "metro-cyan", eta: "6", unit: "分钟", detail: "还有 4 站", facts: ["1.5公里", "8205F"], next: "下一辆 12 分钟", short: "1路 4站", fc: "火车站南：6 分钟 · 还有 4 站", pct: 40 },
        ],
      },
    ];

    const routeSchemes = [
      {
        label: "最快",
        mins: "24 分钟",
        sub: "直达",
        segs: [
          { cls: "rp-seg-walk", text: "步 3分" },
          { cls: "rp-seg-bus", text: "1路 · 11站" },
          { cls: "rp-seg-walk", text: "步 2分" },
        ],
        legs: [{ leg: "第 1 程", lines: ["1路", "或 21路"] }],
        pathD: "M 64 185 L 122 185 L 122 252 L 246 252 L 246 340 L 296 340",
      },
      {
        label: "少换乘",
        mins: "27 分钟",
        sub: "换乘1次",
        segs: [
          { cls: "rp-seg-walk", text: "步 2分" },
          { cls: "rp-seg-bus", text: "21路 · 5站" },
          { cls: "rp-seg-bus-alt", text: "45路 · 6站" },
        ],
        legs: [
          { leg: "第 1 程", lines: ["21路"] },
          { leg: "第 2 程", lines: ["45路", "或 2路"] },
        ],
        pathD: "M 64 185 L 182 185 L 182 288 L 296 288 L 296 340",
      },
      {
        label: "少步行",
        mins: "31 分钟",
        sub: "步行160m",
        segs: [
          { cls: "rp-seg-walk", text: "步 1分" },
          { cls: "rp-seg-bus", text: "45路 · 13站" },
        ],
        legs: [{ leg: "第 1 程", lines: ["45路"] }],
        pathD: "M 64 185 L 64 316 L 210 316 L 296 340",
      },
    ];

    // ---- 流体云 + 首页追踪卡 + 线路详情 ----
    const fcCapsule = document.getElementById("phone-fc-capsule");
    const fcShort = document.getElementById("phone-fc-short");
    const fcCard = document.getElementById("phone-fc-card");
    const fcCollapseBtn = document.getElementById("phone-fc-collapse");
    const fcSub = document.getElementById("phone-fc-sub");
    const fcTitle = document.getElementById("phone-fc-title");
    const fcContent = document.getElementById("phone-fc-content");
    const fcFill = document.getElementById("phone-fc-fill");
    const fcBus = document.getElementById("phone-fc-bus");
    const fcDots = Array.from(document.querySelectorAll("#phone-fc-dots span"));
    const fcAlertBtn = document.getElementById("phone-fc-alert");
    const fcStopBtn = document.getElementById("phone-fc-stop");

    const homeTrackCard = document.getElementById("home-tracking-card");
    const homeTrackTitle = document.getElementById("home-tc-title");
    const homeTrackNum = document.getElementById("home-tc-numeral");
    const homeTrackDetail = document.getElementById("home-tc-detail");
    const homeTrackStop = document.getElementById("home-tc-stop");

    const ldOverlay = document.getElementById("phone-line-detail");
    const ldBack = document.getElementById("ld-back-btn");
    const ldClock = document.getElementById("ld-clock-btn");
    const ldFav = document.getElementById("ld-fav-btn");
    const ldDirTitle = document.getElementById("ld-dir-title");
    const ldStopChip = document.getElementById("ld-stop-chip");
    const ldStopStatus = document.getElementById("ld-stop-status");
    const ldHeadline = document.getElementById("ld-headline");
    const ldFacts = document.getElementById("ld-facts");
    const ldNextText = document.getElementById("ld-next-text");
    const ldHorizWrap = document.getElementById("ld-rail-horiz");
    const ldVertWrap = document.getElementById("ld-rail-vert");
    const ldBusLayer = document.getElementById("ld-bus-layer");
    const ldStopsGrid = document.getElementById("ld-stops-grid");
    const ldLocateBtn = document.getElementById("ld-locate-btn");
    const ldTrackBtn = document.getElementById("ld-track-btn");
    const ldSwapBtn = document.getElementById("ld-swap-btn");
    const ldCodeBtn = document.getElementById("ld-code-btn");

    // ---- 站点详情二级页（StopDetailScreen · 一起等） ----
    const stopOverlay = document.getElementById("phone-stop-detail");
    const stopBackBtn = document.getElementById("stop-back-btn");
    const stopWatchBtn = document.getElementById("stop-watch-btn");
    const stopWatchRows = Array.from(document.querySelectorAll(".stop-watch-row"));

    function renderTrackingAndLine() {
      const dir = lineDirs[appState.dirIdx];
      const stop = dir.stops[appState.stopIdx];

      const expanded = appState.tracking && appState.fcExpanded;
      fcCapsule.hidden = !appState.tracking || expanded;
      fcCapsule.setAttribute("aria-expanded", String(expanded));
      fcCard.hidden = !expanded;
      if (appState.watchLinesText) {
        fcShort.textContent = "一起等 2分";
        fcSub.textContent = "乐追 · 一起等 · 文灶站";
        fcTitle.textContent = appState.watchLinesText;
        fcContent.textContent = "45路 即将进站 · 1路 3 分钟";
        fcFill.style.width = "84%";
        fcBus.style.left = "84%";
        homeTrackTitle.textContent = appState.watchLinesText;
        homeTrackNum.innerHTML = '2<small>分钟</small>';
        homeTrackDetail.textContent = "文灶站 一起等 · 45路 最快到达";
      } else {
        fcShort.textContent = stop.short;
        fcSub.textContent = `乐追 · 候车追踪 · 第${stop.order}站`;
        fcTitle.textContent = `1路 开往 ${dir.end}`;
        fcContent.textContent = stop.fc;
        fcFill.style.width = `${stop.pct}%`;
        fcBus.style.left = `${stop.pct}%`;
        homeTrackTitle.textContent = `1路 · ${stop.name}`;
        homeTrackNum.innerHTML = stop.unit ? `${stop.eta}<small>${stop.unit}</small>` : stop.eta;
        homeTrackDetail.textContent = `${stop.detail} · 开往 ${dir.end}`;
      }
      fcAlertBtn.textContent = `提前${appState.alertStops}站提醒`;
      const pctNum = appState.watchLinesText ? 84 : stop.pct;
      fcDots.forEach((d, idx) => d.classList.toggle("is-passed", pctNum >= (idx + 1) * 20));
      homeTrackCard.hidden = !appState.tracking;

      // LineDetailScreen（响应设置页横向/竖向走向条）
      ldDirTitle.textContent = dir.dir;
      ldStopChip.textContent = stop.name;
      if (appState.tracking && !appState.watchLinesText) {
        ldStopStatus.className = "coui-pill coui-pill-green";
        ldStopStatus.textContent = "追踪中";
      } else {
        ldStopStatus.className = "coui-pill coui-pill-neutral";
        ldStopStatus.textContent = `第 ${stop.order} 站`;
      }
      ldHeadline.innerHTML = stop.unit ? `${stop.eta}<small>${stop.unit}</small>` : stop.eta;
      ldFacts.innerHTML =
        `<span>${stop.detail}</span>` +
        stop.facts.map((f) => `<span class="ld-fact-chip">${f}</span>`).join("");
      ldNextText.textContent = stop.next;

      const isVertical = appState.railMode === "竖向走向条";
      if (ldHorizWrap && ldVertWrap) {
        ldHorizWrap.hidden = isVertical;
        ldVertWrap.hidden = !isVertical;
      }

      // 横向走向条
      ldBusLayer.innerHTML = dir.buses
        .map((b) => `<span class="rail-bus-chip${b.arrived ? " is-arrived" : ""}" style="left:${b.left}">${b.acc ? SVG_ACC : SVG_BUS}${b.plate}</span>`)
        .join("");
      ldStopsGrid.innerHTML = dir.stops
        .map((s, i) => {
          const m = s.metro ? `<span class="metro-badge ${s.cls}">${s.metro}</span>` : "";
          return (
            `<button type="button" class="ld-stop-btn${i === appState.stopIdx ? " is-current" : ""}" data-sidx="${i}">` +
            `<span class="ld-stop-dot"></span>` +
            `<span class="ld-stop-name">${s.name}</span>${m}</button>`
          );
        })
        .join("");

      // 竖向走向条
      if (ldVertWrap) {
        ldVertWrap.innerHTML = dir.stops
          .map((s, i) => {
            const busHere = dir.buses.find((b) => b.stopOrder === s.order);
            const busBadge = busHere
              ? `<span class="rail-bus-chip${busHere.arrived ? " is-arrived" : ""}" style="position:static;transform:none">${busHere.acc ? SVG_ACC : SVG_BUS}${busHere.plate}</span>`
              : "";
            const m = s.metro ? `<span class="metro-badge ${s.cls}">${s.metro}</span>` : "";
            return (
              `<button type="button" class="ld-v-row${i === appState.stopIdx ? " is-current" : ""}" data-sidx="${i}">` +
              `<span class="ld-v-num">${s.order}</span>` +
              `<span class="ld-v-name">${s.name}</span>${m}${busBadge}</button>`
            );
          })
          .join("");
      }

      ldOverlay.querySelectorAll("[data-sidx]").forEach((b) => {
        b.addEventListener("click", () => {
          appState.stopIdx = Number(b.dataset.sidx);
          appState.watchLinesText = null;
          renderTrackingAndLine();
        });
      });

      ldTrackBtn.classList.toggle("is-tracking", appState.tracking && !appState.watchLinesText);
      ldTrackBtn.textContent = appState.tracking && !appState.watchLinesText ? "结束追踪" : "追踪这班车";
      ldFav.classList.toggle("is-fav", appState.lineFav);
    }

    fcCapsule.addEventListener("click", () => { appState.fcExpanded = !appState.fcExpanded; renderTrackingAndLine(); });
    if (fcCollapseBtn) {
      fcCollapseBtn.addEventListener("click", () => { appState.fcExpanded = false; renderTrackingAndLine(); });
    }
    fcAlertBtn.addEventListener("click", () => { appState.alertStops = (appState.alertStops % 3) + 1; renderTrackingAndLine(); });
    fcStopBtn.addEventListener("click", () => {
      appState.tracking = false;
      appState.fcExpanded = false;
      appState.watchLinesText = null;
      renderTrackingAndLine();
      showToast("已结束实时追踪");
    });

    homeTrackCard.addEventListener("click", (e) => {
      if (e.target.closest("#home-tc-stop")) return;
      if (appState.watchLinesText && stopOverlay) stopOverlay.hidden = false;
      else ldOverlay.hidden = false;
    });
    homeTrackStop.addEventListener("click", (e) => {
      e.stopPropagation();
      appState.tracking = false;
      appState.fcExpanded = false;
      appState.watchLinesText = null;
      renderTrackingAndLine();
      showToast("已结束实时追踪");
    });

    phoneScreen.querySelectorAll("[data-open-line-detail]").forEach((row) => {
      row.addEventListener("click", () => { ldOverlay.hidden = false; });
    });
    phoneScreen.querySelectorAll("[data-open-stop-detail]").forEach((row) => {
      row.addEventListener("click", () => { if (stopOverlay) stopOverlay.hidden = false; });
    });

    ldBack.addEventListener("click", () => { ldOverlay.hidden = true; });
    if (ldClock) ldClock.addEventListener("click", () => openReminderWheelSheet());
    if (ldLocateBtn) ldLocateBtn.addEventListener("click", () => showToast("已定位至当前候车站"));
    ldFav.addEventListener("click", () => {
      appState.lineFav = !appState.lineFav;
      renderTrackingAndLine();
      showToast(appState.lineFav ? "已收藏 1路" : "已取消收藏");
    });
    ldTrackBtn.addEventListener("click", () => {
      if (appState.tracking && !appState.watchLinesText) {
        appState.tracking = false;
        appState.fcExpanded = false;
        showToast("已结束追踪");
      } else {
        appState.tracking = true;
        appState.watchLinesText = null;
        showToast("已开始追踪 · 流体云已升起");
      }
      renderTrackingAndLine();
    });
    ldSwapBtn.addEventListener("click", () => {
      appState.dirIdx = (appState.dirIdx + 1) % lineDirs.length;
      appState.stopIdx = 2;
      renderTrackingAndLine();
      showToast("已切换反方向");
    });

    // 站点详情（一起等）
    if (stopBackBtn && stopOverlay) {
      stopBackBtn.addEventListener("click", () => { stopOverlay.hidden = true; });
    }
    const updateStopWatchBtn = () => {
      const picked = stopWatchRows.filter((r) => r.classList.contains("is-checked"));
      if (stopWatchBtn) {
        stopWatchBtn.textContent = picked.length > 0 ? `一起等这 ${picked.length} 条线` : "请选择至少 1 条线路";
        stopWatchBtn.disabled = picked.length === 0;
      }
    };
    stopWatchRows.forEach((row) => {
      row.addEventListener("click", () => {
        row.classList.toggle("is-checked");
        updateStopWatchBtn();
      });
    });
    if (stopWatchBtn) {
      stopWatchBtn.addEventListener("click", () => {
        const names = stopWatchRows
          .filter((r) => r.classList.contains("is-checked"))
          .map((r) => r.dataset.wline);
        if (!names.length) return;
        appState.tracking = true;
        appState.watchLinesText = `一起等：${names.join(" · ")}`;
        renderTrackingAndLine();
        if (stopOverlay) stopOverlay.hidden = true;
        showToast(`已开启「${names.join("、")}」一起等`);
      });
    }
    updateStopWatchBtn();

    // ---- 收藏分组 Chips 筛选 ----
    const groupChips = Array.from(phoneScreen.querySelectorAll(".app-group-chip"));
    const favRows = Array.from(phoneScreen.querySelectorAll("[data-fav-group]"));
    groupChips.forEach((chip) => {
      chip.addEventListener("click", () => {
        appState.favGroup = chip.dataset.group;
        groupChips.forEach((c) => c.classList.toggle("is-active", c === chip));
        favRows.forEach((row) => {
          const g = row.dataset.favGroup;
          row.hidden = appState.favGroup !== "all" && g !== appState.favGroup;
        });
      });
    });

    // ---- 首页 COUI SearchBar 分裂取消 + 联动底栏左侧搜索融球自动融入 ----
    const searchRow = document.getElementById("phone-search-row");
    const searchInput = document.getElementById("phone-search-input");
    const searchCancel = document.getElementById("phone-search-cancel");
    const searchResults = document.getElementById("phone-search-results");
    const homeContent = document.getElementById("phone-home-content");
    const searchCatalog = [
      { badge: "1路", title: "火车站南广场 → 厦大（南普陀）", sub: "首班 05:50 · 末班 23:40 · 票价 1元" },
      { badge: "21路", title: "火车站 → 厦大西村", sub: "首班 06:00 · 末班 22:30 · 票价 1元" },
      { badge: "45路", title: "湖里公交场站 → 演武大桥", sub: "首班 06:10 · 末班 22:00 · 票价 1元" },
      { badge: "pin", station: true, title: "文灶站（BRT / 普通公交）", sub: "途经 1路、21路、45路 等 12 条线路" },
    ];

    function renderSearchResults(q) {
      if (!searchResults) return;
      const kw = q.trim().toLowerCase();
      const matched = kw
        ? searchCatalog.filter((it) => `${it.badge} ${it.title} ${it.sub}`.toLowerCase().includes(kw))
        : searchCatalog;
      searchResults.innerHTML =
        '<div class="app-card-group">' +
        (matched.length
          ? matched
              .map(
                (it) =>
                  `<button type="button" class="app-fav-row" data-sr-pick="${it.station ? "stop" : "line"}">` +
                  `<span class="app-line-badge${it.station ? " is-station" : ""}">${it.station ? SVG_PIN : it.badge}</span>` +
                  `<span class="app-row-mid"><span class="app-row-title">${it.title}</span><span class="app-row-sub">${it.sub}</span></span>` +
                  `</button>`
              )
              .join("")
          : '<div style="padding:18px;text-align:center;font-size:0.8rem;color:var(--text-secondary)">未找到匹配线路或站点</div>') +
        "</div>";
      searchResults.querySelectorAll("[data-sr-pick]").forEach((btn) => {
        btn.addEventListener("click", () => {
          const kind = btn.dataset.srPick;
          setSearchExpanded(false);
          if (kind === "stop" && stopOverlay) stopOverlay.hidden = false;
          else ldOverlay.hidden = false;
        });
      });
    }

    function setSearchExpanded(open) {
      if (!searchRow || !searchCancel || !searchResults || !homeContent) return;
      appState.isSearching = open;
      searchRow.classList.toggle("is-expanded", open);
      searchCancel.hidden = !open;
      searchResults.hidden = !open;
      homeContent.classList.toggle("is-dimmed", open);
      if (open) renderSearchResults(searchInput.value);
      else {
        searchInput.value = "";
        searchInput.blur();
      }
      syncPhoneTabs();
    }

    if (searchInput && searchCancel) {
      searchInput.addEventListener("focus", () => setSearchExpanded(true));
      searchInput.addEventListener("input", () => renderSearchResults(searchInput.value));
      searchCancel.addEventListener("click", () => setSearchExpanded(false));
    }

    // ---- RoutePlanScreen ----
    const rpOriginText = document.getElementById("rp-origin-text");
    const rpDestText = document.getElementById("rp-dest-text");
    const rpSwapBtn = document.getElementById("rp-swap-btn");
    const rpGoBtn = document.getElementById("rp-go-btn");
    const rpTabsWrap = document.getElementById("rp-scheme-tabs");
    const rpSegBar = document.getElementById("rp-segment-bar");
    const rpLegsWrap = document.getElementById("rp-legs-wrap");
    const rpMapPath = document.getElementById("rp-map-route-path");
    const rpFavBtn = document.getElementById("rp-btn-fav");
    const rpStartBtn = document.getElementById("rp-btn-go");

    function renderRoutePlan() {
      if (!rpTabsWrap || !rpSegBar || !rpLegsWrap) return;
      rpOriginText.textContent = appState.rpOrigin;
      rpOriginText.classList.toggle("is-my-loc", appState.rpOrigin === "我的位置");
      rpDestText.textContent = appState.rpDest;
      rpDestText.classList.toggle("is-my-loc", appState.rpDest === "我的位置");

      rpTabsWrap.innerHTML = routeSchemes
        .map(
          (s, i) =>
            `<button type="button" class="rp-scheme-tab${i === appState.rpSchemeIdx ? " is-selected" : ""}" data-rp-idx="${i}">` +
            `<span class="rp-st-label">${s.label}</span>` +
            `<span class="rp-st-min">${s.mins}</span>` +
            `<span class="rp-st-sub">${s.sub}</span></button>`
        )
        .join("");

      rpTabsWrap.querySelectorAll(".rp-scheme-tab").forEach((btn) => {
        btn.addEventListener("click", () => {
          appState.rpSchemeIdx = Number(btn.dataset.rpIdx);
          renderRoutePlan();
        });
      });

      const cur = routeSchemes[appState.rpSchemeIdx];
      rpSegBar.innerHTML = cur.segs.map((g) => `<span class="rp-seg ${g.cls}">${g.text}</span>`).join("");
      rpLegsWrap.innerHTML = cur.legs
        .map(
          (l) =>
            `<div class="rp-leg-row"><span>${l.leg}</span>` +
            l.lines.map((n) => `<button type="button" class="rp-line-chip" data-rp-open-line>${n}</button>`).join("") +
            `</div>`
        )
        .join("");

      rpLegsWrap.querySelectorAll("[data-rp-open-line]").forEach((btn) => {
        btn.addEventListener("click", () => { ldOverlay.hidden = false; });
      });

      if (rpMapPath) rpMapPath.setAttribute("d", cur.pathD);
    }

    if (rpSwapBtn) {
      rpSwapBtn.addEventListener("click", () => {
        const tmp = appState.rpOrigin;
        appState.rpOrigin = appState.rpDest;
        appState.rpDest = tmp;
        renderRoutePlan();
        showToast("已互换起终点并更新方案");
      });
    }
    if (rpGoBtn) {
      rpGoBtn.addEventListener("click", () => {
        appState.rpSchemeIdx = (appState.rpSchemeIdx + 1) % routeSchemes.length;
        renderRoutePlan();
        showToast("已切换规划方案");
      });
    }
    if (rpFavBtn) rpFavBtn.addEventListener("click", () => showToast("已保存为收藏路线"));
    if (rpStartBtn) {
      rpStartBtn.addEventListener("click", () => {
        appState.tracking = true;
        appState.watchLinesText = null;
        renderTrackingAndLine();
        showToast("已开始追踪当前规划方案");
      });
    }

    // ---- 手机内部 BottomSheet ----
    const phoneSheetBackdrop = document.getElementById("phone-sheet-backdrop");
    const phoneSheet = document.getElementById("phone-sheet");
    const phoneSheetTitle = document.getElementById("phone-sheet-title");
    const phoneSheetBody = document.getElementById("phone-sheet-body");
    const phoneSheetClose = document.getElementById("phone-sheet-close");
    const cityBtn = document.getElementById("phone-city-btn");
    const cityNameEl = document.getElementById("phone-city-name");

    function closePhoneSheet() {
      phoneSheetBackdrop.hidden = true;
      cityBtn.classList.remove("is-open");
    }

    C.enhanceDraggableSheet(phoneSheetBackdrop, phoneSheet, closePhoneSheet);
    phoneSheetClose.addEventListener("click", closePhoneSheet);
    phoneSheetBackdrop.addEventListener("click", (e) => { if (e.target === phoneSheetBackdrop) closePhoneSheet(); });

    function openPhoneSheet(title, renderFn) {
      phoneSheetTitle.textContent = title;
      phoneSheetBody.innerHTML = "";
      renderFn(phoneSheetBody);
      phoneSheetBackdrop.hidden = false;
    }

    function openTransitCodeSheet() {
      openPhoneSheet("乘车码", (body) => {
        body.innerHTML =
          '<div class="app-card-group" style="margin:0">' +
          '<button type="button" class="app-pref-row" data-tc="支付宝乘车码"><span><span class="app-pref-title">支付宝乘车码</span><span class="app-pref-sub">一键唤起支付宝公交码</span></span><span class="app-pref-val is-accent">打开 ›</span></button>' +
          '<button type="button" class="app-pref-row" data-tc="云闪付乘车码"><span><span class="app-pref-title">云闪付乘车码</span><span class="app-pref-sub">一键唤起云闪付乘车码</span></span><span class="app-pref-val is-accent">打开 ›</span></button>' +
          "</div>";
        body.querySelectorAll("[data-tc]").forEach((btn) => {
          btn.addEventListener("click", () => {
            closePhoneSheet();
            showToast(`模拟唤起：${btn.dataset.tc}`);
          });
        });
      });
    }

    function openCitySheet() {
      cityBtn.classList.add("is-open");
      openPhoneSheet("切换城市", (body) => {
        const cities = ["厦门", "上海", "深圳", "杭州", "北京", "广州"];
        const group = document.createElement("div");
        group.className = "app-card-group";
        group.style.margin = "0";
        cities.forEach((c) => {
          const row = document.createElement("button");
          row.type = "button";
          row.className = "app-pref-row";
          row.innerHTML = `<span class="app-pref-title">${c}</span><span class="app-pref-val${c === appState.city ? " is-accent" : ""}">${c === appState.city ? "当前城市" : ""}</span>`;
          row.addEventListener("click", () => {
            closePhoneSheet();
            if (c !== appState.city) {
              appState.city = c;
              cityNameEl.classList.add("is-rolling");
              setTimeout(() => {
                cityNameEl.textContent = c;
                if (searchInput) searchInput.placeholder = `搜索${c}线路、站点`;
                cityNameEl.classList.remove("is-rolling");
              }, 140);
              showToast(`已切换至 ${c}`);
            }
          });
          group.appendChild(row);
        });
        body.appendChild(group);
      });
    }

    function openReminderWheelSheet() {
      openPhoneSheet("新建定时提醒", (body) => {
        body.innerHTML =
          '<div class="coui-wheel-wrap">' +
          '  <div class="coui-wheel-band"></div>' +
          '  <div class="coui-wheel-col" id="phone-wheel-h"></div>' +
          '  <span class="coui-wheel-colon">:</span>' +
          '  <div class="coui-wheel-col" id="phone-wheel-m"></div>' +
          "</div>" +
          '<button type="button" class="coui-btn coui-btn-primary" style="width:100%" id="phone-wheel-save">保存 07:30 提醒</button>';
        const saveBtn = body.querySelector("#phone-wheel-save");
        let h = 7;
        let m = 30;
        const syncText = () => {
          saveBtn.textContent = `保存 ${String(h).padStart(2, "0")}:${String(m).padStart(2, "0")} 提醒`;
        };
        C.enhanceCouiWheel(body.querySelector("#phone-wheel-h"), {
          min: 0, max: 23, value: h, onChange: (v) => { h = v; syncText(); },
        });
        C.enhanceCouiWheel(body.querySelector("#phone-wheel-m"), {
          min: 0, max: 55, step: 5, value: m, onChange: (v) => { m = v; syncText(); },
        });
        saveBtn.addEventListener("click", () => {
          closePhoneSheet();
          showToast(`已设定 ${String(h).padStart(2, "0")}:${String(m).padStart(2, "0")} 自动追踪提醒`);
        });
      });
    }

    cityBtn.addEventListener("click", openCitySheet);
    ldCodeBtn.addEventListener("click", openTransitCodeSheet);

    // ---- 手机底部 WebGL SDF COUI NavigationBar ----
    const phoneRightFab = phoneNavRoot.querySelector(".cnb-fab-right-ui");
    const phoneNav = C.createCouiNavBar(phoneNavRoot, {
      onSelect: (idx) => {
        appState.tab = idx;
        if (idx !== 0 && appState.isSearching) setSearchExpanded(false);
        syncPhoneTabs();
      },
      onLeftClick: () => {
        if (searchInput) {
          setSearchExpanded(true);
          searchInput.focus();
        }
      },
      onRightClick: () => {
        if (appState.tab === 2) openReminderWheelSheet();
        else openTransitCodeSheet();
      },
    });

    function syncPhoneTabs(immediate = false) {
      pages.forEach((p, idx) => { p.hidden = idx !== appState.tab; });
      // 与 TrackrRoot.kt L407 一致：展开搜索时自动收起左侧搜索融球
      const showLeft = appState.tab === 0 && appState.showSearchFab && !appState.isSearching;
      const showRight = (appState.tab === 0 && appState.showTransitFab) || appState.tab === 2;
      if (phoneRightFab) {
        phoneRightFab.innerHTML = appState.tab === 2 ? SVG_COUI_ADD : SVG_QR;
        phoneRightFab.setAttribute("aria-label", appState.tab === 2 ? "新建定时" : "乘车码");
      }
      phoneNav.setFabVisibility(showLeft, showRight, immediate);
    }

    // ---- 手机内 COUI Menu（支持拖拽菜单本体橡皮筋拉伸 + 滑选遮罩） ----
    const favLimitBtn = document.getElementById("phone-fav-limit-btn");
    if (favLimitBtn) {
      favLimitBtn.addEventListener("click", (e) => {
        const opts = [2, 4, 6, 8, 12, 18].map((n) => ({
          value: n,
          label: `默认展开 ${n} 条`,
          selected: appState.favLimit === n,
        }));
        C.openCouiMenu(favLimitBtn, opts, (val) => {
          appState.favLimit = val;
          favLimitBtn.querySelector("span").textContent = `${val}条`;
          showToast(`收藏默认展开已设为 ${val} 条`);
        }, { align: "right", title: "收藏默认展开条数", container: phoneScreen, clientEvent: e });
      });
    }

    const prefRail = document.getElementById("phone-pref-rail");
    if (prefRail) {
      prefRail.addEventListener("click", (e) => {
        const vals = ["横向走向条", "竖向走向条"];
        C.openCouiMenu(
          prefRail,
          vals.map((v) => ({ value: v, label: v, selected: appState.railMode === v })),
          (val) => {
            appState.railMode = val;
            document.getElementById("phone-pref-rail-val").textContent = val;
            renderTrackingAndLine();
            showToast(`走向条已切换为：${val}`);
          },
          { align: "right", container: phoneScreen, clientEvent: e }
        );
      });
    }

    const prefAcc = document.getElementById("phone-pref-acc");
    if (prefAcc) {
      prefAcc.addEventListener("click", (e) => {
        const vals = ["模糊（约 100 米）", "精确位置"];
        C.openCouiMenu(
          prefAcc,
          vals.map((v) => ({ value: v, label: v, selected: appState.accuracy === v })),
          (val) => {
            appState.accuracy = val;
            document.getElementById("phone-pref-acc-val").textContent = val.split("（")[0];
          },
          { align: "right", container: phoneScreen, clientEvent: e }
        );
      });
    }

    const prefTheme = document.getElementById("phone-pref-theme");
    if (prefTheme) {
      prefTheme.addEventListener("click", (e) => {
        const isNight = document.documentElement.dataset.theme === "night";
        C.openCouiMenu(
          prefTheme,
          [
            { value: "day", label: "浅色", selected: !isNight },
            { value: "night", label: "深色", selected: isNight },
          ],
          (val) => {
            if (window.CouiThemeManager) {
              window.CouiThemeManager.setTheme(val, true);
            } else {
              document.documentElement.dataset.theme = val;
              try { localStorage.setItem("retrackr-coui-theme", val); } catch (_) {}
              document.dispatchEvent(new CustomEvent("coui-theme-change", { detail: { theme: val } }));
            }
          },
          { align: "right", container: phoneScreen, clientEvent: e }
        );
      });
    }

    const prefColor = document.getElementById("phone-pref-color");
    if (prefColor) {
      prefColor.addEventListener("click", (e) => {
        const tm = window.CouiThemeManager;
        const presets = tm ? tm.PRESETS : [];
        const cur = tm ? tm.getPreset() : (document.documentElement.dataset.preset || "coui");
        C.openCouiMenu(
          prefColor,
          presets.map((p) => ({ value: p.id, label: p.label, selected: p.id === cur })),
          (val) => {
            if (tm) tm.setPreset(val, true);
            const meta = presets.find((p) => p.id === val);
            if (meta) showToast(`已切换主题配色：${meta.label}`);
          },
          { align: "right", title: "主题预制色", container: phoneScreen, clientEvent: e }
        );
      });
    }

    // ---- 手机内 COUI Switch ----
    C.enhanceCouiSwitch(document.getElementById("phone-sw-elder"), (on) => {
      appState.elderMode = on;
      phoneScreen.classList.toggle("is-elder", on);
      showToast(on ? "已切换至长辈大字模式" : "已切回标准模式");
    });
    C.enhanceCouiSwitch(document.getElementById("phone-sw-search-fab"), (on) => {
      appState.showSearchFab = on;
      syncPhoneTabs();
    });
    C.enhanceCouiSwitch(document.getElementById("phone-sw-transit-fab"), (on) => {
      appState.showTransitFab = on;
      syncPhoneTabs();
    });

    const reminderCountPill = document.getElementById("phone-rm-count");
    const reminderSwitches = Array.from(phoneScreen.querySelectorAll(".phone-reminder-sw"));
    function syncReminderCount() {
      const enabledCount = reminderSwitches.filter((sw) => sw.getAttribute("aria-checked") === "true").length;
      if (reminderCountPill) {
        reminderCountPill.textContent = enabledCount > 0 ? `${enabledCount} 条生效` : "均已关闭";
        reminderCountPill.className = enabledCount > 0 ? "coui-pill" : "coui-pill coui-pill-neutral";
      }
    }
    reminderSwitches.forEach((sw) => {
      C.enhanceCouiSwitch(sw, (on) => {
        const card = sw.closest(".rm-card");
        if (card) card.classList.toggle("is-off", !on);
        syncReminderCount();
      });
    });
    syncReminderCount();

    const prefAbout = document.getElementById("phone-pref-about");
    if (prefAbout) {
      prefAbout.addEventListener("click", () => {
        openPhoneSheet("关于乐追", (body) => {
          body.innerHTML =
            '<div style="text-align:center;padding:6px 0 8px">' +
            '<img src="./retrackr-logo.svg?v=8" width="60" height="60" alt="" style="filter:drop-shadow(0 4px 10px rgba(15,23,42,.15))">' +
            '<div style="font-size:1.05rem;font-weight:700;margin-top:6px">乐追 · ReTrackr</div>' +
            "</div>" +
            '<div class="app-card-group" style="margin:0">' +
            '<a class="app-pref-row" href="https://afdian.com/a/zyoux" target="_blank" rel="noopener noreferrer" style="text-decoration:none">' +
            '<span class="app-pref-title">ReTrackr</span>' +
            '<span class="app-pref-val is-accent">zyoux <span class="coui-pill" style="margin-left:4px">为我发电</span></span></a>' +
            '<div class="app-pref-row"><span class="app-pref-title">UI</span><span class="app-pref-val is-accent">ItosEO/COUI-Kit</span></div>' +
            '<div class="app-pref-row"><span class="app-pref-title">友情提醒</span><span class="app-pref-val">完全免费</span></div>' +
            "</div>";
        });
      });
    }

    const syncThemeText = () => {
      const el = document.getElementById("phone-pref-theme-val");
      if (el) el.textContent = document.documentElement.dataset.theme === "night" ? "深色" : "浅色";
      const tm = window.CouiThemeManager;
      const meta = tm ? tm.getPresetMeta() : null;
      const colorVal = document.getElementById("phone-pref-color-val");
      const colorDot = document.getElementById("phone-pref-color-dot");
      if (meta) {
        if (colorVal) colorVal.textContent = meta.label;
        if (colorDot) colorDot.style.backgroundColor = meta.swatch;
      }
    };
    document.addEventListener("coui-theme-change", syncThemeText);
    syncThemeText();

    renderTrackingAndLine();
    renderRoutePlan();
    syncPhoneTabs(true);
  }

  /* ==================== 2. COUI-Kit 独立组件交互实验室 ==================== */
  function initCouiLab() {
    const dropRail = document.getElementById("lab-drop-rail");
    const dropAlert = document.getElementById("lab-drop-alert");
    let labRail = "横向走向条";
    let labAlert = "提前 2 站";

    if (dropRail) {
      dropRail.addEventListener("click", (e) => {
        const opts = ["横向走向条", "竖向走向条"].map((v) => ({
          value: v,
          label: v,
          selected: v === labRail,
        }));
        C.openCouiMenu(dropRail, opts, (val) => {
          labRail = val;
          document.getElementById("lab-drop-rail-val").textContent = val;
        }, { align: "right", title: "走向条样式", clientEvent: e });
      });
    }

    if (dropAlert) {
      dropAlert.addEventListener("click", (e) => {
        const opts = ["提前 1 站", "提前 2 站", "提前 3 站"].map((v) => ({
          value: v,
          label: v,
          selected: v === labAlert,
        }));
        C.openCouiMenu(dropAlert, opts, (val) => {
          labAlert = val;
          document.getElementById("lab-drop-alert-val").textContent = val;
        }, { align: "right", title: "到站前提醒", clientEvent: e });
      });
    }

    document.querySelectorAll("[data-lab-switch]").forEach((sw) => {
      C.enhanceCouiSwitch(sw, (on) => {
        const out = document.getElementById(sw.dataset.labSwitch);
        if (out) out.textContent = on ? "已开启" : "已关闭";
      });
    });

    const wh = document.getElementById("lab-wheel-h");
    const wm = document.getElementById("lab-wheel-m");
    const wheelOut = document.getElementById("lab-wheel-out");
    if (wh && wm && wheelOut) {
      let h = 8;
      let m = 15;
      const sync = () => {
        wheelOut.textContent = `已选时间：${String(h).padStart(2, "0")}:${String(m).padStart(2, "0")}`;
      };
      C.enhanceCouiWheel(wh, { min: 0, max: 23, value: h, onChange: (v) => { h = v; sync(); } });
      C.enhanceCouiWheel(wm, { min: 0, max: 55, step: 5, value: m, onChange: (v) => { m = v; sync(); } });
      sync();
    }

    const labNavEl = document.getElementById("lab-cnb");
    const labNavStatus = document.getElementById("lab-cnb-status");
    const labRightFab = labNavEl && labNavEl.querySelector(".cnb-fab-right-ui");
    if (labNavEl) {
      let allowL = true;
      let allowR = true;
      let curTab = 0;

      const labNav = C.createCouiNavBar(labNavEl, {
        onSelect: (idx) => { curTab = idx; syncLabNav(); },
        onLeftClick: () => { if (labNavStatus) labNavStatus.textContent = "已触发左侧透明玻璃「搜索」融球"; },
        onRightClick: () => {
          if (labNavStatus) labNavStatus.textContent = curTab === 2 ? "已触发右侧 Notes 琥珀黄「新建定时」融球" : "已触发右侧 Notes 琥珀黄「乘车码」融球";
        },
      });

      function syncLabNav(immediate = false) {
        const showL = curTab === 0 && allowL;
        const showR = (curTab === 0 && allowR) || curTab === 2;
        if (labRightFab) labRightFab.innerHTML = curTab === 2 ? SVG_COUI_ADD : SVG_QR;
        labNav.setFabVisibility(showL, showR, immediate);
        const names = ["公交", "路线", "定时", "设置"];
        if (labNavStatus) {
          labNavStatus.textContent =
            !showL && !showR
              ? `当前页签「${names[curTab]}」· 双侧融球融合收起，底栏平滑拉宽`
              : `当前页签「${names[curTab]}」· 可直接按住左右圆球向胶囊拖动拉出液态粘连`;
        }
      }

      C.enhanceCouiSwitch(document.getElementById("lab-cnb-sw-l"), (on) => {
        allowL = on;
        if (curTab !== 0) { curTab = 0; labNav.setSelected(0); }
        syncLabNav();
      });
      C.enhanceCouiSwitch(document.getElementById("lab-cnb-sw-r"), (on) => {
        allowR = on;
        if (curTab !== 0) { curTab = 0; labNav.setSelected(0); }
        syncLabNav();
      });
      syncLabNav(true);
    }

    const labSeg = document.getElementById("lab-segmented");
    const labSegOut = document.getElementById("lab-seg-out");
    if (labSeg && labSegOut) {
      labSeg.addEventListener("coui-segment-change", (e) => {
        labSegOut.textContent = `当前选中：${e.detail}`;
      });
    }
  }

  /* ==================== 3. 页面通用逻辑 ==================== */
  function initGlobalPage() {
    document.querySelectorAll("[data-coui-segmented]").forEach((seg) => C.enhanceCouiSegmented(seg));
    document.querySelectorAll(".coui-btn").forEach((btn) => C.attachCouiTouch(btn, { deform: false, stretchDistance: 10 }));

    const deepSeg = document.getElementById("deep-segmented");
    if (deepSeg) {
      const panels = Array.from(document.querySelectorAll("[data-deep-panel]"));
      deepSeg.addEventListener("coui-segment-change", (e) => {
        panels.forEach((p) => { p.hidden = p.dataset.deepPanel !== e.detail; });
      });
    }

    const dlBackdrop = document.getElementById("download-sheet-backdrop");
    const dlSheet = dlBackdrop && dlBackdrop.querySelector(".coui-sheet");
    const dlClose = document.getElementById("dl-sheet-close-btn");
    const dlCopyBtn = document.getElementById("dl-copy-pwd-btn");
    const dlCopyOpen = document.getElementById("dl-copy-open-btn");
    if (dlBackdrop && dlSheet && dlClose) {
      let lastFocus = null;
      let copyTimer = 0;
      const openDl = () => {
        lastFocus = document.activeElement;
        dlBackdrop.hidden = false;
        document.body.style.overflow = "hidden";
        dlClose.focus();
      };
      const closeDl = () => {
        if (dlBackdrop.hidden) return;
        dlBackdrop.hidden = true;
        document.body.style.overflow = "";
        if (lastFocus && lastFocus.focus) lastFocus.focus();
      };
      C.enhanceDraggableSheet(dlBackdrop, dlSheet, closeDl);
      document.querySelectorAll("[data-open-download]").forEach((el) => {
        el.addEventListener("click", (e) => { e.preventDefault(); openDl(); });
      });
      dlClose.addEventListener("click", closeDl);
      dlBackdrop.addEventListener("click", (e) => { if (e.target === dlBackdrop) closeDl(); });
      document.addEventListener("keydown", (e) => { if (!dlBackdrop.hidden && e.key === "Escape") closeDl(); });

      async function copyPwd() {
        const pwd = "zyoux";
        let ok = false;
        if (navigator.clipboard && navigator.clipboard.writeText) {
          try { await navigator.clipboard.writeText(pwd); ok = true; } catch (_) {}
        }
        if (!ok) {
          const ta = document.createElement("textarea");
          ta.value = pwd;
          ta.style.cssText = "position:fixed;opacity:0";
          document.body.appendChild(ta);
          ta.select();
          try { ok = document.execCommand("copy"); } catch (_) {}
          ta.remove();
        }
        if (dlCopyBtn) {
          dlCopyBtn.textContent = ok ? "已复制 zyoux ✓" : "密码：zyoux";
          dlCopyBtn.classList.add("is-copied");
          clearTimeout(copyTimer);
          copyTimer = setTimeout(() => {
            dlCopyBtn.textContent = "复制密码";
            dlCopyBtn.classList.remove("is-copied");
          }, 2200);
        }
      }
      if (dlCopyBtn) dlCopyBtn.addEventListener("click", copyPwd);
      if (dlCopyOpen) dlCopyOpen.addEventListener("click", copyPwd);
    }

    const gSeg = document.getElementById("gallery-segmented");
    const cards = Array.from(document.querySelectorAll(".shot-card"));
    const sBackdrop = document.getElementById("shot-sheet-backdrop");
    const sSheet = sBackdrop && sBackdrop.querySelector(".coui-sheet");
    const sClose = document.getElementById("sheet-close-btn");
    const sDl = document.getElementById("sheet-download-link");
    const sTitle = document.getElementById("sheet-title");
    const sImg = document.getElementById("sheet-img");
    const sCap = document.getElementById("sheet-caption");
    const sPrev = document.getElementById("sheet-prev-btn");
    const sNext = document.getElementById("sheet-next-btn");

    if (sBackdrop && sSheet && cards.length > 0) {
      let visible = cards.slice();
      let idx = 0;
      let lastFocus = null;
      if (gSeg) {
        gSeg.addEventListener("coui-segment-change", (e) => {
          visible = [];
          cards.forEach((c) => {
            const ok = e.detail === "all" || c.dataset.mode === e.detail;
            c.hidden = !ok;
            if (ok) visible.push(c);
          });
        });
      }
      const show = (i) => {
        if (!visible.length) return;
        idx = (i + visible.length) % visible.length;
        const c = visible[idx];
        sTitle.textContent = `${c.dataset.title} (${idx + 1}/${visible.length})`;
        sImg.src = c.dataset.src;
        sImg.alt = c.dataset.title;
        sCap.textContent = c.dataset.desc;
        sDl.href = c.dataset.src;
      };
      const openShot = (c) => {
        lastFocus = document.activeElement;
        show(Math.max(0, visible.indexOf(c)));
        sBackdrop.hidden = false;
        document.body.style.overflow = "hidden";
        sClose.focus();
      };
      const closeShot = () => {
        if (sBackdrop.hidden) return;
        sBackdrop.hidden = true;
        document.body.style.overflow = "";
        if (lastFocus && lastFocus.focus) lastFocus.focus();
      };
      C.enhanceDraggableSheet(sBackdrop, sSheet, closeShot);
      cards.forEach((c) => c.addEventListener("click", () => openShot(c)));
      sClose.addEventListener("click", closeShot);
      sPrev.addEventListener("click", () => show(idx - 1));
      sNext.addEventListener("click", () => show(idx + 1));
      sBackdrop.addEventListener("click", (e) => { if (e.target === sBackdrop) closeShot(); });
      document.addEventListener("keydown", (e) => {
        if (sBackdrop.hidden) return;
        if (e.key === "Escape") closeShot();
        if (e.key === "ArrowLeft") show(idx - 1);
        if (e.key === "ArrowRight") show(idx + 1);
      });
    }

    document.querySelectorAll(".faq-row").forEach((row) => {
      const btn = row.querySelector(".faq-item");
      if (!btn) return;
      btn.addEventListener("click", () => {
        const next = !row.classList.contains("is-open");
        row.classList.toggle("is-open", next);
        btn.setAttribute("aria-expanded", String(next));
      });
    });

    const menuBtn = document.getElementById("mobile-menu-btn");
    const mSheet = document.getElementById("mobile-nav-sheet");
    const navLinks = Array.from(document.querySelectorAll(".nav-links .nav-link"));
    if (menuBtn && mSheet) {
      const closeM = () => { mSheet.hidden = true; menuBtn.setAttribute("aria-expanded", "false"); };
      menuBtn.addEventListener("click", (e) => {
        e.stopPropagation();
        const open = mSheet.hidden;
        mSheet.hidden = !open;
        menuBtn.setAttribute("aria-expanded", String(open));
      });
      mSheet.querySelectorAll("a, button").forEach((el) => el.addEventListener("click", closeM));
      document.addEventListener("click", (e) => {
        if (!mSheet.hidden && !mSheet.contains(e.target) && e.target !== menuBtn) closeM();
      });
    }
    if ("IntersectionObserver" in window && navLinks.length) {
      const secs = navLinks.map((a) => document.querySelector(a.getAttribute("href"))).filter(Boolean);
      const ob = new IntersectionObserver((entries) => {
        entries.forEach((en) => {
          if (!en.isIntersecting) return;
          const id = `#${en.target.id}`;
          navLinks.forEach((l) => l.classList.toggle("is-active", l.getAttribute("href") === id));
        });
      }, { rootMargin: "-25% 0px -60% 0px", threshold: 0 });
      secs.forEach((s) => ob.observe(s));
    }

    const reveals = document.querySelectorAll(".reveal");
    if (!reducedMotion && "IntersectionObserver" in window) {
      const ob = new IntersectionObserver((entries) => {
        entries.forEach((en) => {
          if (en.isIntersecting) { en.target.classList.add("is-visible"); ob.unobserve(en.target); }
        });
      }, { threshold: 0.08 });
      reveals.forEach((el) => ob.observe(el));
    } else {
      reveals.forEach((el) => el.classList.add("is-visible"));
    }

    const avatarWrap = document.getElementById("author-avatar");
    const avatarImg = avatarWrap && avatarWrap.querySelector("img");
    if (avatarWrap && avatarImg && !reducedMotion) {
      let angle = 0;
      let speed = 30;
      let pressing = false;
      let lastT = performance.now();
      const tick = (now) => {
        const dt = Math.min((now - lastT) / 1000, 0.05);
        lastT = now;
        speed += ((pressing ? 960 : 30) - speed) * Math.min(1, dt * (pressing ? 3.5 : 4.2));
        angle = (angle + speed * dt) % 360;
        avatarImg.style.transform = `rotate(${angle.toFixed(2)}deg)`;
        requestAnimationFrame(tick);
      };
      avatarWrap.addEventListener("pointerdown", () => { pressing = true; });
      window.addEventListener("pointerup", () => { pressing = false; });
      window.addEventListener("pointercancel", () => { pressing = false; });
      requestAnimationFrame(tick);
    }
  }

  document.addEventListener("DOMContentLoaded", () => {
    initPhoneSimulator();
    initCouiLab();
    initGlobalPage();
  });
})();
