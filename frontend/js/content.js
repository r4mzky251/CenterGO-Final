window.__contentReady = (function () {
  "use strict";

  var SOURCE = "content/site.json";

  function esc(value) {
    return String(value == null ? "" : value)
      .replace(/&/g, "&amp;")
      .replace(/</g, "&lt;")
      .replace(/>/g, "&gt;")
      .replace(/"/g, "&quot;");
  }

  function each(selector, fn) {
    Array.prototype.forEach.call(document.querySelectorAll(selector), fn);
  }

  function write(selector, value) {
    if (value == null) return;
    each(selector, function (el) {
      el.textContent = value;
    });
  }

  function writeHeading(selector, parts, breakBefore) {
    if (!parts) return;
    each(selector, function (el) {
      el.textContent = "";
      if (parts.lead) el.appendChild(document.createTextNode(parts.lead + " "));
      if (breakBefore) el.appendChild(document.createElement("br"));
      if (parts.accent) {
        var span = document.createElement("span");
        span.className = "text-blue";
        span.textContent = parts.accent;
        el.appendChild(span);
      }
      if (parts.tail) {
        if (!breakBefore) el.appendChild(document.createElement("br"));
        el.appendChild(document.createTextNode(parts.tail));
      }
    });
  }

  function renderPartners(partners, label) {
    if (!partners || !partners.length) return;
    if (label != null) write(".hero-partners-label", label);

    var track = document.querySelector(".partners-track");
    if (!track) return;

    function group(hidden) {
      var box = document.createElement("div");
      box.className = "partners-group";
      if (hidden) box.setAttribute("aria-hidden", "true");
      box.innerHTML = partners
        .map(function (partner) {
          return (
            '<span class="partner"><svg class="partner-icon" viewBox="0 0 20 20" aria-hidden="true">' +
            '<use href="#' + esc(partner.icon) + '"/></svg><span>' + esc(partner.name) + "</span></span>"
          );
        })
        .join("");
      return box;
    }

    track.textContent = "";
    track.appendChild(group(false));
    track.appendChild(group(true));
  }

  function renderHero(hero) {
    if (!hero) return;
    writeHeading(".hero-title", hero.title, false);
    if (hero.stat) {
      write(".hero-stat-number", hero.stat.number);
      write(".hero-stat-label", hero.stat.label);
      write(".hero-stat-muted", hero.stat.note);
    }
    write(".hero-aside .muted", hero.aside);
    renderPartners(hero.partners, hero.partnersLabel);
  }

  function renderNavServices(menu) {
    if (!menu || !menu.items) return;
    write('.nav-panel[data-panel="industries"] .nav-panel-label', menu.label);

    var panel = document.querySelector('.nav-panel[data-panel="industries"] .nav-panel-links');
    if (!panel) return;
    panel.innerHTML = menu.items
      .map(function (item) {
        return (
          '<a href="' + esc(item.href) + '" class="nav-card is-med" data-cursor="open">' +
          '<span class="nav-card-thumb ' + esc(item.tint || "is-mint") + '">' +
          '<img src="' + esc(item.image) + '" alt="" loading="lazy"></span>' +
          '<span class="nav-card-eyebrow">' + esc(item.eyebrow || "") + "</span>" +
          '<span class="nav-card-title">' + esc(item.label) + "</span></a>"
        );
      })
      .join("");
  }

  function renderServices(section) {
    if (!section) return;
    write(".services .eyebrow", section.eyebrow);

    var track = document.querySelector(".services-track");
    if (!track || !section.items) return;
    track.innerHTML = section.items
      .map(function (item) {
        var tags = (item.tags || [])
          .map(function (tag) {
            return "<span>" + esc(tag) + "</span>";
          })
          .join("");
        var photo =
          '<figure class="service-photo">' +
          (item.photo
            ? '<img src="' + esc(item.photo) + '" alt="" width="1200" height="675" loading="lazy" decoding="async">'
            : "") +
          "</figure>";
        return (
          '<article class="service-card" data-cursor="open">' +
          photo +
          '<div class="service-body">' +
          '<h3 class="service-title">' + esc(item.title) + "</h3>" +
          '<div class="service-tags">' + tags + "</div>" +
          '<p class="service-desc">' + esc(item.body) + "</p>" +
          "</div></article>"
        );
      })
      .join("");
  }

  function renderFaq(section) {
    if (!section) return;
    write(".faq-title", section.title);

    var list = document.querySelector(".faq-list");
    if (!list || !section.items) return;
    list.innerHTML = section.items
      .map(function (item) {
        return (
          '<div class="faq-item">' +
          '<button type="button" class="faq-q" aria-expanded="false">' +
          "<span>" + esc(item.q) + "</span>" +
          '<span class="faq-arrow"><svg class="icon icon-16"><use href="#i-arrow"/></svg></span>' +
          "</button>" +
          '<div class="faq-a"><p>' + esc(item.a) + "</p></div>" +
          "</div>"
        );
      })
      .join("");
  }

  function telHref(phone) {
    var digits = String(phone || "").replace(/[^0-9]/g, "");
    if (!digits) return "";
    if (digits.charAt(0) === "0") digits = digits.slice(1);
    return "tel:+63" + digits;
  }

  function renderOfficials(section) {
    if (!section) return;
    write(".officials-title", section.title);

    var grid = document.querySelector(".officials-grid");
    if (!grid || !section.items) return;
    grid.innerHTML = section.items
      .map(function (person) {
        var initials = person.initials || String(person.name || "")
          .split(/\s+/)
          .slice(0, 2)
          .map(function (word) { return word.charAt(0); })
          .join("")
          .toUpperCase();
        var phone = person.phone
          ? ' <span aria-hidden="true">&middot;</span> <a href="' + esc(telHref(person.phone)) + '">' +
            esc(person.phone) + "</a>"
          : "";
        return (
          '<article class="official-card">' +
          '<div class="official-head">' +
          '<span class="official-avatar" aria-hidden="true">' + esc(initials) + "</span>" +
          "<div>" +
          '<h3 class="official-name">' + esc(person.name) + "</h3>" +
          '<p class="official-role">' + esc(person.role) + "</p>" +
          "</div></div>" +
          '<p class="official-duty">' + esc(person.duty) + "</p>" +
          '<p class="official-hours">' + esc(person.hours) + phone + "</p>" +
          "</article>"
        );
      })
      .join("");
  }

  function apply(data) {
    if (!data) return;
    if (data.cta) {
      each(".btn:not(.btn-cta) > span:first-child", function (span) {
        if (data.cta.label) span.textContent = data.cta.label;
      });
    }
    renderHero(data.hero);
    renderNavServices(data.navServices);
    renderServices(data.services);
    renderFaq(data.faq);
    renderOfficials(data.officials);
  }

  return fetch(SOURCE, { cache: "no-cache" })
    .then(function (response) {
      if (!response.ok) throw new Error(SOURCE + " answered " + response.status);
      return response.json();
    })
    .then(function (data) {
      apply(data);
      return data;
    })
    .catch(function (error) {
      console.warn("Site content unavailable, keeping the markup as written:", error);
    });
})();
