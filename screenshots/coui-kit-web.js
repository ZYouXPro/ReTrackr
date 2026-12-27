/**
 * COUI-Kit Web Physics, SDF Metaball & Interactive Component Runtime
 * 严格对齐 ItosEO/COUI-Kit 源码：
 * 1. CouiSpring（阻尼谐振子，4ms 子步长，重定向保留速度）
 * 2. CouiTouchMotion / CouiPressMotion（橡皮筋位移 + 体积守恒拉伸形变）
 * 3. CouiSwitch（44x24px，可拖拽、速度拉伸、过半/速度回弹吸附）
 * 4. CouiSegmentedControl（可拖拽白胶囊切项 + 越界橡皮筋）
 * 5. CouiMenu（28dp 磨砂玻璃 + 重力弧线三通道弹簧 + 拖拽菜单本体橡皮筋拉伸 + 共享滑选遮罩 + 无勾 12% 强调胶囊）
 * 6. CouiNavigationBar（WebGL SDF 液态三主体融球着色器 + CouiFabExpansion 0.55/0.35 弹簧 + 跟手拉扯融球 + 横拖跨项预选 + 无 FAB 拉宽）
 * 7. CouiWheelPicker（惯性甩动 + 3D 景深磁吸） & CouiBottomSheet（手势下拉关闭）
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
    if (shortSide <= 0 || area <= 6400) return 1.16;
    const aspect = Math.max(width, height) / shortSide;
    const decay = Math.min(0.015 * (aspect - 1) + 0.22 * Math.log(area / 6400), 1);
    return Math.max(1.045, 1.045 + (1.16 - 1.045) * (1 - decay));
  }

  /**
   * 独立可控的 CouiTouchMotion 控制器（供 Menu、NavigationBar、Button 共享）
   */
  function createTouchMotion(opts = {}) {
    const {
      deform = true,
      pressScaleEnabled = true,
      stretchDistance = 24,
      deformDistance = 135,
      rubberRatio = 0.22,
      onUpdate = null,
    } = opts;

    const st = { tx: 0, ty: 0, sx: 1, sy: 1, press: 1 };
    const emit = () => {
      if (onUpdate) onUpdate(st.tx, st.ty, st.sx + st.press - 1, st.sy + st.press - 1, st);
    };

    const txSp = new CouiSpring(0, 0.08, (v) => { st.tx = v; emit(); });
    const tySp = new CouiSpring(0, 0.08, (v) => { st.ty = v; emit(); });
    const sxSp = new CouiSpring(1, 0.0005, (v) => { st.sx = v; emit(); });
    const sySp = new CouiSpring(1, 0.0005, (v) => { st.sy = v; emit(); });
    const prSp = new CouiSpring(1, 0.0008, (v) => { st.press = v; emit(); });

    let dragging = false;
    let originX = 0;
    let originY = 0;
    let maxScale = 1.12;
    let isCandy = false;
    let lastX = 0;
    let lastY = 0;
    let lastT = 0;
    let vx = 0;
    let vy = 0;

    return {
      state: st,
      begin(clientX, clientY, width, height) {
        dragging = true;
        const { target, candy } = computePressTarget(width, height);
        isCandy = candy;
        maxScale = maxDeformScale(width, height);
        if (pressScaleEnabled) prSp.animateTo(target, candy ? 0.28 : 0.24, 0);

        originX = clientX - inverseRubber(st.tx, rubberRatio, stretchDistance);
        originY = clientY - inverseRubber(st.ty, rubberRatio, stretchDistance);
        lastX = clientX;
        lastY = clientY;
        lastT = performance.now();
        vx = 0;
        vy = 0;
      },
      move(clientX, clientY) {
        if (!dragging) return;
        const now = performance.now();
        const dt = Math.max(0.004, (now - lastT) / 1000);
        vx = vx * 0.5 + ((clientX - lastX) / dt) * 0.5;
        vy = vy * 0.5 + ((clientY - lastY) / dt) * 0.5;
        lastX = clientX;
        lastY = clientY;
        lastT = now;

        const dx = clientX - originX;
        const dy = clientY - originY;
        if (Math.abs(dx) >= 2 || Math.abs(dy) >= 2) {
          txSp.animateTo(rubber(dx, rubberRatio, stretchDistance), 0.14, 0.12);
          tySp.animateTo(rubber(dy, rubberRatio, stretchDistance), 0.14, 0.12);
        }
        if (deform) {
          const ax = Math.abs(dx);
          const ay = Math.abs(dy);
          if (ax >= 3 || ay >= 3) {
            const sx = 1 + ((maxScale - 1) * rubber(ax, 0.62, deformDistance)) / deformDistance;
            const sy = 1 + ((maxScale - 1) * rubber(ay, 0.62, deformDistance)) / deformDistance;
            const sum = ax + ay;
            const xw = ax / sum;
            const yw = ay / sum;
            const targetX = Math.exp(Math.log(1 / sy) * yw + Math.log(sx) * xw);
            const targetY = Math.exp(Math.log(sy) * yw + Math.log(1 / sx) * xw);
            sxSp.animateTo(targetX, 0.15, 0.12);
            sySp.animateTo(targetY, 0.15, 0.12);
          }
        }
      },
      release() {
        if (!dragging) return;
        dragging = false;
        if (pressScaleEnabled) prSp.animateTo(1, 0.42, isCandy ? 0.45 : 0.52);
        const cvx = Math.max(-460, Math.min(460, vx * 0.2));
        const cvy = Math.max(-460, Math.min(460, vy * 0.2));
        txSp.animateTo(0, 0.42, 0.58, { velocity: cvx });
        tySp.animateTo(0, 0.42, 0.58, { velocity: cvy });
        if (deform) {
          sxSp.animateTo(1, 0.42, 0.55);
          sySp.animateTo(1, 0.42, 0.55);
        }
      },
      reset() {
        dragging = false;
        txSp.snapTo(0);
        tySp.snapTo(0);
        sxSp.snapTo(1);
        sySp.snapTo(1);
        prSp.snapTo(1);
      },
    };
  }

  function attachCouiTouch(el, opts = {}) {
    if (!el) return null;
    const { onTransform = null, allowDrag = true } = opts;
    const tm = createTouchMotion({
      ...opts,
      onUpdate: (tx, ty, fx, fy) => {
        if (onTransform) {
          onTransform(tx, ty, fx, fy);
        } else {
          el.style.transform = `translate3d(${tx.toFixed(2)}px, ${ty.toFixed(2)}px, 0) scale(${fx.toFixed(4)}, ${fy.toFixed(4)})`;
        }
      },
    });
    let activeId = null;

    el.addEventListener("pointerdown", (e) => {
      if (e.button !== undefined && e.button !== 0) return;
      activeId = e.pointerId;
      const r = el.getBoundingClientRect();
      tm.begin(e.clientX, e.clientY, r.width, r.height);
    });
    global.addEventListener("pointermove", (e) => {
      if (!allowDrag || activeId === null || e.pointerId !== activeId) return;
      tm.move(e.clientX, e.clientY);
    });
    const end = (e) => {
      if (activeId === null || (e && e.pointerId !== activeId)) return;
      activeId = null;
      tm.release();
    };
    global.addEventListener("pointerup", end);
    global.addEventListener("pointercancel", end);
    return tm;
  }

  /* ==================== 3. CouiSwitch ==================== */
  function lerpRgb(c1, c2, t) {
    const r = Math.round(c1[0] + (c2[0] - c1[0]) * t);
    const g = Math.round(c1[1] + (c2[1] - c1[1]) * t);
    const b = Math.round(c1[2] + (c2[2] - c1[2]) * t);
    const a = (c1[3] + (c2[3] - c1[3]) * t).toFixed(3);
    return `rgba(${r}, ${g}, ${b}, ${a})`;
  }

  function readAccentRgb() {
    const dark = document.documentElement.dataset.theme === "night";
    const raw = getComputedStyle(document.documentElement).getPropertyValue("--accent-rgb").trim();
    if (raw) {
      const nums = raw.split(",").map((s) => Number(s.trim()));
      if (nums.length === 3 && nums.every((n) => Number.isFinite(n))) {
        return nums;
      }
    }
    return dark ? [26, 140, 255] : [0, 128, 255];
  }

  function getRightFabRgb() {
    const dark = document.documentElement.dataset.theme === "night";
    const preset = document.documentElement.dataset.preset || "coui";
    // 对齐 MaterialAppTabBar.kt：COUI 默认配色用 Notes 琥珀黄，切到预制主题色后跟随主题强调色
    if (preset === "coui") {
      return dark ? [229, 161, 0] : [255, 178, 0];
    }
    return readAccentRgb();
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
      const accent = readAccentRgb();
      return {
        off: dark ? [255, 255, 255, 0.25] : [0, 0, 0, 0.16],
        on: [accent[0], accent[1], accent[2], 1],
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

  /* ==================== 5. Real COUI Menu（重力弧线 + 拖拽拉伸形变 CouiTouchMotion + 共享滑选遮罩） ==================== */
  let activeMenuCloser = null;

  function buildGravityArc(startX, startY) {
    const dx = -startX;
    const dy = -startY;
    const dist = Math.hypot(dx, dy);
    if (dist < 1) return () => ({ x: 0, y: 0 });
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

    // Menu.kt L556-566：motion.frame 与 touchMotion 叠加到同一 graphicsLayer！
    let pathP = 0;
    let scaleP = 0.22;
    let alphaP = 0;
    let tTx = 0;
    let tTy = 0;
    let tSx = 1;
    let tSy = 1;

    const renderFrame = () => {
      const pos = evalPath(pathP);
      const sx = Math.max(0.01, scaleP * tSx);
      const sy = Math.max(0.01, scaleP * tSy);
      menu.style.opacity = `${Math.max(0, Math.min(1, alphaP)).toFixed(3)}`;
      menu.style.transform = `translate3d(${(pos.x + tTx).toFixed(2)}px, ${(pos.y + tTy).toFixed(2)}px, 0) scale(${sx.toFixed(4)}, ${sy.toFixed(4)})`;
    };

    const touchMotion = createTouchMotion({
      deform: true,
      pressScaleEnabled: false,
      stretchDistance: 28,
      deformDistance: 120,
      rubberRatio: 0.28,
      onUpdate: (tx, ty, sx, sy) => {
        tTx = tx;
        tTy = ty;
        tSx = sx;
        tSy = sy;
        renderFrame();
      },
    });

    const pathSp = new CouiSpring(pathP, 0.001, (v) => { pathP = v; renderFrame(); });
    const scaleSp = new CouiSpring(scaleP, 0.001, (v) => { scaleP = v; renderFrame(); });
    const alphaSp = new CouiSpring(alphaP, 0.004, (v) => { alphaP = v; renderFrame(); });

    renderFrame();
    pathSp.animateTo(1, 0.29, 0.13);
    scaleSp.animateTo(1, 0.4, 0.2);
    alphaSp.animateTo(1, 0.27, 0);

    // 共享滑动按压遮罩（Menu.kt: response = 0.15, bounce = 0）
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
    let pointerId = null;
    let activeIdx = null;
    let downX = 0;
    let downY = 0;
    let draggedFarOut = false;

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
      if (snap || maskAlpha < 0.05) maskYSp.snapTo(targetY);
      else maskYSp.animateTo(targetY, 0.15, 0);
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

    menu.addEventListener("pointerdown", (e) => {
      if (e.button !== undefined && e.button !== 0) return;
      pointerDown = true;
      pointerId = e.pointerId;
      downX = e.clientX;
      downY = e.clientY;
      draggedFarOut = false;
      const r = menu.getBoundingClientRect();
      touchMotion.begin(e.clientX, e.clientY, r.width, r.height);
      activeIdx = rowIndexAt(e.clientY, e.clientX);
      moveMaskTo(activeIdx, true);
      menu.setPointerCapture(e.pointerId);
    });

    menu.addEventListener("pointermove", (e) => {
      if (!pointerDown) {
        const hoverIdx = rowIndexAt(e.clientY, e.clientX);
        if (hoverIdx !== activeIdx) {
          activeIdx = hoverIdx;
          moveMaskTo(activeIdx, false);
        }
        return;
      }
      if (e.pointerId !== pointerId) return;
      // 菜单本体实时橡皮筋位移 + 体积守恒拉伸形变
      touchMotion.move(e.clientX, e.clientY);

      const nextIdx = rowIndexAt(e.clientY, e.clientX);
      if (nextIdx === null && Math.hypot(e.clientX - downX, e.clientY - downY) > 28) {
        draggedFarOut = true;
      }
      if (nextIdx !== activeIdx) {
        activeIdx = nextIdx;
        moveMaskTo(activeIdx, false);
      }
    });

    menu.addEventListener("pointerleave", () => {
      if (!pointerDown) {
        activeIdx = null;
        moveMaskTo(null);
      }
    });

    function endMenuPointer(e) {
      if (!pointerDown || (e && e.pointerId !== pointerId)) return;
      pointerDown = false;
      pointerId = null;
      touchMotion.release();
      const finalIdx = e ? rowIndexAt(e.clientY, e.clientX) : null;
      moveMaskTo(null);
      // 手指在菜单某一项上松手才提交；拖出菜单外松手只弹性回弹不关闭，方便反复感受拉伸
      if (finalIdx !== null && !draggedFarOut && options[finalIdx]) {
        const picked = options[finalIdx];
        close(false);
        if (onSelect) onSelect(picked.value, picked);
      }
    }

    menu.addEventListener("pointerup", endMenuPointer);
    menu.addEventListener("pointercancel", () => {
      pointerDown = false;
      pointerId = null;
      touchMotion.release();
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

  /* ==================== 7. CouiBottomSheet ==================== */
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

  /* ==================== 8. WebGL SDF Metaball Renderer（零糊边、独立着色、真机三主体融球） ==================== */
  const METABALL_VS = `
    attribute vec2 a_pos;
    void main() { gl_Position = vec4(a_pos, 0.0, 1.0); }
  `;

  const METABALL_FS = `
    precision highp float;
    uniform vec2 u_res;
    uniform float u_dpr;
    uniform float u_dark;

    // vec4(cx, cy, halfW, halfH) in CSS px
    uniform vec4 u_cap;
    uniform vec4 u_left;
    uniform float u_leftAlpha;
    uniform vec4 u_right;
    uniform float u_rightAlpha;
    uniform vec3 u_rightColor;

    float sdCapsule(vec2 p, vec2 c, vec2 hs) {
      float r = min(hs.x, hs.y);
      vec2 q = abs(p - c) - max(hs - vec2(r), vec2(0.0));
      return length(max(q, 0.0)) + min(max(q.x, q.y), 0.0) - r;
    }

    vec2 sminBlend(float a, float b, float k) {
      if (k <= 0.001) {
        return a < b ? vec2(a, 0.0) : vec2(b, 1.0);
      }
      float h = clamp(0.5 + 0.5 * (b - a) / k, 0.0, 1.0);
      float d = mix(b, a, h) - k * h * (1.0 - h);
      return vec2(d, 1.0 - h);
    }

    void main() {
      vec2 p = vec2(gl_FragCoord.x, u_res.y - gl_FragCoord.y) / u_dpr;
      float aa = 1.0 / u_dpr;

      float dCap = sdCapsule(p, u_cap.xy, u_cap.zw);

      // 左侧透明搜索融球：间距越近融合越强，完全分离（间距 > 10px）时保持绝对锐利
      float dLeft = 1e4;
      float kLeft = 0.0;
      if (u_leftAlpha > 0.005 && u_left.z > 1.0) {
        dLeft = sdCapsule(p, u_left.xy, u_left.zw);
        float gapL = (u_cap.x - u_cap.z) - (u_left.x + u_left.z);
        kLeft = (1.0 - smoothstep(-4.0, 14.0, gapL)) * 18.0 * u_leftAlpha;
      }

      // 右侧 Notes 琥珀黄融球
      float dRight = 1e4;
      float kRight = 0.0;
      if (u_rightAlpha > 0.005 && u_right.z > 1.0) {
        dRight = sdCapsule(p, u_right.xy, u_right.zw);
        float gapR = (u_right.x - u_right.z) - (u_cap.x + u_cap.z);
        kRight = (1.0 - smoothstep(-4.0, 14.0, gapR)) * 18.0 * u_rightAlpha;
      }

      // 先融合左球与胶囊（同为中性玻璃色）
      vec2 mCL = sminBlend(dCap, dLeft, kLeft);
      float dNeutral = mCL.x;

      // 再融合右侧彩色球（平滑过渡颜色，绝不糊边）
      vec2 mAll = sminBlend(dNeutral, dRight, kRight);
      float d = mAll.x;
      float colorMix = mAll.y * u_rightAlpha;

      // 柔顺接触阴影（含右侧彩色球暖色焦散）
      vec2 pSh = p - vec2(0.0, 5.0);
      float dCapSh = sdCapsule(pSh, u_cap.xy, u_cap.zw);
      float dLeftSh = (u_leftAlpha > 0.005 && u_left.z > 1.0) ? sdCapsule(pSh, u_left.xy, u_left.zw) : 1e4;
      float dRightSh = (u_rightAlpha > 0.005 && u_right.z > 1.0) ? sdCapsule(pSh, u_right.xy, u_right.zw) : 1e4;
      float dSh = sminBlend(sminBlend(dCapSh, dLeftSh, kLeft).x, dRightSh, kRight).x;
      float shAlpha = (1.0 - smoothstep(-2.0, 16.0, dSh)) * (u_dark > 0.5 ? 0.52 : 0.13);
      float rightCaustic = (1.0 - smoothstep(-1.0, 15.0, dRightSh)) * u_rightAlpha * (u_dark > 0.5 ? 0.24 : 0.30);

      vec3 shadowRgb = mix(vec3(0.05, 0.08, 0.14), u_rightColor, clamp(rightCaustic * 2.2, 0.0, 0.72));
      float totalShA = clamp(shAlpha + rightCaustic * 0.45, 0.0, 0.65);

      // 表面填充色（中性玻璃 vs Notes 琥珀黄）
      vec3 neutralRgb = u_dark > 0.5 ? vec3(0.18, 0.18, 0.20) : vec3(0.985, 0.988, 0.995);
      float neutralA = u_dark > 0.5 ? 0.88 : 0.90;
      float rightA = 0.95;

      vec3 fillRgb = mix(neutralRgb, u_rightColor, smoothstep(0.15, 0.85, colorMix));
      float fillA = mix(neutralA, rightA, smoothstep(0.15, 0.85, colorMix));

      // COUI 玻璃顶部/边缘轮廓高光（1.2px 内描边 + 顶部柔反射）
      float bodyMask = 1.0 - smoothstep(-aa, aa, d);
      float edgeBand = smoothstep(-2.4, -0.5, d) * (1.0 - smoothstep(-0.5, 0.5, d));
      float topLight = clamp(1.0 - (p.y - (u_cap.y - u_cap.w)) / max(u_cap.w * 2.0, 1.0), 0.0, 1.0);
      vec3 glowRgb = vec3(1.0);
      float edgeStrength = u_dark > 0.5 ? 0.22 : 0.75;
      fillRgb = mix(fillRgb, glowRgb, edgeBand * edgeStrength * (0.45 + 0.55 * topLight));
      fillRgb += glowRgb * (0.045 * topLight * (1.0 - u_dark * 0.4));

      // 合成阴影 + 主体
      vec4 outSh = vec4(shadowRgb * totalShA, totalShA);
      vec4 outBody = vec4(fillRgb * fillA * bodyMask, fillA * bodyMask);
      vec4 finalC = outBody + outSh * (1.0 - outBody.a);
      gl_FragColor = finalC;
    }
  `;

  function createMetaballCanvas(hostEl) {
    const canvas = document.createElement("canvas");
    canvas.className = "cnb-sdf-canvas";
    canvas.setAttribute("aria-hidden", "true");
    hostEl.insertBefore(canvas, hostEl.firstChild);

    const gl = canvas.getContext("webgl", { alpha: true, antialias: true, premultipliedAlpha: true });
    if (!gl) {
      return createMetaball2DFallback(canvas);
    }

    function compile(type, src) {
      const sh = gl.createShader(type);
      gl.shaderSource(sh, src);
      gl.compileShader(sh);
      return sh;
    }

    const prog = gl.createProgram();
    gl.attachShader(prog, compile(gl.VERTEX_SHADER, METABALL_VS));
    gl.attachShader(prog, compile(gl.FRAGMENT_SHADER, METABALL_FS));
    gl.linkProgram(prog);
    gl.useProgram(prog);

    const buf = gl.createBuffer();
    gl.bindBuffer(gl.ARRAY_BUFFER, buf);
    gl.bufferData(gl.ARRAY_BUFFER, new Float32Array([-1, -1, 1, -1, -1, 1, 1, 1]), gl.STATIC_DRAW);
    const aPos = gl.getAttribLocation(prog, "a_pos");
    gl.enableVertexAttribArray(aPos);
    gl.vertexAttribPointer(aPos, 2, gl.FLOAT, false, 0, 0);

    const u = {
      res: gl.getUniformLocation(prog, "u_res"),
      dpr: gl.getUniformLocation(prog, "u_dpr"),
      dark: gl.getUniformLocation(prog, "u_dark"),
      cap: gl.getUniformLocation(prog, "u_cap"),
      left: gl.getUniformLocation(prog, "u_left"),
      leftAlpha: gl.getUniformLocation(prog, "u_leftAlpha"),
      right: gl.getUniformLocation(prog, "u_right"),
      rightAlpha: gl.getUniformLocation(prog, "u_rightAlpha"),
      rightColor: gl.getUniformLocation(prog, "u_rightColor"),
    };

    return {
      draw(w, h, state) {
        const dpr = Math.min(window.devicePixelRatio || 1, 2.5);
        const pw = Math.max(1, Math.round(w * dpr));
        const ph = Math.max(1, Math.round(h * dpr));
        if (canvas.width !== pw || canvas.height !== ph) {
          canvas.width = pw;
          canvas.height = ph;
        }
        gl.viewport(0, 0, pw, ph);
        gl.clearColor(0, 0, 0, 0);
        gl.clear(gl.COLOR_BUFFER_BIT);
        gl.useProgram(prog);

        const dark = document.documentElement.dataset.theme === "night" ? 1.0 : 0.0;
        const fabRgb255 = getRightFabRgb();
        const notesRgb = [fabRgb255[0] / 255, fabRgb255[1] / 255, fabRgb255[2] / 255];

        gl.uniform2f(u.res, pw, ph);
        gl.uniform1f(u.dpr, dpr);
        gl.uniform1f(u.dark, dark);
        gl.uniform4f(u.cap, state.cap.cx, state.cap.cy, state.cap.hw, state.cap.hh);
        gl.uniform4f(u.left, state.left.cx, state.left.cy, state.left.hw, state.left.hh);
        gl.uniform1f(u.leftAlpha, state.left.alpha);
        gl.uniform4f(u.right, state.right.cx, state.right.cy, state.right.hw, state.right.hh);
        gl.uniform1f(u.rightAlpha, state.right.alpha);
        gl.uniform3f(u.rightColor, notesRgb[0], notesRgb[1], notesRgb[2]);

        gl.drawArrays(gl.TRIANGLE_STRIP, 0, 4);
      },
    };
  }

  function createMetaball2DFallback(canvas) {
    const ctx = canvas.getContext("2d");
    return {
      draw(w, h, state) {
        const dpr = Math.min(window.devicePixelRatio || 1, 2);
        const pw = Math.max(1, Math.round(w * dpr));
        const ph = Math.max(1, Math.round(h * dpr));
        if (canvas.width !== pw || canvas.height !== ph) {
          canvas.width = pw;
          canvas.height = ph;
        }
        ctx.setTransform(dpr, 0, 0, dpr, 0, 0);
        ctx.clearRect(0, 0, w, h);
        const dark = document.documentElement.dataset.theme === "night";
        const drawPill = (b, fill) => {
          if (b.alpha <= 0.01 || b.hw <= 1) return;
          ctx.save();
          ctx.globalAlpha = b.alpha;
          ctx.fillStyle = fill;
          ctx.beginPath();
          ctx.roundRect(b.cx - b.hw, b.cy - b.hh, b.hw * 2, b.hh * 2, Math.min(b.hw, b.hh));
          ctx.fill();
          ctx.restore();
        };
        const neutral = dark ? "rgba(44,44,48,0.9)" : "rgba(255,255,255,0.92)";
        const fabRgb255 = getRightFabRgb();
        drawPill(state.left, neutral);
        drawPill(state.cap, neutral);
        drawPill(state.right, `rgb(${fabRgb255[0]}, ${fabRgb255[1]}, ${fabRgb255[2]})`);
      },
    };
  }

  /* ==================== 9. CouiNavigationBar（WebGL SDF 融球 + CouiFabExpansion + 跟手拉扯） ==================== */
  function createCouiNavBar(rootEl, opts = {}) {
    if (!rootEl) return null;
    const capsule = rootEl.querySelector(".cnb-capsule-ui");
    const tabs = Array.from(rootEl.querySelectorAll(".cnb-tab"));
    const leftFab = rootEl.querySelector(".cnb-fab-left-ui");
    const rightFab = rootEl.querySelector(".cnb-fab-right-ui");
    const { onSelect = null, onLeftClick = null, onRightClick = null } = opts;

    // 清理旧版 goo-layer（如存在），插入高精度 WebGL SDF Canvas
    const oldGoo = rootEl.querySelector(".cnb-goo-layer");
    if (oldGoo) oldGoo.remove();
    const sdfRenderer = createMetaballCanvas(rootEl);

    // 按住/拖拽跨项时浮现的柔光跟手胶囊
    const dragPill = document.createElement("span");
    dragPill.className = "cnb-drag-pill";
    dragPill.setAttribute("aria-hidden", "true");
    capsule.insertBefore(dragPill, capsule.firstChild);

    const FAB_R = 25; // 50px 圆形 FAB
    const FAB_GAP = 10; // 与胶囊之间 10px 间距
    const CAP_H = 52;

    let selected = 0;
    let pending = null;
    let draggingCapsule = false;
    let pointerId = null;

    // 几何与弹簧状态
    let wideMode = false;
    let capW = 204;
    let leftShow = true;
    let rightShow = true;

    const geom = {
      capW: 204,
      capTx: 0, capTy: 0, capSx: 1, capSy: 1,
      leftExp: 1, // 1 = 展开, 0 = 融入胶囊内部
      leftScale: 1,
      leftTx: 0, leftTy: 0, leftSx: 1, leftSy: 1,
      rightExp: 1,
      rightScale: 1,
      rightTx: 0, rightTy: 0, rightSx: 1, rightSy: 1,
    };

    function measureWidths() {
      const w = rootEl.clientWidth || 340;
      const fabSlot = FAB_R * 2 + FAB_GAP;
      const baseCap = Math.max(176, Math.min(264, w - fabSlot * 2 - 8));
      const wideCap = Math.max(baseCap, Math.min(368, w - 16));
      return { w, h: rootEl.clientHeight || 82, baseCap, wideCap };
    }

    function computeOverlapAlpha(fabCx, fabHw, capCx, capHw) {
      const inter = Math.max(0, Math.min(fabCx + fabHw, capCx + capHw) - Math.max(fabCx - fabHw, capCx - capHw));
      const ratio = fabHw > 0 ? inter / (fabHw * 2) : 1;
      return ratio > 0.5 ? Math.max(0, 1 - (ratio - 0.5) / 0.5) : 1;
    }

    function renderAll() {
      const { w, h, baseCap } = measureWidths();
      const cy = h / 2;
      const capCx = w / 2 + geom.capTx;
      const capCy = cy + geom.capTy;
      const capHw = (geom.capW * geom.capSx) / 2;
      const capHh = (CAP_H * geom.capSy) / 2;

      // 左侧 FAB 展开位置 vs 融入胶囊左端位置（严格对齐 couiFabHiddenTranslation）
      const leftShownCx = w / 2 - baseCap / 2 - FAB_GAP - FAB_R;
      const leftHiddenCx = capCx - capHw + FAB_R * 0.55;
      const leftCx = leftHiddenCx + (leftShownCx - leftHiddenCx) * geom.leftExp + geom.leftTx;
      const leftCy = cy + geom.leftTy;
      const leftHw = FAB_R * geom.leftScale * geom.leftSx;
      const leftHh = FAB_R * geom.leftScale * geom.leftSy;
      const leftAlpha = leftShow || geom.leftExp > 0.04
        ? computeOverlapAlpha(leftCx, leftHw, capCx, capHw)
        : 0;

      // 右侧 FAB 展开位置 vs 融入胶囊右端位置
      const rightShownCx = w / 2 + baseCap / 2 + FAB_GAP + FAB_R;
      const rightHiddenCx = capCx + capHw - FAB_R * 0.55;
      const rightCx = rightHiddenCx + (rightShownCx - rightHiddenCx) * geom.rightExp + geom.rightTx;
      const rightCy = cy + geom.rightTy;
      const rightHw = FAB_R * geom.rightScale * geom.rightSx;
      const rightHh = FAB_R * geom.rightScale * geom.rightSy;
      const rightAlpha = rightShow || geom.rightExp > 0.04
        ? computeOverlapAlpha(rightCx, rightHw, capCx, capHw)
        : 0;

      // 1. 像素级绘制 WebGL SDF 三主体融球 + 玻璃高光 + 接触阴影
      sdfRenderer.draw(w, h, {
        cap: { cx: capCx, cy: capCy, hw: capHw, hh: capHh },
        left: { cx: leftCx, cy: leftCy, hw: leftHw, hh: leftHh, alpha: leftAlpha },
        right: { cx: rightCx, cy: rightCy, hw: rightHw, hh: rightHh, alpha: rightAlpha },
      });

      // 2. 精确同步前景交互层位置与透明度（完全无背景/无阴影，杜绝重影）
      capsule.style.width = `${geom.capW.toFixed(1)}px`;
      capsule.style.transform = `translate3d(${(capCx - w / 2).toFixed(2)}px, ${(capCy - cy).toFixed(2)}px, 0) scale(${geom.capSx.toFixed(4)}, ${geom.capSy.toFixed(4)})`;

      if (leftFab) {
        leftFab.style.left = `${leftCx.toFixed(2)}px`;
        leftFab.style.top = `${leftCy.toFixed(2)}px`;
        leftFab.style.transform = `translate3d(-50%, -50%, 0) scale(${(geom.leftScale * geom.leftSx).toFixed(4)}, ${(geom.leftScale * geom.leftSy).toFixed(4)})`;
        leftFab.style.opacity = leftAlpha.toFixed(3);
        leftFab.style.pointerEvents = leftShow && leftAlpha > 0.5 ? "auto" : "none";
      }

      if (rightFab) {
        rightFab.style.left = `${rightCx.toFixed(2)}px`;
        rightFab.style.top = `${rightCy.toFixed(2)}px`;
        rightFab.style.transform = `translate3d(-50%, -50%, 0) scale(${(geom.rightScale * geom.rightSx).toFixed(4)}, ${(geom.rightScale * geom.rightSy).toFixed(4)})`;
        rightFab.style.opacity = rightAlpha.toFixed(3);
        rightFab.style.pointerEvents = rightShow && rightAlpha > 0.5 ? "auto" : "none";
      }
    }

    const capWSp = new CouiSpring(capW, 0.2, (v) => { geom.capW = v; renderAll(); });
    // CouiFabExpansion.kt: response = 0.55, bounce = 0.35 (dampingRatio = 0.65)
    const leftExpSp = new CouiSpring(1, 0.002, (v) => { geom.leftExp = v; renderAll(); });
    const leftScSp = new CouiSpring(1, 0.002, (v) => { geom.leftScale = v; renderAll(); });
    const rightExpSp = new CouiSpring(1, 0.002, (v) => { geom.rightExp = v; renderAll(); });
    const rightScSp = new CouiSpring(1, 0.002, (v) => { geom.rightScale = v; renderAll(); });

    // 跟手拉扯形变（拖动圆球靠近胶囊也能现场拉出液态融球颈部！）
    attachCouiTouch(capsule, {
      deform: true,
      stretchDistance: 16,
      deformDistance: 150,
      onTransform: (tx, ty, sx, sy) => {
        geom.capTx = tx; geom.capTy = ty; geom.capSx = sx; geom.capSy = sy;
        renderAll();
      },
    });

    if (leftFab) {
      let movedLeft = false;
      let downX = 0;
      let downY = 0;
      attachCouiTouch(leftFab, {
        deform: true,
        stretchDistance: 24,
        deformDistance: 110,
        rubberRatio: 0.34,
        onTransform: (tx, ty, sx, sy) => {
          geom.leftTx = tx; geom.leftTy = ty; geom.leftSx = sx; geom.leftSy = sy;
          renderAll();
        },
      });
      leftFab.addEventListener("pointerdown", (e) => { movedLeft = false; downX = e.clientX; downY = e.clientY; });
      leftFab.addEventListener("pointermove", (e) => { if (Math.hypot(e.clientX - downX, e.clientY - downY) > 10) movedLeft = true; });
      leftFab.addEventListener("click", () => { if (!movedLeft && onLeftClick) onLeftClick(); });
    }

    if (rightFab) {
      let movedRight = false;
      let downX = 0;
      let downY = 0;
      attachCouiTouch(rightFab, {
        deform: true,
        stretchDistance: 24,
        deformDistance: 110,
        rubberRatio: 0.34,
        onTransform: (tx, ty, sx, sy) => {
          geom.rightTx = tx; geom.rightTy = ty; geom.rightSx = sx; geom.rightSy = sy;
          renderAll();
        },
      });
      rightFab.addEventListener("pointerdown", (e) => { movedRight = false; downX = e.clientX; downY = e.clientY; });
      rightFab.addEventListener("pointermove", (e) => { if (Math.hypot(e.clientX - downX, e.clientY - downY) > 10) movedRight = true; });
      rightFab.addEventListener("click", () => { if (!movedRight && onRightClick) onRightClick(); });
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
    function setFabVisibility(showLeft, showRight, immediate = false) {
      clearTimeout(widenTimer);
      const { baseCap, wideCap } = measureWidths();
      const wantWide = !showLeft && !showRight;

      const animateFabs = (l, r) => {
        leftShow = l;
        rightShow = r;
        if (immediate) {
          leftExpSp.snapTo(l ? 1 : 0);
          leftScSp.snapTo(l ? 1 : 0.5);
          rightExpSp.snapTo(r ? 1 : 0);
          rightScSp.snapTo(r ? 1 : 0.5);
        } else {
          leftExpSp.animateTo(l ? 1 : 0, 0.55, 0.35);
          leftScSp.animateTo(l ? 1 : 0.5, 0.55, 0.35);
          rightExpSp.animateTo(r ? 1 : 0, 0.55, 0.35);
          rightScSp.animateTo(r ? 1 : 0.5, 0.55, 0.35);
        }
      };

      if (immediate) {
        wideMode = wantWide;
        capWSp.snapTo(wantWide ? wideCap : baseCap);
        animateFabs(showLeft, showRight);
        return;
      }

      if (wantWide) {
        animateFabs(false, false);
        if (!wideMode) {
          widenTimer = setTimeout(() => {
            wideMode = true;
            capWSp.animateTo(wideCap, 0.42, 0);
          }, 240);
        }
      } else {
        if (wideMode) {
          wideMode = false;
          capWSp.animateTo(baseCap, 0.26, 0);
          widenTimer = setTimeout(() => {
            animateFabs(showLeft, showRight);
          }, 160);
        } else {
          animateFabs(showLeft, showRight);
        }
      }
    }

    const syncLayout = () => {
      const { baseCap, wideCap } = measureWidths();
      capWSp.snapTo(wideMode ? wideCap : baseCap);
      renderAll();
    };

    requestAnimationFrame(syncLayout);
    global.addEventListener("resize", syncLayout);
    document.addEventListener("coui-theme-change", renderAll);

    paintSelection();
    return {
      get selected() { return selected; },
      setSelected(idx) {
        selected = Math.max(0, Math.min(tabs.length - 1, idx));
        pending = null;
        paintSelection();
      },
      setFabVisibility,
      renderAll,
    };
  }

  global.CouiWeb = {
    CouiSpring,
    createTouchMotion,
    attachCouiTouch,
    enhanceCouiSwitch,
    enhanceCouiSegmented,
    openCouiMenu,
    enhanceCouiWheel,
    enhanceDraggableSheet,
    createCouiNavBar,
  };
})(window);
