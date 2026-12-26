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

  /* ==================== 2. 深度特性 Tab 切换 ==================== */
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

  /* ==================== 3. Hero 实时互动公交卡片 ==================== */
  function initHeroDemo() {
    const dirBtn = document.getElementById("demo-swap-btn");
    const trackBtn = document.getElementById("demo-track-btn");
    const cloudPill = document.getElementById("fluid-cloud-pill");
    const cloudText = document.getElementById("fluid-cloud-text");
    const routeDir = document.getElementById("demo-route-dir");
    const stopPill = document.getElementById("demo-stop-pill");
    const etaMain = document.getElementById("demo-eta-main");
    const etaSub = document.getElementById("demo-eta-sub");
    const busTag = document.getElementById("demo-bus-tag");
    const busPlate = document.getElementById("demo-bus-plate");
    const stopsWrap = document.getElementById("demo-stops");

    if (!dirBtn || !trackBtn || !stopsWrap) return;

    const directions = [
      {
        dir: "火车站南广场站 → 厦大（南普陀）站",
        stop: "文灶站 · 第 4 站",
        eta: "3",
        unit: "分钟",
        sub: "距候车站 2 站 · 约 640 米",
        plate: "9168D",
        busLeft: "36%",
        cloudIdle: "流体云就绪 · 点击下方体验追踪",
        cloudLive: "1路 距文灶站 2 站 · 约 3 分钟到站",
        stops: [
          { name: "火车站南", metro: "" },
          { name: "梧村站", metro: "3号线", cls: "metro-cyan" },
          { name: "金榜公园", metro: "" },
          { name: "文灶站", metro: "1号线", cls: "metro-orange", current: true },
        ],
      },
      {
        dir: "厦大（南普陀）站 → 火车站南广场站",
        stop: "中山公园站 · 第 7 站",
        eta: "1",
        unit: "分钟",
        sub: "即将进站 · 约 180 米",
        plate: "8205F",
        busLeft: "64%",
        cloudIdle: "已切换反方向 · 可点击开始追踪",
        cloudLive: "1路 即将到达中山公园站 · 准备上车",
        stops: [
          { name: "厦大西村", metro: "" },
          { name: "镇海路", metro: "1号线", cls: "metro-orange" },
          { name: "中山公园", metro: "", current: true },
          { name: "文灶站", metro: "1号线", cls: "metro-orange" },
        ],
      },
    ];

    let dirIndex = 0;
    let isTracking = false;

    function renderDemo() {
      const state = directions[dirIndex];
      routeDir.textContent = state.dir;
      stopPill.textContent = state.stop;
      etaMain.innerHTML = `${state.eta}<small>${state.unit}</small>`;
      etaSub.textContent = state.sub;
      busPlate.textContent = state.plate;
      busTag.style.left = state.busLeft;

      stopsWrap.innerHTML = state.stops
        .map((s) => {
          const badge = s.metro ? `<span class="metro-badge ${s.cls}">${s.metro}</span>` : "";
          return (
            `<div class="demo-stop${s.current ? " is-current" : ""}">` +
            `<span class="demo-stop-dot"></span>` +
            `<span class="demo-stop-name">${s.name}</span>` +
            badge +
            `</div>`
          );
        })
        .join("");

      trackBtn.classList.toggle("is-tracking", isTracking);
      trackBtn.setAttribute("aria-pressed", String(isTracking));
      trackBtn.innerHTML = isTracking
        ? '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><rect x="6" y="6" width="12" height="12" rx="2"/></svg>结束追踪'
        : '<svg viewBox="0 0 24 24" fill="currentColor" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="M5 5a2 2 0 0 1 3.008-1.728l11.997 6.998a2 2 0 0 1 .003 3.458l-12 7A2 2 0 0 1 5 19z"/></svg>追踪这班车';

      cloudPill.classList.toggle("is-tracking", isTracking);
      cloudText.textContent = isTracking ? state.cloudLive : state.cloudIdle;
    }

    dirBtn.addEventListener("click", () => {
      dirIndex = (dirIndex + 1) % directions.length;
      renderDemo();
    });

    trackBtn.addEventListener("click", () => {
      isTracking = !isTracking;
      renderDemo();
    });

    renderDemo();
  }

  /* ==================== 4. 界面预览画廊筛选 + COUI Sheet Lightbox ==================== */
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

    cards.forEach((card) => {
      card.addEventListener("click", () => openSheet(card));
    });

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

  /* ==================== 5. FAQ COUI 手风琴 ==================== */
  function initFaq() {
    const rows = Array.from(document.querySelectorAll(".faq-row"));
    rows.forEach((row) => {
      const btn = row.querySelector(".faq-item");
      if (!btn) return;
      btn.addEventListener("click", () => {
        const nextOpen = !row.classList.contains("is-open");
        row.classList.toggle("is-open", nextOpen);
        btn.setAttribute("aria-expanded", String(nextOpen));
      });
    });
  }

  /* ==================== 6. 顶栏导航高亮与移动端菜单 ==================== */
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

      mobileSheet.querySelectorAll("a").forEach((link) => {
        link.addEventListener("click", closeMenu);
      });

      document.addEventListener("click", (e) => {
        if (!mobileSheet.hidden && !mobileSheet.contains(e.target) && e.target !== menuBtn) {
          closeMenu();
        }
      });
    }

    if ("IntersectionObserver" in window && navLinks.length > 0) {
      const sections = navLinks
        .map((a) => document.querySelector(a.getAttribute("href")))
        .filter(Boolean);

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

  /* ==================== 7. 滚动渐显 + 作者头像长按加速彩蛋 ==================== */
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
    let speed = 30; // deg/s (12s per revolution)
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
    initDeepTabs();
    initHeroDemo();
    initGalleryAndSheet();
    initFaq();
    initNavigation();
    initRevealAndAvatar();
  });
})();
