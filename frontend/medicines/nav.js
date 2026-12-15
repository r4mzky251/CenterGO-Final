(function () {
  var body = document.body;
  var menuBtn = document.getElementById("menu-btn");
  var triggers = Array.prototype.slice.call(document.querySelectorAll(".nav-trigger"));
  if (!menuBtn || !triggers.length) return;

  var openPanel = null;
  var closeTimer = null;
  var hideTimer = null;

  var closeMobileMenu = function () {
    if (!body.classList.contains("nav-open")) return;
    body.classList.remove("nav-open");
    menuBtn.setAttribute("aria-expanded", "false");
    menuBtn.setAttribute("aria-label", "Open menu");
  };

  menuBtn.addEventListener("click", function () {
    var open = body.classList.toggle("nav-open");
    menuBtn.setAttribute("aria-expanded", open ? "true" : "false");
    menuBtn.setAttribute("aria-label", open ? "Close menu" : "Open menu");

    if (!open) {
      triggers.forEach(function (trigger) {
        trigger.setAttribute("aria-expanded", "false");
        trigger.closest(".nav-item").classList.remove("is-open");
      });
    }
  });

  triggers.forEach(function (trigger) {
    trigger.addEventListener("click", function (event) {
      if (window.innerWidth > 991) {
        event.preventDefault();
        return;
      }
      var item = trigger.closest(".nav-item");
      var willOpen = !item.classList.contains("is-open");

      triggers.forEach(function (other) {
        other.closest(".nav-item").classList.remove("is-open");
        other.setAttribute("aria-expanded", "false");
      });

      item.classList.toggle("is-open", willOpen);
      trigger.setAttribute("aria-expanded", willOpen ? "true" : "false");
    });
  });

  var triggerFor = function (panel) {
    return document.querySelector('[data-menu="' + panel.getAttribute("data-panel") + '"]');
  };

  var hidePanel = function (instant) {
    if (!openPanel) return;
    var panel = openPanel;
    openPanel = null;
    clearTimeout(hideTimer);
    panel.style.height = "0px";
    panel.setAttribute("aria-hidden", "true");
    var trigger = triggerFor(panel);
    if (trigger) trigger.setAttribute("aria-expanded", "false");
    hideTimer = setTimeout(function () {
      panel.style.display = "none";
    }, instant ? 0 : 320);
  };

  var showPanel = function (panel) {
    if (openPanel === panel) return;
    if (openPanel) hidePanel(true);
    clearTimeout(closeTimer);

    panel.style.display = "flex";
    panel.style.height = "auto";
    var height = panel.offsetHeight;
    panel.style.height = "0px";
    panel.setAttribute("aria-hidden", "false");
    var trigger = triggerFor(panel);
    if (trigger) trigger.setAttribute("aria-expanded", "true");
    openPanel = panel;

    requestAnimationFrame(function () {
      requestAnimationFrame(function () {
        if (openPanel === panel) panel.style.height = height + "px";
      });
    });
  };

  var scheduleHide = function () {
    clearTimeout(closeTimer);
    closeTimer = setTimeout(function () {
      hidePanel(false);
    }, 100);
  };

  triggers.forEach(function (trigger) {
    var name = trigger.getAttribute("data-menu");
    var panel = document.querySelector('.nav-panel[data-panel="' + name + '"]');
    if (!panel) return;

    trigger.addEventListener("mouseenter", function () {
      if (window.innerWidth > 991) showPanel(panel);
    });
    trigger.addEventListener("mouseleave", function () {
      if (window.innerWidth > 991) scheduleHide();
    });
    trigger.addEventListener("focus", function () {
      if (window.innerWidth > 991) showPanel(panel);
    });
    trigger.addEventListener("blur", function () {
      if (window.innerWidth > 991) scheduleHide();
    });
    panel.addEventListener("mouseenter", function () {
      clearTimeout(closeTimer);
    });
    panel.addEventListener("mouseleave", function () {
      if (window.innerWidth > 991) scheduleHide();
    });
  });

  document.addEventListener("keydown", function (event) {
    if (event.key !== "Escape") return;
    closeMobileMenu();
    hidePanel(true);
  });

  window.addEventListener("resize", function () {
    if (window.innerWidth <= 991) hidePanel(true);
  });
})();
