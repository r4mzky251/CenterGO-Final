(function () {
  "use strict";

  var contentReady = window.__contentReady;
  if (contentReady && typeof contentReady.then === "function") {
    contentReady.then(boot, boot);
  } else {
    boot();
  }

  function boot() {

  var reducedMotion = window.matchMedia("(prefers-reduced-motion: reduce)").matches;

  if (window.gsap && window.ScrollTrigger) {
    gsap.registerPlugin(ScrollTrigger);
  }

  if ("scrollRestoration" in history) history.scrollRestoration = "manual";

  var lenis = null;
  if (window.Lenis && !reducedMotion) {
    lenis = new Lenis({
      duration: 1.2,
      smoothWheel: true,
      smoothTouch: false,
      wheelMultiplier: 1,
      touchMultiplier: 1.5,
      infinite: false
    });
    lenis.on("scroll", ScrollTrigger.update);
    gsap.ticker.add(function (time) {
      lenis.raf(time * 1000);
    });
    gsap.ticker.lagSmoothing(0);
    ScrollTrigger.addEventListener("refresh", function () {
      lenis.resize();
    });
    window.lenis = lenis;
  }

  function goTo(hash) {
    if (!hash || hash === "#") return;
    if (hash === "#top") {
      if (lenis) lenis.scrollTo(0, { duration: 1.1 });
      else window.scrollTo({ top: 0, behavior: "smooth" });
      return;
    }
    var target = document.querySelector(hash);
    if (!target) return;
    var st = ScrollTrigger.getAll().find(function (t) {
      return t.trigger === target;
    });
    var y = st ? st.start : target.getBoundingClientRect().top + window.scrollY;
    if (lenis) lenis.scrollTo(y, { duration: 1.1 });
    else window.scrollTo({ top: y, behavior: "smooth" });
  }

  document.addEventListener("click", function (e) {
    var link = e.target.closest('a[href^="#"]');
    if (!link) return;
    var hash = link.getAttribute("href");
    if (!hash || hash === "#") return;
    e.preventDefault();
    closeMobileMenu();
    goTo(hash);
  });

  var body = document.body;
  var navbar = document.getElementById("navbar");
  var menuBtn = document.getElementById("menu-btn");
  var navTriggers = Array.prototype.slice.call(document.querySelectorAll(".nav-trigger"));

  function closeMobileMenu() {
    if (!body.classList.contains("nav-open")) return;
    body.classList.remove("nav-open");
    menuBtn.setAttribute("aria-expanded", "false");
    menuBtn.setAttribute("aria-label", "Open menu");
    if (lenis) lenis.start();
  }

  menuBtn.addEventListener("click", function () {
    var open = body.classList.toggle("nav-open");
    menuBtn.setAttribute("aria-expanded", open ? "true" : "false");
    menuBtn.setAttribute("aria-label", open ? "Close menu" : "Open menu");
    if (lenis) {
      if (open) lenis.stop();
      else lenis.start();
    }
    if (!open) {
      navTriggers.forEach(function (t) {
        t.setAttribute("aria-expanded", "false");
        t.closest(".nav-item").classList.remove("is-open");
      });
    }
  });

  navTriggers.forEach(function (trigger) {
    trigger.addEventListener("click", function (e) {
      if (window.innerWidth > 991) {
        e.preventDefault();
        return;
      }
      var item = trigger.closest(".nav-item");
      var willOpen = !item.classList.contains("is-open");
      navTriggers.forEach(function (other) {
        other.closest(".nav-item").classList.remove("is-open");
        other.setAttribute("aria-expanded", "false");
      });
      item.classList.toggle("is-open", willOpen);
      trigger.setAttribute("aria-expanded", willOpen ? "true" : "false");
    });
  });

  document.addEventListener("keydown", function (e) {
    if (e.key === "Escape") closeMobileMenu();
  });

  function initDropdown(trigger, panel) {
    var closeTimeout = null;
    var tween = null;
    var isOpen = false;

    gsap.set(panel, { display: "none", height: 0, overflow: "hidden" });

    function openPanel() {
      clearTimeout(closeTimeout);
      if (isOpen) return;
      isOpen = true;
      gsap.set(panel, { display: "flex", height: "auto" });
      var targetHeight = panel.offsetHeight;
      gsap.set(panel, { height: 0 });
      if (tween) tween.kill();
      tween = gsap.to(panel, {
        height: targetHeight,
        duration: 0.4,
        ease: "power3.out"
      });
      trigger.setAttribute("aria-expanded", "true");
    }

    function closePanel() {
      clearTimeout(closeTimeout);
      closeTimeout = setTimeout(function () {
        if (!isOpen) return;
        isOpen = false;
        if (tween) tween.kill();
        tween = gsap.to(panel, {
          height: 0,
          duration: 0.3,
          ease: "power3.inOut",
          onComplete: function () {
            gsap.set(panel, { display: "none" });
          }
        });
        trigger.setAttribute("aria-expanded", "false");
      }, 100);
    }

    function keepOpen() {
      clearTimeout(closeTimeout);
    }

    trigger.addEventListener("mouseenter", openPanel);
    trigger.addEventListener("mouseleave", closePanel);
    trigger.addEventListener("focus", openPanel);
    trigger.addEventListener("blur", closePanel);
    panel.addEventListener("mouseenter", keepOpen);
    panel.addEventListener("mouseleave", closePanel);

    return function cleanup() {
      trigger.removeEventListener("mouseenter", openPanel);
      trigger.removeEventListener("mouseleave", closePanel);
      trigger.removeEventListener("focus", openPanel);
      trigger.removeEventListener("blur", closePanel);
      panel.removeEventListener("mouseenter", keepOpen);
      panel.removeEventListener("mouseleave", closePanel);
      if (tween) tween.kill();
      gsap.set(panel, { clearProps: "display,height,overflow" });
    };
  }

  var mm = gsap.matchMedia();

  mm.add("(min-width: 992px)", function () {
    var cleanups = [];
    navTriggers.forEach(function (trigger) {
      var name = trigger.getAttribute("data-menu");
      var panel = document.querySelector('.nav-panel[data-panel="' + name + '"]');
      if (panel) cleanups.push(initDropdown(trigger, panel));
    });
    return function () {
      cleanups.forEach(function (fn) {
        fn();
      });
    };
  });

  (function initCursor() {
    if (window.innerWidth < 992) return;
    if (!window.matchMedia("(hover: hover) and (pointer: fine)").matches) return;

    var wrapper = document.querySelector(".cursor-wrapper");
    var cursor = document.querySelector(".cursor");
    var label = document.querySelector(".cursor-label");
    var labelText = document.querySelector(".cursor-label-text");
    if (!wrapper || !cursor || !label) return;

    body.classList.add("custom-cursor");
    var xTo = gsap.quickTo(cursor, "x", { duration: 0.35, ease: "power3" });
    var yTo = gsap.quickTo(cursor, "y", { duration: 0.35, ease: "power3" });

    function move(e) {
      xTo(e.clientX - window.innerWidth / 2);
      yTo(e.clientY - window.innerHeight / 2);
    }
    window.addEventListener("mousemove", move);

    function enter(e) {
      var el = e.target.closest("[data-cursor]");
      if (!el) return;
      var mode = el.getAttribute("data-cursor");
      labelText.textContent = mode === "read" ? "Read full case study" : "Open";
      cursor.classList.add("is-label");
    }
    function leave(e) {
      var el = e.target.closest("[data-cursor]");
      if (!el) return;
      var to = e.relatedTarget && e.relatedTarget.closest && e.relatedTarget.closest("[data-cursor]");
      if (!to) cursor.classList.remove("is-label");
    }
    document.addEventListener("mouseover", enter);
    document.addEventListener("mouseout", leave);

    document.addEventListener("mouseleave", function () {
      gsap.to(wrapper, { opacity: 0, duration: 0.25 });
    });
    document.addEventListener("mouseenter", function () {
      gsap.to(wrapper, { opacity: 1, duration: 0.25 });
    });
  })();

  (function initFaq() {
    var items = Array.prototype.slice.call(document.querySelectorAll(".faq-item"));

    function close(item) {
      var answer = item.querySelector(".faq-a");
      var button = item.querySelector(".faq-q");
      item.classList.remove("is-open");
      button.setAttribute("aria-expanded", "false");
      gsap.to(answer, { height: 0, opacity: 0, duration: 0.35, ease: "power2.inOut" });
    }

    function open(item) {
      var answer = item.querySelector(".faq-a");
      var button = item.querySelector(".faq-q");
      item.classList.add("is-open");
      button.setAttribute("aria-expanded", "true");
      gsap.set(answer, { height: "auto" });
      var h = answer.offsetHeight;
      gsap.fromTo(
        answer,
        { height: 0, opacity: 0 },
        { height: h, opacity: 1, duration: 0.4, ease: "power3.out", clearProps: "height" }
      );
    }

    items.forEach(function (item) {
      var button = item.querySelector(".faq-q");
      button.addEventListener("click", function () {
        var isOpen = item.classList.contains("is-open");
        items.forEach(function (other) {
          if (other !== item) close(other);
        });
        if (isOpen) close(item);
        else open(item);
      });
    });

    window.addEventListener("resize", function () {
      items.forEach(function (item) {
        if (item.classList.contains("is-open")) {
          gsap.set(item.querySelector(".faq-a"), { height: "auto" });
        }
      });
    });
  })();

  (function initVideos() {

    Array.prototype.slice.call(document.querySelectorAll("video")).forEach(function (v) {
      v.muted = true;
      v.setAttribute("muted", "");
      v.loop = true;
      var p = v.play();
      if (p && p.catch) p.catch(function () {});
    });
  })();

  mm.add("(min-width: 992px)", function () {

    var heroSection = document.querySelector(".hero");
    var heroVideo = document.querySelector(".hero-video-wrap");
    var heroSlot = document.querySelector(".hero-video-slot");
    var heroBox = document.querySelector(".hero-wrapper");
    var heroOverlay = document.querySelector(".hero-video-overlay");

    if (heroSection && heroVideo && heroSlot && heroBox && heroOverlay) {
      var textElements = gsap.utils.toArray(
        ".hero-title, .hero-stat, .hero-aside p, .hero-partners, .hero-partners-label"
      );

      gsap.set(heroVideo, {
        position: "absolute",
        zIndex: -1,
        margin: 0,
        willChange: "top, left, width, height"
      });

      var metrics = function () {
        var s = heroSlot.getBoundingClientRect();
        var c = heroBox.getBoundingClientRect();
        var ox = c.left + heroBox.clientLeft;
        var oy = c.top + heroBox.clientTop;
        return {
          from: {
            left: s.left - ox,
            top: s.top - oy,
            width: s.width,
            height: s.height
          },
          to: { left: 0, top: 0, width: heroBox.clientWidth, height: heroBox.clientHeight }
        };
      };

      var heroTl = gsap.timeline({
        scrollTrigger: {
          trigger: heroSection,
          start: "top top",
          end: function () {
            return "+=" + window.innerHeight * 1.1;
          },
          pin: true,
          scrub: 1,
          anticipatePin: 1,
          invalidateOnRefresh: true,
          onRefreshInit: function () {
            gsap.set(heroVideo, { clearProps: "top,left,width,height" });
          }
        }
      });

      heroTl
        .fromTo(
          heroVideo,
          {
            left: function () { return metrics().from.left; },
            top: function () { return metrics().from.top; },
            width: function () { return metrics().from.width; },
            height: function () { return metrics().from.height; }
          },
          {
            left: function () { return metrics().to.left; },
            top: function () { return metrics().to.top; },
            width: function () { return metrics().to.width; },
            height: function () { return metrics().to.height; },
            ease: "none"
          }
        )
        .to(heroOverlay, { opacity: 0.75, ease: "none" }, 0)
        .to(textElements, { color: "#ffffff", ease: "none" }, 0.1);
    }

    var easeCss = (function () {

      var x1 = 0.4134, y1 = 0.0849, x2 = 0.5516, y2 = 0.9786;
      var cx = 3 * x1, bx = 3 * (x2 - x1) - cx, ax = 1 - cx - bx;
      var cy = 3 * y1, by = 3 * (y2 - y1) - cy, ay = 1 - cy - by;
      function sampleX(t) { return ((ax * t + bx) * t + cx) * t; }
      function sampleY(t) { return ((ay * t + by) * t + cy) * t; }
      function slopeX(t) { return (3 * ax * t + 2 * bx) * t + cx; }
      return function (p) {
        if (p <= 0) return 0;
        if (p >= 1) return 1;
        var t = p;
        for (var i = 0; i < 6; i++) {
          var x = sampleX(t) - p;
          if (Math.abs(x) < 1e-5) break;
          var d = slopeX(t);
          if (Math.abs(d) < 1e-6) break;
          t -= x / d;
        }
        t = Math.min(1, Math.max(0, t));
        return sampleY(t);
      };
    })();

    var caseCards = gsap.utils.toArray(".case-card");
    var caseTargets = caseCards.map(function () { return 0.9; });
    var caseCurrent = caseCards.map(function () { return 0.9; });
    var caseActive = null;

    var syncCaseMode = function () {
      var wide = window.innerWidth >= 992 && !reducedMotion;
      if (wide === caseActive) return;
      caseActive = wide;
      caseCards.forEach(function (card) {
        var media = card.querySelector(".case-media");
        if (media) media.style.transform = wide ? "scale(0.9)" : "";
      });
      if (wide) caseCurrent = caseCards.map(function () { return 0.9; });
    };

    syncCaseMode();

    var paintCaseCards = function () {
      syncCaseMode();
      if (!caseActive) return;

      var start = window.innerHeight * 0.7;

      for (var i = 0; i < caseCards.length; i++) {
        var media = caseCards[i].querySelector(".case-media");
        if (!media) continue;

        var p = (start - caseCards[i].getBoundingClientRect().top) / start;
        p = Math.max(0, Math.min(1, p));
        caseTargets[i] = 0.9 + 0.1 * easeCss(p);

        var diff = caseTargets[i] - caseCurrent[i];
        if (Math.abs(diff) < 0.0004) {
          if (diff !== 0) {
            caseCurrent[i] = caseTargets[i];
            media.style.transform = "scale(" + caseCurrent[i].toFixed(4) + ")";
          }
          continue;
        }

        caseCurrent[i] += diff * 0.2;
        media.style.transform = "scale(" + caseCurrent[i].toFixed(4) + ")";
      }
    };

    gsap.ticker.add(paintCaseCards);

    var brandItems = gsap.utils.toArray(".brand-item");
    var brandBgs = gsap.utils.toArray(".brand-bg");
    var brandInfos = gsap.utils.toArray(".brand-info");
    var brandsSection = document.querySelector(".brands");
    var brandsList = document.querySelector(".brands-list");
    var brandsWrap = document.querySelector(".brands-list-wrap");

    if (brandItems.length && brandsSection && brandsList && brandsWrap) {
      var itemHeight = 100;
      var currentContent = -1;

      var setBrandContent = function (index) {
        if (index === currentContent) return;
        currentContent = index;
        var bgCount = brandBgs.length || 1;
        brandBgs.forEach(function (bg, i) {
          bg.classList.toggle("is-active", i === index % bgCount);
        });
        brandInfos.forEach(function (info, i) {
          info.classList.toggle("is-active", i === index);
        });
      };

      var renderList = function (progress) {
        var virtualIndex = progress * (brandItems.length - 1);
        var y = brandsWrap.clientHeight / 2 - (virtualIndex * itemHeight + itemHeight / 2);
        gsap.set(brandsList, { y: y });

        brandItems.forEach(function (item, i) {
          var distance = Math.abs(i - virtualIndex);
          var opacity = 0.05;
          if (distance < 0.5) opacity = 1;
          else if (distance < 1.5) opacity = 0.5;
          else if (distance < 2.5) opacity = 0.25;
          else if (distance < 3.5) opacity = 0.1;
          gsap.set(item, { opacity: opacity });
        });

        var closestIndex = Math.round(virtualIndex);
        if (Math.abs(virtualIndex - closestIndex) < 0.15) {
          setBrandContent(closestIndex);
        }
      };

      setBrandContent(0);
      renderList(0);

      ScrollTrigger.create({
        trigger: brandsSection,
        start: "top top",
        end: "+=" + (brandItems.length - 1) * 200,
        pin: true,
        scrub: 0.1,
        snap: 1 / (brandItems.length - 1),
        invalidateOnRefresh: true,
        onUpdate: function (self) {
          renderList(self.progress);
        },
        onRefresh: function (self) {
          renderList(self.progress);
        }
      });
    }

    var servicesSection = document.querySelector(".services");
    var servicesTrack = document.querySelector(".services-track");

    if (servicesSection && servicesTrack) {
      var START_X = -30;
      gsap.set(servicesTrack, { x: START_X });

      var getEndX = function () {
        var viewportLeft = servicesTrack.parentElement.getBoundingClientRect().left;
        var left0 = viewportLeft + START_X;
        var distance = servicesTrack.scrollWidth - window.innerWidth + left0 * 2;
        return START_X - distance;
      };

      var servicesTween = gsap.fromTo(
        servicesTrack,
        { x: START_X },
        { x: getEndX, ease: "none" }
      );

      ScrollTrigger.create({
        trigger: servicesSection,
        start: "top top",
        end: function () {
          return "+=" + servicesTrack.scrollWidth;
        },
        pin: true,
        animation: servicesTween,
        scrub: 1,
        invalidateOnRefresh: true
      });
    }

    window.addEventListener("resize", function () {
      ScrollTrigger.refresh();
    });
  });

  (function initWave() {
    var root = document.getElementById("roveiaWaveBg");
    if (!root) return;

    var CONFIG = {
      baseHeight: 200,
      baseHeightMobile: 250,
      color: "#218aff",
      refWidth: 1440,
      points: 8,
      layers: [
        { wave: 400, opacity: 0.6, speed: 0.5, blurMul: 1.2, seed: 11 },
        { wave: 300, opacity: 0.75, speed: 0.6, blurMul: 1.0, seed: 29 },
        { wave: 150, amp: 80, opacity: 1.0, speed: 0.7, blurMul: 0.8, seed: 53 }
      ]
    };

    var reduce = window.matchMedia("(prefers-reduced-motion:reduce)").matches;
    var W = CONFIG.refWidth;
    var MARGIN = W * 0.18;
    var TAU = Math.PI * 2;
    var xs = [];
    for (var i = 0; i <= CONFIG.points; i++) {
      xs.push(-MARGIN + i * ((W + 2 * MARGIN) / CONFIG.points));
    }

    function makeRng(seed) {
      var s = seed >>> 0;
      return function () {
        s = (s * 1664525 + 1013904223) >>> 0;
        return s / 4294967296;
      };
    }

    var SVGNS = "http://www.w3.org/2000/svg";
    var layers = CONFIG.layers.map(function (cfg, idx) {
      var rnd = makeRng(cfg.seed || (idx + 1) * 7919);
      var pts = xs.map(function () {
        return {
          p1: rnd() * TAU,
          p2: rnd() * TAU,
          f1: 0.8 + rnd() * 0.4,
          f2: 0.8 + rnd() * 0.4
        };
      });

      var div = document.createElement("div");
      div.className = "rwb-layer";
      div.style.setProperty("--m", cfg.blurMul);
      div.style.opacity = cfg.opacity;

      var svg = document.createElementNS(SVGNS, "svg");
      svg.setAttribute("preserveAspectRatio", "none");
      var gradId = "rwbGrad" + idx;
      svg.innerHTML =
        '<defs><linearGradient id="' + gradId + '" gradientUnits="userSpaceOnUse" x1="0" y1="0" x2="0" y2="0">' +
        '<stop offset="0" stop-color="' + CONFIG.color + '" stop-opacity="0.5"/>' +
        '<stop offset="1" stop-color="' + CONFIG.color + '" stop-opacity="0"/>' +
        "</linearGradient></defs>" +
        '<path fill="url(#' + gradId + ')"></path>';
      div.appendChild(svg);
      root.appendChild(div);

      return {
        cfg: cfg,
        pts: pts,
        div: div,
        svg: svg,
        grad: svg.querySelector("linearGradient"),
        path: svg.querySelector("path"),
        totalH: 0,
        mean: 0,
        amp: 0
      };
    });

    function layout() {
      var base = window.innerWidth <= 600 ? CONFIG.baseHeightMobile : CONFIG.baseHeight;
      layers.forEach(function (L) {
        var total = base + L.cfg.wave;
        L.totalH = total;
        L.mean = L.cfg.wave * 0.5;
        L.amp = L.cfg.amp != null ? L.cfg.amp : L.cfg.wave * 0.45;
        L.div.style.height = total + "px";
        L.svg.setAttribute("viewBox", "0 0 " + W + " " + total);
        L.grad.setAttribute("y2", total);
      });
    }

    function buildPath(ys, totalH) {
      var d = "M " + xs[0].toFixed(1) + " " + ys[0].toFixed(1);
      for (var i = 0; i < xs.length - 1; i++) {
        var x0 = xs[i - 1] != null ? xs[i - 1] : xs[i];
        var y0 = ys[i - 1] != null ? ys[i - 1] : ys[i];
        var x1 = xs[i];
        var y1 = ys[i];
        var x2 = xs[i + 1];
        var y2 = ys[i + 1];
        var x3 = xs[i + 2] != null ? xs[i + 2] : x2;
        var y3 = ys[i + 2] != null ? ys[i + 2] : y2;
        var c1x = x1 + (x2 - x0) / 6;
        var c1y = y1 + (y2 - y0) / 6;
        var c2x = x2 - (x3 - x1) / 6;
        var c2y = y2 - (y3 - y1) / 6;
        d += " C " + c1x.toFixed(1) + " " + c1y.toFixed(1) + " " + c2x.toFixed(1) + " " + c2y.toFixed(1) + " " + x2.toFixed(1) + " " + y2.toFixed(1);
      }
      d += " L " + xs[xs.length - 1].toFixed(1) + " " + totalH + " L " + xs[0].toFixed(1) + " " + totalH + " Z";
      return d;
    }

    function frame(t) {
      layers.forEach(function (L) {
        var sp = L.cfg.speed;
        var ys = L.pts.map(function (pt) {
          var a = Math.sin(t * sp * pt.f1 + pt.p1);
          var b = Math.sin(t * sp * 1.62 * pt.f2 + pt.p2);
          return L.mean + L.amp * (0.62 * a + 0.38 * b);
        });
        L.path.setAttribute("d", buildPath(ys, L.totalH));
      });
    }

    layout();
    window.addEventListener("resize", layout);

    if (reduce) {
      frame(0);
      return;
    }

    var running = false;
    var raf = 0;
    function loop(now) {
      frame(now / 1000);
      raf = requestAnimationFrame(loop);
    }
    function start() {
      if (!running) {
        running = true;
        raf = requestAnimationFrame(loop);
      }
    }
    function stop() {
      running = false;
      cancelAnimationFrame(raf);
    }

    if ("IntersectionObserver" in window) {
      new IntersectionObserver(
        function (entries) {
          var e = entries[0];
          if (e.isIntersecting) start();
          else stop();
        },
        { threshold: 0 }
      ).observe(root);
    } else {
      start();
    }
    document.addEventListener("visibilitychange", function () {
      if (document.hidden) stop();
      else start();
    });
  })();

  if (!reducedMotion) {
    gsap.utils.toArray(".industry-row").forEach(function (row, i) {
      gsap.from(row.querySelectorAll(".industry-num, .industry-title"), {
        y: 48,
        opacity: 0,
        duration: 0.9,
        delay: i * 0.06,
        ease: "power3.out",
        clearProps: "transform",
        scrollTrigger: { trigger: ".industry-list", start: "top 82%", once: true }
      });
    });

    gsap.utils.toArray(".faq-item").forEach(function (item, i) {
      gsap.from(item, {
        y: 24,
        opacity: 0,
        duration: 0.7,
        delay: i * 0.05,
        ease: "power3.out",
        scrollTrigger: { trigger: ".faq-list", start: "top 84%", once: true }
      });
    });

    gsap.from(".cta-inner > *", {
      y: 28,
      opacity: 0,
      duration: 0.8,
      stagger: 0.08,
      ease: "power3.out",
      scrollTrigger: { trigger: ".site-footer", start: "top 60%", once: true }
    });
  }

  (function () {
    var marquee = document.querySelector(".hero-partners .partners-marquee");
    var track = document.querySelector(".hero-partners .partners-track");
    var group = document.querySelector(".hero-partners .partners-group");
    if (!marquee || !track || !group) return;

    var PX_PER_SECOND = 65;

    function pace() {
      var width = group.getBoundingClientRect().width;
      var view = marquee.getBoundingClientRect().width;
      if (!width) return;
      // Repeat the list enough times to cover the strip plus one full pass,
      // otherwise the loop ends short and shows an empty gap.
      var need = Math.max(2, Math.ceil((view + width) / width));
      while (track.children.length < need) {
        var copy = group.cloneNode(true);
        copy.setAttribute("aria-hidden", "true");
        track.appendChild(copy);
      }
      track.style.setProperty("--partner-shift", width.toFixed(2) + "px");
      track.style.animationDuration = (width / PX_PER_SECOND).toFixed(2) + "s";
    }

    pace();
    window.addEventListener("resize", pace);
    if (document.fonts && document.fonts.ready) {
      document.fonts.ready.then(pace);
    }
  })();

  if (!reducedMotion) {
    gsap.from(".navbar", { y: -18, opacity: 0, duration: 0.7, ease: "power3.out", delay: 0.1 });
    gsap.from(".hero-title", { y: 28, opacity: 0, duration: 0.9, ease: "power3.out", delay: 0.15 });
    gsap.from(".hero-video-wrap", { opacity: 0, duration: 0.8, ease: "power2.out", delay: 0.35 });
    gsap.from(".hero-stat, .hero-aside > *, .hero-partners", {
      y: 18,
      opacity: 0,
      duration: 0.7,
      stagger: 0.07,
      ease: "power3.out",
      delay: 0.4
    });
  }

  ScrollTrigger.refresh();

  if (document.fonts && document.fonts.ready) {
    document.fonts.ready.then(function () {
      ScrollTrigger.refresh();
    });
  }
  window.addEventListener("load", function () {
    ScrollTrigger.refresh();
    setTimeout(function () {
      ScrollTrigger.refresh();
    }, 500);
  });

  var careGrid = document.getElementById("careGrid");
  var careStatus = document.getElementById("careStatus");

  function careWhen(iso) {
    var when = new Date(iso + "T00:00:00");
    return isNaN(when.getTime())
      ? iso
      : when.toLocaleDateString("en-GB", { day: "numeric", month: "short", year: "numeric" });
  }

  function careMetric(item) {
    var metric = item.metrics && item.metrics[0];
    if (!metric || !metric.value) return null;

    var line = document.createElement("p");
    line.className = "care-card-metric";
    var value = document.createElement("b");
    value.textContent = metric.value;
    var label = document.createElement("span");
    label.textContent = metric.label;
    line.append(value, label);
    return line;
  }

  function careCard(item) {
    var card = document.createElement("article");
    card.className = item.pinned ? "care-card is-featured" : "care-card";

    var top = document.createElement("div");
    top.className = "care-card-top";

    var time = document.createElement("time");
    time.className = "care-date";
    time.dateTime = item.date;
    time.textContent = careWhen(item.date);
    top.append(time);

    if (item.pinned) {
      var flag = document.createElement("span");
      flag.className = "care-flag";
      flag.textContent = "Featured";
      top.append(flag);
    }

    var title = document.createElement("h3");
    title.className = "care-card-title";
    title.textContent = item.title;

    card.append(top, title);

    if (item.excerpt) {
      var excerpt = document.createElement("p");
      excerpt.className = "care-card-excerpt";
      excerpt.textContent = item.excerpt;
      card.append(excerpt);
    }

    var metric = careMetric(item);
    if (metric) card.append(metric);
    return card;
  }

  function careSay(message) {
    if (careStatus) careStatus.textContent = message;
  }

  var CARE_POLL_MS = 5000;
  var careSignature = "";
  var careDrawn = false;
  var careBusy = false;
  var careTimer = null;

  function careStamp(count, featured) {
    careSay(count + (count === 1 ? " announcement" : " announcements")
      + " · " + featured + " featured · updated "
      + new Date().toLocaleTimeString("en-GB", { hour: "2-digit", minute: "2-digit" }));
  }

  function careDraw(health) {
    var fragment = document.createDocumentFragment();
    health.forEach(function (item) {
      fragment.append(careCard(item));
    });
    careGrid.replaceChildren(fragment);

    if (!careDrawn && !reducedMotion) {
      gsap.from(gsap.utils.toArray(careGrid.children), {
        y: 24,
        opacity: 0,
        duration: 0.7,
        stagger: 0.06,
        ease: "power3.out",
        scrollTrigger: { trigger: careGrid, start: "top 85%", once: true }
      });
    }
    careDrawn = true;
    ScrollTrigger.refresh();
  }

  function careLoad() {
    if (careBusy) return;
    careBusy = true;

    fetch("/api/announcements?sort=pinned", { headers: { Accept: "application/json" } })
      .then(function (response) {
        if (!response.ok) throw new Error(response.status + " " + response.statusText);
        return response.json();
      })
      .then(function (feed) {
        var health = (Array.isArray(feed) ? feed : []).filter(function (item) {
          return item && item.category === "Health";
        });
        var signature = JSON.stringify(health.map(function (item) {
          var metric = item.metrics && item.metrics[0];
          return [item.id, item.title, item.date, item.excerpt, item.pinned,
            metric ? metric.value : "", metric ? metric.label : ""];
        }));

        careGrid.setAttribute("aria-busy", "false");

        if (!health.length) {
          if (signature !== careSignature) {
            careGrid.replaceChildren();
            careSignature = signature;
          }
          careSay("No announcements are published yet.");
          return;
        }

        if (signature !== careSignature) {
          careDraw(health);
          careSignature = signature;
        }

        careStamp(health.length, health.filter(function (item) {
          return item.pinned;
        }).length);
      })
      .catch(function (error) {

        careGrid.setAttribute("aria-busy", "false");
        careSay("The bulletin feed is unavailable right now. Check back shortly.");
        console.warn("Care programme bulletin unavailable:", error.message,
          "— expected JSON at /api/announcements.");
      })
      .then(function () {
        careBusy = false;
      });
  }

  if (careGrid) {
    var careStart = function () {
      if (careTimer === null) careTimer = setInterval(careLoad, CARE_POLL_MS);
    };
    var careStop = function () {
      if (careTimer !== null) clearInterval(careTimer);
      careTimer = null;
    };

    careLoad();
    careStart();

    document.addEventListener("visibilitychange", function () {
      if (document.hidden) careStop();
      else {
        careLoad();
        careStart();
      }
    });
  }
  }
})();
