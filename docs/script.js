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

  document.querySelectorAll("[data-apply-theme]").forEach((btn) => {
    btn.addEventListener("click", () => {
      const targetTheme = btn.getAttribute("data-apply-theme");
      if (targetTheme === "light" || targetTheme === "dark") {
        setTheme(targetTheme, true);
      }
    });
  });

  /* ------------------------------------------------------------------------
     2. Menu Mobile
     ------------------------------------------------------------------------ */
  const mobileMenuBtn = document.getElementById("mobile-menu-btn");
  const mobileDrawer = document.getElementById("mobile-drawer");

  if (mobileMenuBtn && mobileDrawer) {
    mobileMenuBtn.addEventListener("click", () => {
      const expanded = mobileMenuBtn.getAttribute("aria-expanded") === "true";
      mobileMenuBtn.setAttribute("aria-expanded", String(!expanded));
      mobileDrawer.hidden = expanded;
    });

    mobileDrawer.querySelectorAll("a").forEach((link) => {
      link.addEventListener("click", () => {
        mobileMenuBtn.setAttribute("aria-expanded", "false");
        mobileDrawer.hidden = true;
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
     4. Schede Funzionalità Espandibili
     ------------------------------------------------------------------------ */
  document.querySelectorAll("[data-expandable]").forEach((card) => {
    const trigger = card.querySelector(".feature-trigger");
    const details = card.querySelector(".feature-details");
    if (!trigger || !details) return;

    trigger.addEventListener("click", () => {
      const isOpen = trigger.getAttribute("aria-expanded") === "true";
      trigger.setAttribute("aria-expanded", String(!isOpen));
      card.classList.toggle("is-open", !isOpen);
      details.hidden = isOpen;
    });
  });

  /* ------------------------------------------------------------------------
     5. Confronto Interattivo Chiaro / Scuro
     ------------------------------------------------------------------------ */
  const compareStage = document.getElementById("theme-compare");
  const compareRange = document.getElementById("compare-range");
  const comparePresets = document.querySelectorAll("[data-compare-pos]");

  function updateCompare(value) {
    const clamped = Math.max(0, Math.min(100, Number(value)));
    if (compareStage) {
      compareStage.style.setProperty("--split", `${clamped}%`);
    }
    if (compareRange && Number(compareRange.value) !== clamped) {
      compareRange.value = String(clamped);
    }
    comparePresets.forEach((btn) => {
      btn.classList.toggle("is-active", Number(btn.getAttribute("data-compare-pos")) === clamped);
    });
  }

  if (compareRange) {
    compareRange.addEventListener("input", (e) => {
      updateCompare(e.target.value);
    });
  }

  comparePresets.forEach((btn) => {
    btn.addEventListener("click", () => {
      updateCompare(btn.getAttribute("data-compare-pos"));
    });
  });

  /* ------------------------------------------------------------------------
     6. Tab Download Android / iOS
     ------------------------------------------------------------------------ */
  const platformTabs = document.querySelectorAll(".platform-tab");
  const panelAndroid = document.getElementById("panel-android");
  const panelIos = document.getElementById("panel-ios");

  function selectPlatform(platform) {
    platformTabs.forEach((tab) => {
      const active = tab.getAttribute("data-platform") === platform;
      tab.classList.toggle("is-active", active);
      tab.setAttribute("aria-selected", String(active));
    });
    if (panelAndroid) panelAndroid.hidden = platform !== "android";
    if (panelIos) panelIos.hidden = platform !== "ios";
  }

  platformTabs.forEach((tab) => {
    tab.addEventListener("click", () => {
      selectPlatform(tab.getAttribute("data-platform"));
    });
  });

  // Pre-seleziona iOS su iPhone/iPad
  if (/iPad|iPhone|iPod/.test(navigator.userAgent)) {
    selectPlatform("ios");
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
        "https://api.github.com/repos/PacostaStichh/NutriScatto/releases?per_page=10",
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
          btnEl.textContent = `Scarica ${apk.name}`;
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
          btnEl.textContent = `Scarica ${ipa.name}`;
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
})();
