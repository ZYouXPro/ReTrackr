/**
 * COUI-Kit 17 Web Physics & Interactive Component Runtime
 * 参数与交互模型严格对齐 ItosEO/COUI-Kit 17.0.2 源码：
 * - CouiSpring（阻尼谐振子，支持运行中保留初速重定向）
 * - CouiPressMotion / CouiTouchMotion（跟手橡皮筋位移 + 体积守恒形变）
 * - Switch（44x24px，可拖拽、速度拉伸、过半/速度回弹吸附）
 * - SegmentedControl（可拖拽白胶囊切项 + 越界橡皮筋）
 * - Menu / OverlayDropdownPreference（28px 连续圆角磨砂玻璃、重力弧线三通道弹簧、共享滑动按压遮罩、12% 强调色选中胶囊无勾）
 * - NavigationBar（透明玻璃胶囊 + 左侧无色搜索融球 + 右侧 Notes 琥珀黄融球 + 横拖跨项预选 + 无 FAB 自动拉宽）
 * - WheelPicker（惯性甩动 + 3D 景深 + 磁吸回正） & BottomSheet（手势下拉关闭）
 */
(function (global) {
  "use strict";

  const TWO_PI = Math.PI * 2;
  const reducedMotion =
    global.matchMedia && global.matchMedia("(prefers-reduced-motion: reduce)").matches;

  /* ==================== 1. CouiSpring ==================== */
  const activeSprings = new Set();
  let springRaf = 0;
  let lastSpringTs = 0;

  function tickSprings(now) {
    if (!lastSpringTs) lastSpringTs = now;
    const rawDt = Math.min((now - lastSpringTs) / 1000, 0.05);
    lastSpringTs = now;

    const subSteps = Math.max(1, Math.ceil(rawDt / 0.004));
    const dt = rawDt / subSteps;

    activeSprings.forEach((sp) => {
      if (!sp._running) {
        activeSprings.delete(sp);
        return;
      }
      for (let i = 0; i < subSteps; i++) {
        const disp = sp.value - sp.target;
        const accel = -sp.stiffness * disp - sp.damping * sp.velocity;
        sp.velocity += accel * dt;
        sp.value += sp.velocity * dt;
        if (sp.value < sp.minValue) {
          sp.value = sp.minValue;
          if (sp.velocity < 0) sp.velocity = 0;
        } else if (sp.value > sp.maxValue) {
          sp.value = sp.maxValue;
          if (sp.velocity > 0) sp.velocity = 0;
        }
      }
      if (sp._onFrame) sp._onFrame(sp.value, sp.velocity);

      if (
        Math.abs(sp.value - sp.target) <= sp.threshold &&
        Math.abs(sp.velocity) <= sp.threshold * 14
      ) {
        sp.value = sp.target;
        sp.velocity = 0;
        sp._running = false;
        activeSprings.delete(sp);
        if (sp._onFrame) sp._onFrame(sp.value, 0);
        if (sp._onEnd) {
          const cb = sp._onEnd;
          sp._onEnd = null;
          cb();
        }
      }
    });

    if (activeSprings.size > 0) {
      springRaf = requestAnimationFrame(tickSprings);
    } else {
      springRaf = 0;
      lastSpringTs = 0;
    }
  }

  function ensureSpringLoop() {
    if (!springRaf && activeSprings.size > 0) {
      lastSpringTs = 0;
      springRaf = requestAnimationFrame(tickSprings);
    }
  }

  class CouiSpring {
    constructor(initial = 0, threshold = 0.001, onFrame = null) {
      this.value = initial;
      this.target = initial;
      this.velocity = 0;
      this.threshold = threshold;
      this.stiffness = 300;
      this.damping = 24;
      this.minValue = -Infinity;
      this.maxValue = Infinity;
      this._running = false;
      this._onFrame = onFrame;
      this._onEnd = null;
    }

    setBounds(minVal, maxVal) {
      this.minValue = minVal;
      this.maxValue = maxVal;
    }

    animateTo(target, response = 0.35, bounce = 0, opts = {}) {
      const { velocity = null, onFrame = null, onEnd = null } = opts;
      if (onFrame) this._onFrame = onFrame;
      this._onEnd = onEnd || null;
      this.target = Math.max(this.minValue, Math.min(this.maxValue, target));

      if (reducedMotion || response <= 0.001) {
        this.value = this.target;
        this.velocity = 0;
        this._running = false;
        activeSprings.delete(this);
        if (this._onFrame) this._onFrame(this.value, 0);
        if (this._onEnd) {
          const cb = this._onEnd;
          this._onEnd = null;
          cb();
        }
        return;
      }

      const omega = TWO_PI / Math.max(response, 0.04);
      const dampingRatio = Math.max(0.08, 1 - bounce);
      this.stiffness = omega * omega;
      this.damping = 2 * dampingRatio * omega;
      if (velocity !== null && Number.isFinite(velocity)) {
        this.velocity = velocity;
      }
      this._running = true;
      activeSprings.add(this);
      ensureSpringLoop();
    }

    snapTo(next) {
      this._running = false;
      activeSprings.delete(this);
      this.value = next;
      this.target = next;
      this.velocity = 0;
      this._onEnd = null;
      if (this._onFrame) this._onFrame(this.value, 0);
    }

    cancel() {
      this._running = false;
      activeSprings.delete(this);
      this._onEnd = null;
    }
  }

  /* ==================== 2. CouiTouchMotion + CouiPressMotion ==================== */
  function rubber(distance, ratio, maximum) {
    if (maximum <= 0) return 0;
    const sign = distance < 0 ? -1 : 1;
    const absD = Math.abs(distance);
    return sign * (1 - 1 / ((absD * ratio) / maximum + 1)) * maximum;
  }

  function inverseRubber(value, ratio, maximum) {
    const mag = Math.abs(value);
    if (mag >= maximum || ratio <= 0) return (value < 0 ? -1 : 1) * maximum;
    return ((value < 0 ? -1 : 1) * mag * maximum) / (ratio * (maximum - mag));
  }

  function computePressTarget(width, height) {
    const minArea = 400;
    const maxArea = 22500;
    const areaProgress = Math.max(0, Math.min(1, (width * height - minArea) / (maxArea - minArea)));
    const areaScale = 0.88 + 0.09 * Math.sqrt(areaProgress);
    const aspect = Math.max(width, height) / Math.max(1, Math.min(width, height));
    const candy = aspect > 2;
    const aspectScale = 0.9 + 0.08 * Math.max(0, Math.min(1, (aspect - 2) / 13));
    return {
      target: Math.max(0.86, Math.min(0.985, candy ? (areaScale + aspectScale) * 0.5 : areaScale)),
      candy,
    };
  }

  function maxDeformScale(width, height) {
    const area = width * height;
    const shortSide = Math.min(width, height);
    if (shortSide <= 0 || area <= 6400) return 1.14;
    const aspect = Math.max(width, height) / shortSide;
    const decay = Math.min(0.018 * (aspect - 1) + 0.24 * Math.log(area / 6400), 1);
    return Math.max(1.03, 1.03 + (1.14 - 1.03) * (1 - decay));
  }

  function attachCouiTouch(el, opts = {}) {
    if (!el) return null;
    const {
      deform = true,
      stretchDistance = 22,
      deformDistance = 140,
      onTransform = null,
      allowDrag = true,
    } = opts;

    const state = { tx: 0, ty: 0, sx: 1, sy: 1, press: 1 };

    const apply = () => {
      const fx = state.sx + state.press - 1;
      const fy = state.sy + state.press - 1;
      if (onTransform) {
        onTransform(state.tx, state.ty, fx, fy);
      } else {
        el.style.transform = `translate3d(${state.tx.toFixed(2)}px, ${state.ty.toFixed(2)}px, 0) scale(${fx.toFixed(4)}, ${fy.toFixed(4)})`;
      }
    };

    const txSpring = new CouiSpring(0, 0.08, (v) => { state.tx = v; apply(); });
    const tySpring = new CouiSpring(0, 0.08, (v) => { state.ty = v; apply(); });
    const sxSpring = new CouiSpring(1, 0.0005, (v) => { state.sx = v; apply(); });
    const sySpring = new CouiSpring(1, 0.0005, (v) => { state.sy = v; apply(); });
    const pressSpring = new CouiSpring(1, 0.0008, (v) => { state.press = v; apply(); });

    let activeId = null;
    let originX = 0;
    let originY = 0;
    let maxScale = 1.12;
    let isCandy = false;
    let lastX = 0;
    let lastY = 0;
    let lastT = 0;
    let vx = 0;
    let vy = 0;

    function onDown(e) {
      if (e.button !== undefined && e.button !== 0) return;
      activeId = e.pointerId;
      const rect = el.getBoundingClientRect();
      const { target, candy } = computePressTarget(rect.width, rect.height);
      isCandy = candy;
      maxScale = maxDeformScale(rect.width, rect.height);
      pressSpring.animateTo(target, candy ? 0.28 : 0.24, 0);

      originX = e.clientX - inverseRubber(state.tx, 0.08, stretchDistance);
      originY = e.clientY - inverseRubber(state.ty, 0.08, stretchDistance);
      lastX = e.clientX;
      lastY = e.clientY;
      lastT = performance.now();
      vx = 0;
      vy = 0;
    }

    function onMove(e) {
      if (!allowDrag || activeId === null || e.pointerId !== activeId) return;
      const now = performance.now();
      const dt = Math.max(0.004, (now - lastT) / 1000);
      vx = vx * 0.5 + ((e.clientX - lastX) / dt) * 0.5;
      vy = vy * 0.5 + ((e.clientY - lastY) / dt) * 0.5;
      lastX = e.clientX;
      lastY = e.clientY;
      lastT = now;

      const dx = e.clientX - originX;
      const dy = e.clientY - originY;
      if (Math.abs(dx) >= 3 || Math.abs(dy) >= 3) {
        txSpring.animateTo(rubber(dx, 0.14, stretchDistance), 0.14, 0.12);
        tySpring.animateTo(rubber(dy, 0.14, stretchDistance), 0.14, 0.12);
      }

      if (deform) {
        const ax = Math.abs(dx);
        const ay = Math.abs(dy);
        if (ax >= 4 || ay >= 4) {
          const sx = 1 + ((maxScale - 1) * rubber(ax, 0.55, deformDistance)) / deformDistance;
          const sy = 1 + ((maxScale - 1) * rubber(ay, 0.55, deformDistance)) / deformDistance;
          const sum = ax + ay;
          const xw = ax / sum;
          const yw = ay / sum;
          const targetX = Math.exp(Math.log(1 / sy) * yw + Math.log(sx) * xw);
          const targetY = Math.exp(Math.log(sy) * yw + Math.log(1 / sx) * xw);
          sxSpring.animateTo(targetX, 0.15, 0.12);
          sySpring.animateTo(targetY, 0.15, 0.12);
        }
      }
    }

    function onUp(e) {
      if (activeId === null || (e && e.pointerId !== activeId)) return;
      activeId = null;
      pressSpring.animateTo(1, 0.42, isCandy ? 0.45 : 0.52);
      const clampedVx = Math.max(-420, Math.min(420, vx * 0.18));
      const clampedVy = Math.max(-420, Math.min(420, vy * 0.18));
      txSpring.animateTo(0, 0.42, 0.56, { velocity: clampedVx });
      tySpring.animateTo(0, 0.42, 0.56, { velocity: clampedVy });
      if (deform) {
        sxSpring.animateTo(1, 0.42, 0.52);
        sySpring.animateTo(1, 0.42, 0.52);
      }
    }

    el.addEventListener("pointerdown", onDown);
    global.addEventListener("pointermove", onMove);
    global.addEventListener("pointerup", onUp);
    global.addEventListener("pointercancel", onUp);

    return {
      reset() {
        txSpring.snapTo(0);
        tySpring.snapTo(0);
        sxSpring.snapTo(1);
        sySpring.snapTo(1);
        pressSpring.snapTo(1);
      },
    };
  }

  /* ==================== 3. CouiSwitch（44x24px 精确原厂尺寸 + 速度拉伸） ==================== */
  function lerpRgb(c1, c2, t) {
    const r = Math.round(c1[0] + (c2[0] - c1[0]) * t);
    const g = Math.round(c1[1] + (c2[1] - c1[1]) * t);
    const b = Math.round(c1[2] + (c2[2] - c1[2]) * t);
    const a = (c1[3] + (c2[3] - c1[3]) * t).toFixed(3);
    return `rgba(${r}, ${g}, ${b}, ${a})`;
  }

  function enhanceCouiSwitch(btn, onChange) {
    if (!btn || btn._couiSwitch) return btn && btn._couiSwitch;
    const thumb = btn.querySelector(".coui-switch-thumb");
    if (!thumb) return null;

    const TRAVEL = 20;
    const THUMB_BASE = 18;
    let checked = btn.getAttribute("aria-checked") === "true";
    let pos = checked ? TRAVEL : 0;
    let stretch = 1;
    let dragging = false;
    let moved = false;
    let startX = 0;
    let startPos = 0;
    let lastX = 0;
    let lastT = 0;
    let vx = 0;

    function getTrackPalette() {
      const dark = document.documentElement.dataset.theme === "night";
      return {
        off: dark ? [255, 255, 255, 0.25] : [0, 0, 0, 0.16],
        on: dark ? [26, 140, 255, 1] : [0, 128, 255, 1],
      };
    }

    function render() {
      const frac = Math.max(0, Math.min(1, pos / TRAVEL));
      const pal = getTrackPalette();
      btn.style.backgroundColor = lerpRgb(pal.off, pal.on, frac);
      const w = THUMB_BASE * stretch;
      const extra = w - THUMB_BASE;
      const drawX = Math.max(0, Math.min(TRAVEL - extra, pos - extra * frac));
      thumb.style.width = `${w.toFixed(2)}px`;
      thumb.style.transform = `translate3d(${drawX.toFixed(2)}px, 0, 0)`;
    }

    const posSpring = new CouiSpring(pos, 0.06, (v) => { pos = v; render(); });
    posSpring.setBounds(0, TRAVEL);
    const stretchSpring = new CouiSpring(1, 0.002, (v) => { stretch = v; render(); });

    function setChecked(next, animate = true, initVel = null) {
      const changed = next !== checked;
      checked = next;
      btn.setAttribute("aria-checked", String(checked));
      if (animate) {
        posSpring.animateTo(checked ? TRAVEL : 0, 0.4, 0.3, { velocity: initVel });
        stretchSpring.animateTo(1, 0.34, 0.2);
      } else {
        posSpring.snapTo(checked ? TRAVEL : 0);
        stretchSpring.snapTo(1);
      }
      if (changed) {
        btn.dispatchEvent(new CustomEvent("coui-switch-change", { detail: checked }));
        if (onChange) onChange(checked);
      }
    }

    btn.addEventListener("pointerdown", (e) => {
      if (e.button !== undefined && e.button !== 0) return;
      dragging = true;
      moved = false;
      startX = e.clientX;
      startPos = pos;
      lastX = e.clientX;
      lastT = performance.now();
      vx = 0;
      btn.setPointerCapture(e.pointerId);
      stretchSpring.animateTo(1.26, 0.22, 0);
    });

    btn.addEventListener("pointermove", (e) => {
      if (!dragging) return;
      const dx = e.clientX - startX;
      if (Math.abs(dx) > 3) moved = true;
      const now = performance.now();
      const dt = Math.max(0.004, (now - lastT) / 1000);
      vx = vx * 0.4 + ((e.clientX - lastX) / dt) * 0.6;
      lastX = e.clientX;
      lastT = now;

      if (moved) {
        const targetPos = Math.max(0, Math.min(TRAVEL, startPos + dx));
        posSpring.animateTo(targetPos, 0.16, 0);
        const speedStretch = Math.min(1.34, 1.2 + Math.abs(vx) / 2600);
        stretchSpring.animateTo(speedStretch, 0.18, 0);
      }
    });

    function finishDrag() {
      if (!dragging) return;
      dragging = false;
      if (!moved) {
        setChecked(!checked, true);
      } else {
        let next = pos >= TRAVEL * 0.5;
        if (Math.abs(vx) > 220) next = vx > 0;
        setChecked(next, true, Math.max(-520, Math.min(520, vx * 0.35)));
      }
    }

    btn.addEventListener("pointerup", finishDrag);
    btn.addEventListener("pointercancel", () => {
      if (!dragging) return;
      dragging = false;
      setChecked(checked, true);
    });
    btn.addEventListener("keydown", (e) => {
      if (e.key === " " || e.key === "Enter") {
        e.preventDefault();
        setChecked(!checked, true);
      }
    });
    document.addEventListener("coui-theme-change", render);

    render();
    const api = { get checked() { return checked; }, setChecked };
    btn._couiSwitch = api;
    return api;
  }

  /* ==================== 4. CouiSegmentedControl ==================== */
  function enhanceCouiSegmented(group) {
    if (!group || group._couiSeg) return group && group._couiSeg;
    const thumb = group.querySelector(".coui-segmented-thumb");
    const buttons = Array.from(group.querySelectorAll(".coui-segmented-btn"));
    if (!thumb || buttons.length === 0) return null;

    let selectedIdx = Math.max(0, buttons.findIndex((b) => b.classList.contains("is-active")));
    let thumbX = 0;
    let thumbW = 0;
    let thumbScale = 1;
    let initialized = false;

    const renderThumb = () => {
      thumb.style.width = `${Math.max(16, thumbW).toFixed(2)}px`;
      thumb.style.transform = `translate3d(${thumbX.toFixed(2)}px, 0, 0) scale(${thumbScale.toFixed(4)})`;
    };

    const xSpring = new CouiSpring(0, 0.1, (v) => { thumbX = v; renderThumb(); });
    const wSpring = new CouiSpring(0, 0.1, (v) => { thumbW = v; renderThumb(); });
    const sSpring = new CouiSpring(1, 0.001, (v) => { thumbScale = v; renderThumb(); });

    function metricOf(idx) {
      const btn = buttons[idx] || buttons[0];
      return { x: btn.offsetLeft, w: btn.offsetWidth };
    }

    function sync(animate = true) {
      const m = metricOf(selectedIdx);
      if (m.w <= 0) return;
      if (!initialized || !animate) {
        initialized = true;
        xSpring.snapTo(m.x);
        wSpring.snapTo(m.w);
      } else {
        xSpring.animateTo(m.x, 0.34, 0.18);
        wSpring.animateTo(m.w, 0.34, 0.14);
      }
      buttons.forEach((b, i) => {
        const active = i === selectedIdx;
        b.classList.toggle("is-active", active);
        b.setAttribute("aria-selected", String(active));
      });
    }

    function selectIndex(idx, emit = true) {
      const clamped = Math.max(0, Math.min(buttons.length - 1, idx));
      const changed = clamped !== selectedIdx;
      selectedIdx = clamped;
      sync(true);
      if (changed && emit) {
        group.dispatchEvent(new CustomEvent("coui-segment-change", { detail: buttons[selectedIdx].dataset.value }));
      }
    }

    function hitIndex(clientX) {
      const rect = group.getBoundingClientRect();
      const localX = clientX - rect.left + group.scrollLeft;
      for (let i = 0; i < buttons.length; i++) {
        const b = buttons[i];
        if (localX >= b.offsetLeft && localX <= b.offsetLeft + b.offsetWidth) return i;
      }
      return localX < 0 ? 0 : buttons.length - 1;
    }

    attachCouiTouch(group, { deform: false, stretchDistance: 10 });

    let pointerId = null;
    let draggingThumb = false;
    let startX = 0;
    let startThumbX = 0;

    group.addEventListener("pointerdown", (e) => {
      if (e.button !== undefined && e.button !== 0) return;
      pointerId = e.pointerId;
      const idx = hitIndex(e.clientX);
      draggingThumb = idx === selectedIdx;
      startX = e.clientX;
      startThumbX = thumbX;
      if (draggingThumb) {
        sSpring.animateTo(0.95, 0.22, 0);
        group.setPointerCapture(e.pointerId);
      }
    });

    group.addEventListener("pointermove", (e) => {
      if (pointerId === null || e.pointerId !== pointerId || !draggingThumb) return;
      const dx = e.clientX - startX;
      const first = metricOf(0);
      const last = metricOf(buttons.length - 1);
      const raw = startThumbX + dx;
      let clamped = raw;
      if (raw < first.x) clamped = first.x + rubber(raw - first.x, 0.28, 12);
      else if (raw > last.x) clamped = last.x + rubber(raw - last.x, 0.28, 12);
      xSpring.animateTo(clamped, 0.14, 0);

      const hoverIdx = hitIndex(e.clientX);
      if (hoverIdx !== selectedIdx) {
        selectedIdx = hoverIdx;
        wSpring.animateTo(metricOf(selectedIdx).w, 0.28, 0.1);
        buttons.forEach((b, i) => {
          const active = i === selectedIdx;
          b.classList.toggle("is-active", active);
          b.setAttribute("aria-selected", String(active));
        });
        group.dispatchEvent(new CustomEvent("coui-segment-change", { detail: buttons[selectedIdx].dataset.value }));
      }
    });

    function endPointer(e) {
      if (pointerId === null || (e && e.pointerId !== pointerId)) return;
      const wasDragging = draggingThumb;
      pointerId = null;
      draggingThumb = false;
      sSpring.animateTo(1, 0.34, 0.25);
      if (!wasDragging && e) selectIndex(hitIndex(e.clientX), true);
      else sync(true);
    }

    group.addEventListener("pointerup", endPointer);
    group.addEventListener("pointercancel", () => {
      pointerId = null;
      draggingThumb = false;
      sSpring.animateTo(1, 0.34, 0.25);
      sync(true);
    });

    buttons.forEach((b, i) => {
      b.addEventListener("keydown", (e) => {
        if (e.key === "ArrowRight") { e.preventDefault(); selectIndex(i + 1, true); buttons[selectedIdx].focus(); }
        if (e.key === "ArrowLeft") { e.preventDefault(); selectIndex(i - 1, true); buttons[selectedIdx].focus(); }
      });
    });

    requestAnimationFrame(() => sync(false));
    if (document.fonts && document.fonts.ready) document.fonts.ready.then(() => sync(false));
    global.addEventListener("resize", () => sync(false));

    const api = { selectIndex, sync };
    group._couiSeg = api;
    return api;
  }

  /* ==================== 5. Real COUI Menu（28dp 圆角 + 重力弧线三通道弹簧 + 滑动共享按压遮罩 + 无勾 12% 强调胶囊） ==================== */
  let activeMenuCloser = null;

  function buildGravityArc(startX, startY) {
    const dx = -startX;
    const dy = -startY;
    const dist = Math.hypot(dx, dy);
    if (dist < 1) {
      return () => ({ x: 0, y: 0 });
    }
    const distWeight = Math.max(0, Math.min(1, (dist - 24) / 280));
    const dirWeight = Math.min(Math.abs(dx), Math.abs(dy)) / (Math.max(Math.abs(dx), Math.abs(dy)) + 0.0001);
    const arc = 56 * distWeight * dirWeight;
    let nx = -dy / dist;
    let ny = dx / dist;
    if (ny < 0) { nx = -nx; ny = -ny; }
    if (Math.abs(ny) < 0.001) { nx = 0; ny = 1; }
    const gx = nx * arc;
    const gy = ny * arc;
    const c1x = startX + dx * 0.35 + gx;
    const c1y = startY + dy * 0.35 + gy;
    const c2x = startX + dx * 0.65 + gx;
    const c2y = startY + dy * 0.65 + gy;
    return (t) => {
      const r = 1 - t;
      return {
        x: startX * r * r * r + c1x * 3 * r * r * t + c2x * 3 * r * t * t,
        y: startY * r * r * r + c1y * 3 * r * r * t + c2y * 3 * r * t * t,
      };
    };
  }

  function openCouiMenu(anchorEl, options, onSelect, opts = {}) {
    if (activeMenuCloser) {
      const prevAnchor = activeMenuCloser._anchor;
      activeMenuCloser(false);
      if (prevAnchor === anchorEl) return;
    }

    const { align = "right", title = null, container = document.body, clientEvent = null } = opts;
    const isFixed = container === document.body;
    const hostRect = isFixed
      ? { left: 0, top: 0, width: window.innerWidth, height: window.innerHeight }
      : container.getBoundingClientRect();
    const aRect = anchorEl.getBoundingClientRect();

    const menu = document.createElement("div");
    menu.className = "coui-popup-menu";
    menu.setAttribute("role", "menu");
    menu.style.position = isFixed ? "fixed" : "absolute";

    if (title) {
      const hdr = document.createElement("div");
      hdr.className = "coui-popup-header";
      hdr.textContent = title;
      menu.appendChild(hdr);
    }

    const listWrap = document.createElement("div");
    listWrap.className = "coui-popup-list";

    // COUI Menu.kt: 共享滑动按压遮罩（CouiMenuPressedIndicator）
    const pressedMask = document.createElement("div");
    pressedMask.className = "coui-popup-pressed-mask";
    listWrap.appendChild(pressedMask);

    const itemEls = [];
    options.forEach((opt, idx) => {
      if (opt.dividerBefore) {
        const div = document.createElement("div");
        div.className = "coui-popup-divider";
        listWrap.appendChild(div);
      }
      const row = document.createElement("button");
      row.type = "button";
      row.className = "coui-popup-item" + (opt.selected ? " is-selected" : "");
      row.setAttribute("role", "menuitemradio");
      row.setAttribute("aria-checked", String(Boolean(opt.selected)));
      row.dataset.index = String(idx);

      const textSpan = document.createElement("span");
      textSpan.className = "coui-popup-label";
      textSpan.textContent = opt.label;
      row.appendChild(textSpan);

      listWrap.appendChild(row);
      itemEls.push(row);
    });

    menu.appendChild(listWrap);
    container.appendChild(menu);

    // 精确对齐锚点（对齐 COUI PopupPositionProvider）
    const mRect = menu.getBoundingClientRect();
    const pad = 10;
    const anchorRightX = aRect.right - hostRect.left;
    const anchorLeftX = aRect.left - hostRect.left;
    let left = align === "right" ? anchorRightX - mRect.width : anchorLeftX;
    left = Math.max(pad, Math.min(hostRect.width - mRect.width - pad, left));

    const spaceBelow = hostRect.height - (aRect.bottom - hostRect.top);
    const openUpward = spaceBelow < mRect.height + 14 && aRect.top - hostRect.top > mRect.height + 14;
    let top = openUpward
      ? aRect.top - hostRect.top - mRect.height - 4
      : aRect.bottom - hostRect.top + 4;
    top = Math.max(pad, Math.min(hostRect.height - mRect.height - pad, top));

    menu.style.left = `${left}px`;
    menu.style.top = `${top}px`;
    menu.style.transformOrigin = "50% 50%";

    // 计算真实重力弧线起点（触点或锚点边沿相对菜单中心的向量）
    const menuCx = left + mRect.width / 2;
    const menuCy = top + mRect.height / 2;
    const anchorX = clientEvent
      ? clientEvent.clientX - hostRect.left
      : align === "right"
      ? anchorRightX - 18
      : anchorLeftX + 18;
    const anchorY = clientEvent
      ? clientEvent.clientY - hostRect.top
      : openUpward
      ? aRect.top - hostRect.top
      : aRect.bottom - hostRect.top;

    const evalPath = buildGravityArc(anchorX - menuCx, anchorY - menuCy);

    // COUI MenuMotion.kt 精确三通道弹簧参数
    let pathP = 0;
    let scaleP = 0.22;
    let alphaP = 0;
    const renderFrame = () => {
      const pos = evalPath(pathP);
      const s = Math.max(0.01, scaleP);
      menu.style.opacity = `${Math.max(0, Math.min(1, alphaP)).toFixed(3)}`;
      menu.style.transform = `translate3d(${pos.x.toFixed(2)}px, ${pos.y.toFixed(2)}px, 0) scale(${s.toFixed(4)})`;
    };

    const pathSp = new CouiSpring(pathP, 0.001, (v) => { pathP = v; renderFrame(); });
    const scaleSp = new CouiSpring(scaleP, 0.001, (v) => { scaleP = v; renderFrame(); });
    const alphaSp = new CouiSpring(alphaP, 0.004, (v) => { alphaP = v; renderFrame(); });

    renderFrame();
    pathSp.animateTo(1, 0.29, 0.13);
    scaleSp.animateTo(1, 0.4, 0.2);
    alphaSp.animateTo(1, 0.27, 0);

    // 共享滑动按压遮罩弹簧（Menu.kt: response = 0.15, bounce = 0）
    let maskY = 0;
    let maskAlpha = 0;
    const renderMask = () => {
      pressedMask.style.opacity = maskAlpha.toFixed(3);
      pressedMask.style.transform = `translate3d(0, ${maskY.toFixed(2)}px, 0)`;
    };
    const maskYSp = new CouiSpring(0, 0.15, (v) => { maskY = v; renderMask(); });
    const maskASp = new CouiSpring(0, 0.01, (v) => { maskAlpha = v; renderMask(); });

    let closed = false;
    let pointerDown = false;
    let activeIdx = null;

    function rowIndexAt(clientY, clientX) {
      const mr = menu.getBoundingClientRect();
      if (clientX < mr.left || clientX > mr.right) return null;
      for (let i = 0; i < itemEls.length; i++) {
        const r = itemEls[i].getBoundingClientRect();
        if (clientY >= r.top && clientY <= r.bottom) return i;
      }
      return null;
    }

    function moveMaskTo(idx, snap = false) {
      if (idx === null || !itemEls[idx]) {
        maskASp.animateTo(0, 0.18, 0);
        return;
      }
      const targetY = itemEls[idx].offsetTop;
      if (snap || maskAlpha < 0.05) {
        maskYSp.snapTo(targetY);
      } else {
        maskYSp.animateTo(targetY, 0.15, 0);
      }
      maskASp.animateTo(1, 0.12, 0);
    }

    function close(immediate = false) {
      if (closed) return;
      closed = true;
      document.removeEventListener("pointerdown", onOutside, true);
      document.removeEventListener("keydown", onKey);
      if (activeMenuCloser === close) activeMenuCloser = null;
      if (immediate || reducedMotion) {
        menu.remove();
        return;
      }
      menu.style.pointerEvents = "none";
      pathSp.animateTo(0, 0.26, 0);
      scaleSp.animateTo(0.28, 0.21, 0);
      alphaSp.animateTo(0, 0.23, 0, { onEnd: () => menu.remove() });
    }
    close._anchor = anchorEl;
    activeMenuCloser = close;

    listWrap.addEventListener("pointerdown", (e) => {
      if (e.button !== undefined && e.button !== 0) return;
      pointerDown = true;
      activeIdx = rowIndexAt(e.clientY, e.clientX);
      moveMaskTo(activeIdx, true);
      listWrap.setPointerCapture(e.pointerId);
    });

    listWrap.addEventListener("pointermove", (e) => {
      if (!pointerDown) {
        // 桌面悬停也有轻柔滑动预览
        const hoverIdx = rowIndexAt(e.clientY, e.clientX);
        if (hoverIdx !== activeIdx) {
          activeIdx = hoverIdx;
          moveMaskTo(activeIdx, false);
        }
        return;
      }
      const nextIdx = rowIndexAt(e.clientY, e.clientX);
      if (nextIdx !== activeIdx) {
        activeIdx = nextIdx;
        moveMaskTo(activeIdx, false);
      }
    });

    listWrap.addEventListener("pointerleave", () => {
      if (!pointerDown) {
        activeIdx = null;
        moveMaskTo(null);
      }
    });

    listWrap.addEventListener("pointerup", (e) => {
      if (!pointerDown) return;
      pointerDown = false;
      const finalIdx = rowIndexAt(e.clientY, e.clientX);
      moveMaskTo(null);
      if (finalIdx !== null && options[finalIdx]) {
        const picked = options[finalIdx];
        close(false);
        if (onSelect) onSelect(picked.value, picked);
      }
    });

    listWrap.addEventListener("pointercancel", () => {
      pointerDown = false;
      activeIdx = null;
      moveMaskTo(null);
    });

    function onOutside(e) {
      if (!menu.contains(e.target) && !anchorEl.contains(e.target)) close(false);
    }
    function onKey(e) {
      if (e.key === "Escape") close(false);
    }

    setTimeout(() => {
      document.addEventListener("pointerdown", onOutside, true);
      document.addEventListener("keydown", onKey);
    }, 0);

    return close;
  }

  /* ==================== 6. CouiWheelPicker ==================== */
  function enhanceCouiWheel(el, config) {
    if (!el) return null;
    const { min = 0, max = 23, step = 1, value = 7, pad = 2, onChange = null } = config;
    const values = [];
    for (let v = min; v <= max; v += step) values.push(v);
    const ITEM_H = 34;

    el.innerHTML = "";
    const track = document.createElement("div");
    track.className = "coui-wheel-track";
    const rows = values.map((v) => {
      const item = document.createElement("div");
      item.className = "coui-wheel-item";
      item.textContent = String(v).padStart(pad, "0");
      track.appendChild(item);
      return item;
    });
    el.appendChild(track);

    let index = Math.max(0, values.indexOf(value));
    let scrollY = index * ITEM_H;

    function render() {
      const centerOffset = el.clientHeight / 2 - ITEM_H / 2 || ITEM_H;
      track.style.transform = `translate3d(0, ${(centerOffset - scrollY).toFixed(2)}px, 0)`;
      const floatIdx = scrollY / ITEM_H;
      rows.forEach((row, i) => {
        const dist = Math.abs(i - floatIdx);
        const alpha = dist < 0.45 ? 1 : dist < 1.4 ? 0.5 : dist < 2.2 ? 0.22 : 0.08;
        const scale = Math.max(0.78, 1 - dist * 0.11);
        row.style.opacity = alpha.toFixed(2);
        row.style.transform = `scale(${scale.toFixed(3)})`;
        row.classList.toggle("is-center", dist < 0.45);
      });
    }

    const scrollSp = new CouiSpring(scrollY, 0.15, (v) => { scrollY = v; render(); });

    function commitIndex(nextIdx, animate = true, vel = 0) {
      const clamped = Math.max(0, Math.min(values.length - 1, nextIdx));
      const changed = clamped !== index;
      index = clamped;
      const targetY = index * ITEM_H;
      if (animate) scrollSp.animateTo(targetY, 0.36, 0.1, { velocity: vel });
      else scrollSp.snapTo(targetY);
      if (changed && onChange) onChange(values[index]);
    }

    let dragging = false;
    let startY = 0;
    let startScroll = 0;
    let lastY = 0;
    let lastT = 0;
    let vy = 0;

    el.addEventListener("pointerdown", (e) => {
      dragging = true;
      startY = e.clientY;
      startScroll = scrollY;
      lastY = e.clientY;
      lastT = performance.now();
      vy = 0;
      scrollSp.cancel();
      el.setPointerCapture(e.pointerId);
    });

    el.addEventListener("pointermove", (e) => {
      if (!dragging) return;
      const now = performance.now();
      const dt = Math.max(0.004, (now - lastT) / 1000);
      vy = vy * 0.5 + ((lastY - e.clientY) / dt) * 0.5;
      lastY = e.clientY;
      lastT = now;

      const maxScroll = (values.length - 1) * ITEM_H;
      const raw = startScroll + (startY - e.clientY);
      if (raw < 0) scrollY = rubber(raw, 0.35, 36);
      else if (raw > maxScroll) scrollY = maxScroll + rubber(raw - maxScroll, 0.35, 36);
      else scrollY = raw;
      render();
    });

    function endDrag() {
      if (!dragging) return;
      dragging = false;
      const projected = scrollY + vy * 0.14;
      commitIndex(Math.round(projected / ITEM_H), true, Math.max(-700, Math.min(700, vy * 0.45)));
    }

    el.addEventListener("pointerup", endDrag);
    el.addEventListener("pointercancel", endDrag);
    el.addEventListener("wheel", (e) => {
      e.preventDefault();
      commitIndex(index + (e.deltaY > 0 ? 1 : -1), true);
    }, { passive: false });

    requestAnimationFrame(render);
    return {
      get value() { return values[index]; },
      setValue(v) { const i = values.indexOf(v); if (i >= 0) commitIndex(i, true); },
    };
  }

  /* ==================== 7. CouiBottomSheet（手势下拉关闭 + 上拉阻尼） ==================== */
  function enhanceDraggableSheet(backdrop, sheet, onDismiss) {
    if (!backdrop || !sheet) return;
    const handleArea = sheet.querySelector(".coui-sheet-drag-zone") || sheet.querySelector(".coui-sheet-toolbar");
    if (!handleArea) return;

    let offsetY = 0;
    let dragging = false;
    let startY = 0;
    let lastY = 0;
    let lastT = 0;
    let vy = 0;

    function render() {
      sheet.style.transform = `translate3d(0, ${offsetY.toFixed(1)}px, 0)`;
      const h = Math.max(240, sheet.offsetHeight || 400);
      const fade = Math.max(0, Math.min(1, 1 - Math.max(0, offsetY) / (h * 0.9)));
      backdrop.style.backgroundColor = `rgba(0, 0, 0, ${(0.44 * fade).toFixed(3)})`;
    }

    const ySp = new CouiSpring(0, 0.4, (v) => { offsetY = v; render(); });

    handleArea.addEventListener("pointerdown", (e) => {
      if (e.target.closest("button, a")) return;
      dragging = true;
      startY = e.clientY;
      lastY = e.clientY;
      lastT = performance.now();
      vy = 0;
      ySp.cancel();
      sheet.style.animation = "none";
      handleArea.setPointerCapture(e.pointerId);
    });

    handleArea.addEventListener("pointermove", (e) => {
      if (!dragging) return;
      const now = performance.now();
      const dt = Math.max(0.004, (now - lastT) / 1000);
      vy = vy * 0.5 + ((e.clientY - lastY) / dt) * 0.5;
      lastY = e.clientY;
      lastT = now;

      const dy = e.clientY - startY;
      offsetY = dy < 0 ? rubber(dy, 0.25, 28) : dy;
      render();
    });

    function finish() {
      if (!dragging) return;
      dragging = false;
      const h = sheet.offsetHeight || 400;
      if (offsetY > Math.min(130, h * 0.3) || vy > 560) {
        ySp.animateTo(h + 40, 0.28, 0, {
          velocity: Math.max(200, vy),
          onEnd: () => {
            offsetY = 0;
            sheet.style.transform = "";
            backdrop.style.backgroundColor = "";
            if (onDismiss) onDismiss();
          },
        });
      } else {
        ySp.animateTo(0, 0.36, 0.2, { velocity: vy * 0.25 });
      }
    }

    handleArea.addEventListener("pointerup", finish);
    handleArea.addEventListener("pointercancel", finish);
  }

  /* ==================== 8. CouiNavigationBar ==================== */
  function createCouiNavBar(rootEl, opts = {}) {
    if (!rootEl) return null;
    const capsule = rootEl.querySelector(".cnb-capsule-ui");
    const tabs = Array.from(rootEl.querySelectorAll(".cnb-tab"));
    const leftFab = rootEl.querySelector(".cnb-fab-left-ui");
    const rightFab = rootEl.querySelector(".cnb-fab-right-ui");
    const gooLayer = rootEl.querySelector(".cnb-goo-layer");
    const { onSelect = null, onLeftClick = null, onRightClick = null } = opts;

    // 仅在按下/拖拽时浮现的滑动跟手柔光胶囊（松手淡出，对齐 showSelectionIndicator = false）
    const dragPill = document.createElement("span");
    dragPill.className = "cnb-drag-pill";
    dragPill.setAttribute("aria-hidden", "true");
    capsule.insertBefore(dragPill, capsule.firstChild);

    let selected = 0;
    let pending = null;
    let draggingCapsule = false;
    let pointerId = null;

    const capsuleTouch = attachCouiTouch(capsule, {
      deform: true,
      stretchDistance: 14,
      deformDistance: 150,
      onTransform: (tx, ty, sx, sy) => {
        capsule.style.transform = `translate3d(calc(-50% + ${tx.toFixed(2)}px), ${ty.toFixed(2)}px, 0) scale(${sx.toFixed(4)}, ${sy.toFixed(4)})`;
        const gooCap = gooLayer && gooLayer.querySelector(".cnb-goo-capsule");
        if (gooCap) {
          gooCap.style.transform = `translate3d(calc(-50% + ${tx.toFixed(2)}px), calc(-50% + ${ty.toFixed(2)}px), 0) scale(${sx.toFixed(4)}, ${sy.toFixed(4)})`;
        }
      },
    });

    if (leftFab) {
      attachCouiTouch(leftFab, {
        deform: true,
        stretchDistance: 16,
        onTransform: (tx, ty, sx, sy) => {
          leftFab.style.setProperty("--fab-tx", `${tx.toFixed(2)}px`);
          leftFab.style.setProperty("--fab-ty", `${ty.toFixed(2)}px`);
          leftFab.style.setProperty("--fab-sx", sx.toFixed(4));
          leftFab.style.setProperty("--fab-sy", sy.toFixed(4));
          const gooL = gooLayer && gooLayer.querySelector(".cnb-goo-left");
          if (gooL) {
            gooL.style.setProperty("--fab-tx", `${tx.toFixed(2)}px`);
            gooL.style.setProperty("--fab-ty", `${ty.toFixed(2)}px`);
          }
        },
      });
      leftFab.addEventListener("click", () => onLeftClick && onLeftClick());
    }

    if (rightFab) {
      attachCouiTouch(rightFab, {
        deform: true,
        stretchDistance: 16,
        onTransform: (tx, ty, sx, sy) => {
          rightFab.style.setProperty("--fab-tx", `${tx.toFixed(2)}px`);
          rightFab.style.setProperty("--fab-ty", `${ty.toFixed(2)}px`);
          rightFab.style.setProperty("--fab-sx", sx.toFixed(4));
          rightFab.style.setProperty("--fab-sy", sy.toFixed(4));
          const gooR = gooLayer && gooLayer.querySelector(".cnb-goo-right");
          if (gooR) {
            gooR.style.setProperty("--fab-tx", `${tx.toFixed(2)}px`);
            gooR.style.setProperty("--fab-ty", `${ty.toFixed(2)}px`);
          }
        },
      });
      rightFab.addEventListener("click", () => onRightClick && onRightClick());
    }

    function paintSelection() {
      const preview = pending !== null ? pending : selected;
      tabs.forEach((btn, idx) => {
        btn.classList.toggle("is-active", idx === preview);
        btn.setAttribute("aria-selected", String(idx === selected));
      });
      dragPill.style.transform = `translate3d(${preview * 100}%, 0, 0)`;
      dragPill.classList.toggle("is-visible", draggingCapsule);
    }

    function hitTab(clientX) {
      const r = capsule.getBoundingClientRect();
      const frac = (clientX - r.left) / Math.max(1, r.width);
      return Math.max(0, Math.min(tabs.length - 1, Math.floor(frac * tabs.length)));
    }

    capsule.addEventListener("pointerdown", (e) => {
      if (e.button !== undefined && e.button !== 0) return;
      pointerId = e.pointerId;
      draggingCapsule = true;
      pending = hitTab(e.clientX);
      paintSelection();
      capsule.setPointerCapture(e.pointerId);
    });

    capsule.addEventListener("pointermove", (e) => {
      if (!draggingCapsule || e.pointerId !== pointerId) return;
      const next = hitTab(e.clientX);
      if (next !== pending) {
        pending = next;
        paintSelection();
      }
    });

    function commitDrag(e) {
      if (!draggingCapsule || (e && e.pointerId !== pointerId)) return;
      draggingCapsule = false;
      pointerId = null;
      const target = pending !== null ? pending : selected;
      pending = null;
      if (target !== selected) {
        selected = target;
        paintSelection();
        if (onSelect) onSelect(selected);
      } else {
        paintSelection();
      }
    }

    capsule.addEventListener("pointerup", commitDrag);
    capsule.addEventListener("pointercancel", () => {
      draggingCapsule = false;
      pointerId = null;
      pending = null;
      paintSelection();
    });

    let widenTimer = 0;
    function setFabVisibility(showLeft, showRight) {
      clearTimeout(widenTimer);
      const wantWide = !showLeft && !showRight;
      if (wantWide) {
        rootEl.classList.add("no-left", "no-right");
        widenTimer = setTimeout(() => { rootEl.classList.add("is-wide"); }, 240);
      } else {
        const wasWide = rootEl.classList.contains("is-wide");
        rootEl.classList.remove("is-wide");
        const applyFabs = () => {
          rootEl.classList.toggle("no-left", !showLeft);
          rootEl.classList.toggle("no-right", !showRight);
        };
        if (wasWide) widenTimer = setTimeout(applyFabs, 180);
        else applyFabs();
      }
    }

    paintSelection();
    return {
      get selected() { return selected; },
      setSelected(idx) {
        selected = Math.max(0, Math.min(tabs.length - 1, idx));
        pending = null;
        paintSelection();
      },
      setFabVisibility,
      capsuleTouch,
    };
  }

  global.CouiWeb = {
    CouiSpring,
    attachCouiTouch,
    enhanceCouiSwitch,
    enhanceCouiSegmented,
    openCouiMenu,
    enhanceCouiWheel,
    enhanceDraggableSheet,
    createCouiNavBar,
  };
})(window);
