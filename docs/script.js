(() => {
  "use strict";

  const prefersReducedMotion = window.matchMedia("(prefers-reduced-motion: reduce)").matches;

  /* ------------------------------------------------------------------------
     1. Gestione tema Chiaro / Scuro
     ------------------------------------------------------------------------ */
  const html = document.documentElement;
  const themeToggle = document.getElementById("theme-toggle");

  function setTheme(theme, persist = true) {
    html.setAttribute("data-theme", theme);
    if (persist) {
      try {
        localStorage.setItem("nutriscatto-theme", theme);
      } catch (_) {}
    }
    if (themeToggle) {
      const label = theme === "dark" ? "Passa al tema chiaro" : "Passa al tema scuro";
      themeToggle.setAttribute("aria-label", label);
      themeToggle.setAttribute("title", label);
    }
  }

  setTheme(html.getAttribute("data-theme") || "light", false);

  if (themeToggle) {
    themeToggle.addEventListener("click", () => {
      const next = html.getAttribute("data-theme") === "dark" ? "light" : "dark";
      setTheme(next, true);
    });
  }

  /* ------------------------------------------------------------------------
     1b. Scroll preciso in cima pagina cliccando sul logo (#top)
     ------------------------------------------------------------------------ */
  document.querySelectorAll('a[href="#top"]').forEach((link) => {
    link.addEventListener("click", (event) => {
      event.preventDefault();
      window.scrollTo({
        top: 0,
        behavior: prefersReducedMotion ? "auto" : "smooth"
      });
      if (window.location.hash === "#top") {
        history.replaceState(null, "", window.location.pathname + window.location.search);
      }
    });
  });

  /* ------------------------------------------------------------------------
     2. Menu Mobile
     ------------------------------------------------------------------------ */
  const mobileMenuBtn = document.getElementById("mobile-menu-btn");
  const mobileDrawer = document.getElementById("mobile-drawer");

  if (mobileMenuBtn && mobileDrawer) {
    const setMobileMenuOpen = (open) => {
      mobileMenuBtn.setAttribute("aria-expanded", String(open));
      mobileDrawer.classList.toggle("is-open", open);
      mobileDrawer.setAttribute("aria-hidden", String(!open));
      mobileDrawer.inert = !open;
    };

    setMobileMenuOpen(false);

    mobileMenuBtn.addEventListener("click", () => {
      const expanded = mobileMenuBtn.getAttribute("aria-expanded") === "true";
      setMobileMenuOpen(!expanded);
    });

    mobileDrawer.querySelectorAll("a").forEach((link) => {
      link.addEventListener("click", () => {
        setMobileMenuOpen(false);
      });
    });
  }

  /* ------------------------------------------------------------------------
     3. Controlli Video Introduttivo
     ------------------------------------------------------------------------ */
  const video = document.getElementById("intro-video");
  const playBtn = document.getElementById("video-play-btn");
  const playLabel = document.getElementById("video-play-label");
  const muteBtn = document.getElementById("video-mute-btn");
  const muteLabel = document.getElementById("video-mute-label");

  if (video && playBtn && muteBtn) {
    const syncVideoUI = () => {
      const isPlaying = !video.paused && !video.ended;
      playBtn.setAttribute("data-playing", String(isPlaying));
      if (playLabel) playLabel.textContent = isPlaying ? "Pausa" : "Riproduci";

      const isMuted = video.muted;
      muteBtn.setAttribute("data-muted", String(isMuted));
      if (muteLabel) muteLabel.textContent = isMuted ? "Attiva audio" : "Silenzia";
    };

    video.addEventListener("play", syncVideoUI);
    video.addEventListener("pause", syncVideoUI);
    video.addEventListener("volumechange", syncVideoUI);

    playBtn.addEventListener("click", () => {
      if (video.paused) {
        video.play().catch(() => {});
      } else {
        video.pause();
      }
    });

    muteBtn.addEventListener("click", () => {
      video.muted = !video.muted;
      if (!video.muted && video.paused) {
        video.play().catch(() => {});
      }
      syncVideoUI();
    });

    if (!prefersReducedMotion) {
      video.play().catch(() => {
        syncVideoUI();
      });
    }
    syncVideoUI();
  }

  /* ------------------------------------------------------------------------
     4. Schede Funzionalità Espandibili (animazione slide fluida)
     ------------------------------------------------------------------------ */
  document.querySelectorAll("[data-expandable]").forEach((card) => {
    const trigger = card.querySelector(".feature-trigger");
    const details = card.querySelector(".feature-details");
    if (!trigger || !details) return;

    details.setAttribute("aria-hidden", "true");

    trigger.addEventListener("click", () => {
      const willOpen = trigger.getAttribute("aria-expanded") !== "true";
      trigger.setAttribute("aria-expanded", String(willOpen));
      card.classList.toggle("is-open", willOpen);
      details.setAttribute("aria-hidden", String(!willOpen));
    });
  });

  /* ------------------------------------------------------------------------
     5. Tab Download Android / iOS (sliding pill + drag stile Android)
     ------------------------------------------------------------------------ */
  const platformTabsContainer = document.getElementById("platform-tabs");
  const platformIndicator = document.getElementById("platform-tab-indicator");
  const platformTabs = Array.from(document.querySelectorAll(".platform-tab"));
  const panelAndroid = document.getElementById("panel-android");
  const panelIos = document.getElementById("panel-ios");

  let activePlatformIndex = 0;
  let suppressClickAfterDrag = false;

  function setIndicatorTransform(xPx, widthPx, scaleX = 1, scaleY = 1) {
    if (!platformIndicator) return;
    platformIndicator.style.setProperty("--indicator-x", `${xPx}px`);
    platformIndicator.style.setProperty("--indicator-w", `${widthPx}px`);
    platformIndicator.style.setProperty("--indicator-sx", String(scaleX));
    platformIndicator.style.setProperty("--indicator-sy", String(scaleY));
  }

  function updateVisualActiveTab(index) {
    platformTabs.forEach((tab, idx) => {
      tab.classList.toggle("is-visual-active", idx === index);
    });
  }

  function syncIndicatorToIndex(index, instant = false) {
    const targetTab = platformTabs[index];
    if (!targetTab || !platformTabsContainer || !platformIndicator) return;
    if (instant) {
      platformTabsContainer.classList.add("is-init");
    }
    setIndicatorTransform(targetTab.offsetLeft, targetTab.offsetWidth, 1, 1);
    if (instant) {
      // Forza reflow prima di riattivare le transizioni
      void platformIndicator.offsetWidth;
      platformTabsContainer.classList.remove("is-init");
    }
  }

  function animatePanelIn(panel, direction) {
    if (!panel || prefersReducedMotion || !direction) return;
    panel.classList.remove("is-slide-from-right", "is-slide-from-left");
    void panel.offsetWidth;
    panel.classList.add(direction > 0 ? "is-slide-from-right" : "is-slide-from-left");
  }

  function selectPlatform(platform, { animate = true } = {}) {
    const nextIndex = platformTabs.findIndex((t) => t.getAttribute("data-platform") === platform);
    if (nextIndex === -1) return;

    const direction = nextIndex - activePlatformIndex;
    activePlatformIndex = nextIndex;

    platformTabs.forEach((tab, idx) => {
      const active = idx === nextIndex;
      tab.classList.toggle("is-active", active);
      tab.setAttribute("aria-selected", String(active));
    });
    updateVisualActiveTab(nextIndex);
    syncIndicatorToIndex(nextIndex, !animate || prefersReducedMotion);

    const nextPanel = platform === "ios" ? panelIos : panelAndroid;
    const prevPanel = platform === "ios" ? panelAndroid : panelIos;

    if (prevPanel) {
      prevPanel.hidden = true;
      prevPanel.classList.remove("is-slide-from-right", "is-slide-from-left");
    }
    if (nextPanel) {
      nextPanel.hidden = false;
      if (animate && direction !== 0) {
        animatePanelIn(nextPanel, direction);
      }
    }
  }

  platformTabs.forEach((tab) => {
    tab.addEventListener("click", () => {
      if (suppressClickAfterDrag) {
        suppressClickAfterDrag = false;
        return;
      }
      selectPlatform(tab.getAttribute("data-platform"), { animate: true });
    });
  });

  // Drag / scrubbing orizzontale sulla capsula attiva (come FrostedPillBottomBar Android)
  if (platformTabsContainer && platformIndicator && platformTabs.length >= 2) {
    let pointerId = null;
    let startX = 0;
    let baseOffset = 0;
    let slotWidth = 0;
    let minOffset = 0;
    let maxOffset = 0;
    let isDragging = false;
    let hoveredIndex = activePlatformIndex;

    platformTabsContainer.addEventListener("pointerdown", (event) => {
      if (event.button !== 0 && event.pointerType === "mouse") return;
      const activeTab = platformTabs[activePlatformIndex];
      if (!activeTab) return;

      const containerRect = platformTabsContainer.getBoundingClientRect();
      const relX = event.clientX - containerRect.left;
      const onActiveTab =
        relX >= activeTab.offsetLeft && relX <= activeTab.offsetLeft + activeTab.offsetWidth;
      if (!onActiveTab) return;

      pointerId = event.pointerId;
      startX = event.clientX;
      baseOffset = activeTab.offsetLeft;
      slotWidth = activeTab.offsetWidth;
      minOffset = platformTabs[0].offsetLeft;
      maxOffset = platformTabs[platformTabs.length - 1].offsetLeft;
      hoveredIndex = activePlatformIndex;
      isDragging = false;
    });

    platformTabsContainer.addEventListener("pointermove", (event) => {
      if (pointerId === null || event.pointerId !== pointerId) return;
      const deltaX = event.clientX - startX;

      if (!isDragging) {
        if (Math.abs(deltaX) < 6) return;
        isDragging = true;
        platformTabsContainer.classList.add("is-dragging");
        try {
          platformTabsContainer.setPointerCapture(pointerId);
        } catch (_) {}
      }

      const rawOffset = baseOffset + deltaX;
      const clampedOffset = Math.min(maxOffset, Math.max(minOffset, rawOffset));

      setIndicatorTransform(clampedOffset, slotWidth, 1.02, 1.04);

      const centerOffset = clampedOffset + slotWidth / 2;
      let nextHover = activePlatformIndex;
      platformTabs.forEach((tab, idx) => {
        if (centerOffset >= tab.offsetLeft && centerOffset <= tab.offsetLeft + tab.offsetWidth) {
          nextHover = idx;
        }
      });
      if (rawOffset <= minOffset) nextHover = 0;
      if (rawOffset >= maxOffset) nextHover = platformTabs.length - 1;

      if (nextHover !== hoveredIndex) {
        hoveredIndex = nextHover;
        updateVisualActiveTab(hoveredIndex);
      }
    });

    const finishDrag = (event, cancelled) => {
      if (pointerId === null || event.pointerId !== pointerId) return;
      const wasDragging = isDragging;
      const targetIdx = !cancelled && wasDragging ? hoveredIndex : activePlatformIndex;

      pointerId = null;
      isDragging = false;
      platformTabsContainer.classList.remove("is-dragging");

      if (wasDragging) {
        suppressClickAfterDrag = true;
        window.setTimeout(() => {
          suppressClickAfterDrag = false;
        }, 60);
        const targetPlatform = platformTabs[targetIdx].getAttribute("data-platform");
        if (targetIdx !== activePlatformIndex) {
          selectPlatform(targetPlatform, { animate: true });
        } else {
          updateVisualActiveTab(activePlatformIndex);
          syncIndicatorToIndex(activePlatformIndex, false);
        }
      }
    };

    platformTabsContainer.addEventListener("pointerup", (event) => finishDrag(event, false));
    platformTabsContainer.addEventListener("pointercancel", (event) => finishDrag(event, true));

    window.addEventListener("resize", () => {
      syncIndicatorToIndex(activePlatformIndex, true);
    });
  }

  // Pre-seleziona iOS su iPhone/iPad (o Android di default) e posiziona la capsula
  const initialPlatform = /iPad|iPhone|iPod/.test(navigator.userAgent) ? "ios" : "android";
  selectPlatform(initialPlatform, { animate: false });
  if (document.fonts && document.fonts.ready) {
    document.fonts.ready.then(() => {
      syncIndicatorToIndex(activePlatformIndex, true);
    });
  }

  /* ------------------------------------------------------------------------
     7. Aggiornamento dinamico ultime release GitHub (APK + IPA)
     ------------------------------------------------------------------------ */
  function formatBytes(bytes) {
    if (!bytes || typeof bytes !== "number") return "";
    return `${(bytes / (1024 * 1024)).toFixed(1).replace(".", ",")} MB`;
  }

  function formatDateIT(isoDate) {
    if (!isoDate) return "";
    try {
      return new Intl.DateTimeFormat("it-IT", {
        day: "numeric",
        month: "long",
        year: "numeric"
      }).format(new Date(isoDate));
    } catch (_) {
      return "";
    }
  }

  async function hydrateReleases() {
    try {
      const res = await fetch(
        "https://api.github.com/repos/PacostaStich/NutriScatto/releases?per_page=10",
        { headers: { Accept: "application/vnd.github+json" } }
      );
      if (!res.ok) return;
      const releases = await res.json();
      if (!Array.isArray(releases) || releases.length === 0) return;

      const latestRelease = releases.find((r) => !r.draft && !r.prerelease) || releases[0];
      const heroVersionPill = document.getElementById("hero-version-pill");
      if (heroVersionPill && latestRelease && latestRelease.tag_name) {
        heroVersionPill.textContent = latestRelease.tag_name;
      }

      // Ultimo APK Android
      const androidRelease = releases.find(
        (r) => !r.draft && Array.isArray(r.assets) && r.assets.some((a) => a.name.endsWith(".apk"))
      );
      if (androidRelease) {
        const apk = androidRelease.assets.find((a) => a.name.endsWith(".apk"));
        const verEl = document.getElementById("android-version");
        const metaEl = document.getElementById("android-meta");
        const btnEl = document.getElementById("android-download-btn");

        if (verEl) verEl.textContent = androidRelease.tag_name;
        if (metaEl && apk) {
          const parts = [formatBytes(apk.size), formatDateIT(androidRelease.published_at)].filter(Boolean);
          metaEl.textContent = `APK firmato · ${parts.join(" · ")}`;
        }
        if (btnEl && apk) {
          btnEl.href = apk.browser_download_url;
          btnEl.textContent = "Scarica APK per Android";
          btnEl.setAttribute("aria-label", `Scarica ${apk.name}`);
        }
      }

      // Ultimo IPA iOS (presente nelle release v0.x)
      const iosRelease = releases.find(
        (r) => !r.draft && Array.isArray(r.assets) && r.assets.some((a) => a.name.endsWith(".ipa"))
      );
      if (iosRelease) {
        const ipa = iosRelease.assets.find((a) => a.name.endsWith(".ipa"));
        const verEl = document.getElementById("ios-version");
        const metaEl = document.getElementById("ios-meta");
        const btnEl = document.getElementById("ios-download-btn");

        if (verEl) verEl.textContent = iosRelease.tag_name;
        if (metaEl && ipa) {
          const parts = [formatBytes(ipa.size), formatDateIT(iosRelease.published_at)].filter(Boolean);
          metaEl.textContent = `IPA sideload · ${parts.join(" · ")}`;
        }
        if (btnEl && ipa) {
          btnEl.href = ipa.browser_download_url;
          btnEl.textContent = "Scarica IPA per iOS";
          btnEl.setAttribute("aria-label", `Scarica ${ipa.name}`);
        }
      }
    } catch (_) {
      // Fallback statico già presente in HTML
    }
  }

  hydrateReleases();

  /* ------------------------------------------------------------------------
     8. Animazioni fluide allo scroll (IntersectionObserver)
     ------------------------------------------------------------------------ */
  const revealEls = document.querySelectorAll(".reveal");
  if (prefersReducedMotion || !("IntersectionObserver" in window)) {
    revealEls.forEach((el) => el.classList.add("is-visible"));
  } else {
    const observer = new IntersectionObserver(
      (entries) => {
        entries.forEach((entry) => {
          if (!entry.isIntersecting) return;
          const delay = Number(entry.target.getAttribute("data-reveal-delay") || 0);
          if (delay > 0) {
            entry.target.style.transitionDelay = `${delay}ms`;
          }
          entry.target.classList.add("is-visible");
          observer.unobserve(entry.target);
        });
      },
      { threshold: 0.12, rootMargin: "0px 0px -40px 0px" }
    );

    revealEls.forEach((el) => observer.observe(el));
  }

  /* ------------------------------------------------------------------------
     9. Sfondo animato Hero (pausa fuori viewport + parallasse mouse desktop)
     ------------------------------------------------------------------------ */
  const heroSection = document.querySelector(".hero");
  const heroBg = document.getElementById("hero-bg");

  if (heroSection && heroBg && !prefersReducedMotion) {
    let heroVisible = true;

    if ("IntersectionObserver" in window) {
      const heroObserver = new IntersectionObserver(
        (entries) => {
          const entry = entries[0];
          if (!entry) return;
          heroVisible = entry.isIntersecting;
          heroBg.classList.toggle("is-paused", !heroVisible);
        },
        { threshold: 0 }
      );
      heroObserver.observe(heroSection);
    }

    const canHoverFine = window.matchMedia("(any-hover: hover) and (any-pointer: fine)").matches;
    if (canHoverFine) {
      let targetX = 0;
      let targetY = 0;
      let currentX = 0;
      let currentY = 0;
      let rafId = 0;

      const stepParallax = () => {
        rafId = 0;
        if (!heroVisible) return;

        currentX += (targetX - currentX) * 0.08;
        currentY += (targetY - currentY) * 0.08;

        heroBg.style.setProperty("--px", currentX.toFixed(4));
        heroBg.style.setProperty("--py", currentY.toFixed(4));

        if (Math.abs(targetX - currentX) > 0.001 || Math.abs(targetY - currentY) > 0.001) {
          rafId = window.requestAnimationFrame(stepParallax);
        }
      };

      const scheduleParallax = () => {
        if (!rafId && heroVisible) {
          rafId = window.requestAnimationFrame(stepParallax);
        }
      };

      window.addEventListener(
        "pointermove",
        (event) => {
          if (!heroVisible || event.pointerType === "touch") return;
          const rect = heroSection.getBoundingClientRect();
          if (rect.width <= 0 || rect.height <= 0) return;
          const nx = ((event.clientX - rect.left) / rect.width) * 2 - 1;
          const ny = ((event.clientY - rect.top) / rect.height) * 2 - 1;
          targetX = Math.max(-1, Math.min(1, nx));
          targetY = Math.max(-1, Math.min(1, ny));
          scheduleParallax();
        },
        { passive: true }
      );

      const resetParallax = () => {
        targetX = 0;
        targetY = 0;
        scheduleParallax();
      };

      document.addEventListener("pointerleave", resetParallax);
      window.addEventListener("blur", resetParallax);
    }
  }
})();
