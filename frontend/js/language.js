(function () {
  "use strict";

  var STORAGE_KEY = "centerGoLanguage";
  var SCROLL_KEY = "centerGoScrollY";
  var FILIPINO = Object.assign({},
    window.CENTER_GO_FILIPINO || {},
    window.CENTER_GO_FILIPINO_ADMIN || {});
  var buttons = document.querySelectorAll(".lang-btn");
  var current = readLanguage();
  var SKIP_TAGS = { SCRIPT: true, STYLE: true, NOSCRIPT: true, SVG: true };
  var ATTRS = ["alt", "aria-label", "title", "placeholder"];
  var MONTHS = {
    Jan: "Ene", Feb: "Peb", Mar: "Mar", Apr: "Abr", May: "May", Jun: "Hun",
    Jul: "Hul", Aug: "Ago", Sep: "Set", Sept: "Set", Oct: "Okt", Nov: "Nob", Dec: "Dis",
    January: "Enero", February: "Pebrero", March: "Marso", April: "Abril",
    May: "Mayo", June: "Hunyo", July: "Hulyo", August: "Agosto",
    September: "Setyembre", October: "Oktubre", November: "Nobyembre",
    December: "Disyembre"
  };

  function readLanguage() {
    try {
      return localStorage.getItem(STORAGE_KEY) === "fil" ? "fil" : "en";
    } catch (error) {
      return "en";
    }
  }

  function remember(language) {
    try {
      localStorage.setItem(STORAGE_KEY, language);
    } catch (error) {
      // A private window can refuse storage; the reload still carries the choice.
    }
  }

  // Dates arrive already formatted in English by the page scripts. The month
  // can come first ("Dec 05, 2026") or last ("5 Dec 2026").
  function translateDate(text) {
    var match = text.match(/^(\d{1,2}) ([A-Z][a-z]+) (\d{4})(, \d{1,2}:\d{2} (?:AM|PM))?$/);
    if (match && MONTHS[match[2]]) {
      return String(Number(match[1])) + " " + MONTHS[match[2]] + " " + match[3] + (match[4] || "");
    }

    match = text.match(/^([A-Z][a-z]+) (\d{1,2}), (\d{4})(, \d{1,2}:\d{2} (?:AM|PM))?$/);
    if (match && MONTHS[match[1]]) {
      return MONTHS[match[1]] + " " + String(Number(match[2])) + ", " + match[3] + (match[4] || "");
    }

    return null;
  }

  // Sentences the page builds from live data (counts, station names) are
  // translated by shape, so a new number or station still reads in Filipino.
  function translatePattern(text) {
    var match;

    match = text.match(/^Showing (\d+) of (\d+) medicines? \u00b7 all 25 stations added up$/);
    if (match) {
      return "Ipinapakita ang " + match[1] + " sa " + match[2] + " gamot \u00b7 kabuuan ng lahat ng 25 istasyon";
    }

    match = text.match(/^Showing (\d+) of (\d+) medicines? \u00b7 (.+) only$/);
    if (match) {
      return "Ipinapakita ang " + match[1] + " sa " + match[2] + " gamot \u00b7 " + match[3] + " lamang";
    }

    match = text.match(/^Showing (\d+) of (\d+) medicines? on (.+)\u2019s shelf$/);
    if (match) {
      return "Ipinapakita ang " + match[1] + " sa " + match[2] + " gamot sa estante ng " + match[3];
    }

    if (text === "Every line is on this shelf") return "Nasa estanteng ito ang lahat ng gamot";

    match = text.match(/^(\d+) lines? not on this shelf$/);
    if (match) return match[1] + " gamot ang wala sa estanteng ito";

    if (text === "This station holds every line, and none of them are out of stock.") {
      return "Hawak ng istasyong ito ang lahat ng gamot, at walang ubos na stock.";
    }

    if (text === "Out of stock at every station") return "Ubos na ang stock sa lahat ng istasyon";

    match = text.match(/^\+(\d+) more$/);
    if (match) return "+" + match[1] + " pa";

    match = text.match(
      /^(.+) is one of the eight central barangays\. Its own shelf holds (\d+) of (\d+) medicines \u2014 ([\d,]+) units today\. Out-of-stock lines are hidden from the table\.$/
    );
    if (match) {
      return (
        "Ang " + match[1] + " ay isa sa walong sentrong barangay. May " +
        match[2] + " sa " + match[3] + " gamot sa sariling estante nito \u2014 " + match[4] +
        " yunit ngayon. Nakatago sa talahanayan ang mga gamot na ubos ang stock."
      );
    }

    match = text.match(
      /^(.+) health station holds (\d+) of (\d+) medicines \u2014 ([\d,]+) units today\. The lines it does not hold are listed below with the stations that do\. Out-of-stock lines are hidden from the table\.$/
    );
    if (match) {
      return (
        "Ang istasyong pangkalusugan ng " + match[1] + " ay may " + match[2] + " sa " + match[3] +
        " gamot \u2014 " + match[4] +
        " yunit ngayon. Nakalista sa ibaba ang mga gamot na wala rito kasama ang mga istasyong mayroon. Nakatago sa talahanayan ang mga ubos ang stock."
      );
    }

    match = text.match(/^Notices for (.+) plus announcements shared by all 25 stations\.$/);
    if (match) {
      return "Mga paunawa para sa " + match[1] + " at mga anunsyong para sa lahat ng 25 istasyon.";
    }

    match = text.match(
      /^(.+) health station holds (\d+) of (\d+) medicines in the catalog \u2014 ([\d,]+) units today\. The lines it does not hold are left off this page\. The bulletin below shows this station's posts and station-wide notices\.$/
    );
    if (match) {
      return (
        "Ang istasyong pangkalusugan ng " + match[1] + " ay may " + match[2] + " sa " + match[3] +
        " gamot sa katalogo \u2014 " + match[4] +
        " yunit ngayon. Hindi na isinama rito ang mga gamot na wala sa istasyong ito. Ipinapakita sa ibaba ang sariling anunsyo nito at ang mga paunawang pambayan."
      );
    }

    if (text === "Only this station\u2019s shelf is listed. It is one of the eight central barangays.") {
      return "Estante lamang ng istasyong ito ang nakalista. Isa ito sa walong sentrong barangay.";
    }

    if (text === "Only this station\u2019s shelf is listed. It is a rural barangay station; central stations hold the larger lines.") {
      return "Estante lamang ng istasyong ito ang nakalista. Istasyon ito sa kanayunan; mas maraming gamot ang hawak ng mga sentrong istasyon.";
    }

    match = text.match(/^(.+) medicines \u00b7 ([\d,]+) units$/);
    if (match) return match[1] + " gamot \u00b7 " + match[2] + " yunit";

    match = text.match(/^(Poblacion \u00b7 )?(?:(.+) \u00b7 )?(Urban|Rural)( \u00b7 (\d+) puroks?)?$/);
    if (match) {
      var prefix = (match[1] || "") + (match[2] ? match[2] + " \u00b7 " : "");
      var area = match[3] === "Urban" ? "Urbano" : "Kanayunan";
      var suffix = match[5] ? " \u00b7 " + match[5] + " purok" : "";
      return prefix + area + suffix;
    }

    match = text.match(/^Satellite map of (.+), Daet(, where the health station sits)?$/);
    if (match) {
      return "Mapa mula sa satelayt ng " + match[1] + ", Daet" +
        (match[2] ? ", kung saan nakatayo ang istasyong pangkalusugan" : "");
    }

    match = text.match(/^(MED-\d+) \u00b7 (.+)$/);
    if (match) return match[1] + " \u00b7 " + translate(match[2]);

    match = text.match(/^Choose a Barangay \u2014 Center GO$/);
    if (match) return "Pumili ng Barangay \u2014 Center GO";

    match = text.match(/^(.+) Health Station \u2014 Center GO$/);
    if (match) {
      var station = match[1];
      if (!/^Barangay\b/.test(station)) station = "Barangay " + station;
      return "Istasyong Pangkalusugan ng " + station + " \u2014 Center GO";
    }

    match = text.match(/^(.+) at a glance\.$/);
    if (match) return match[1] + " sa isang tingin.";

    return null;
  }

  function translate(text) {
    if (current !== "fil" || !text) return text;

    var map = FILIPINO[text];
    if (map) return map;

    // The bulletin stamp changes every five seconds.
    var stamp = text.match(/^(\d+) announcements? \u00b7 (\d+) featured \u00b7 updated (\d{2}:\d{2})$/);
    if (stamp) {
      return stamp[1] + " anunsyo \u00b7 " + stamp[2] + " tampok \u00b7 nabago " + stamp[3];
    }

    // The console adds its own patterns for counts, rows and backend replies.
    // They run first so admin-only rows are not caught by the public rules.
    var extra = window.CENTER_GO_ADMIN_PATTERNS || [];
    for (var e = 0; e < extra.length; e++) {
      var admin = extra[e](text);
      if (admin) return admin;
    }

    var patterned = translatePattern(text);
    if (patterned) return patterned;

    var puroks = text.replace(/\bpuroks\b/g, "purok");
    if (puroks !== text) return puroks;

    return translateDate(text) || text;
  }

  function translateNode(node) {
    var raw = node.nodeValue;
    if (!raw || !raw.trim()) return;
    var lead = raw.match(/^\s*/)[0];
    var tail = raw.match(/\s*$/)[0];
    var key = raw.trim().replace(/\s+/g, " ");
    var next = translate(key);
    if (next !== key) node.nodeValue = lead + next + tail;
  }

  function translateAttributes(element) {
    for (var i = 0; i < ATTRS.length; i++) {
      var attr = ATTRS[i];
      if (!element.hasAttribute(attr)) continue;
      var value = element.getAttribute(attr);
      var next = translate(value);
      if (next !== value) element.setAttribute(attr, next);
    }
  }

  function translateTree(root) {
    if (current !== "fil" || !root) return;
    if (root.nodeType === Node.TEXT_NODE) {
      var parent = root.parentElement;
      if (parent && !SKIP_TAGS[parent.tagName] && !parent.closest(".lang-toggle")) {
        translateNode(root);
      }
      return;
    }
    if (root.nodeType !== Node.ELEMENT_NODE && root.nodeType !== Node.DOCUMENT_FRAGMENT_NODE) return;

    if (root.nodeType === Node.ELEMENT_NODE) translateAttributes(root);

    var walker = document.createTreeWalker(root, NodeFilter.SHOW_TEXT, null);
    var node = walker.nextNode();
    while (node) {
      var element = node.parentElement;
      if (element && !SKIP_TAGS[element.tagName] && !element.closest(".lang-toggle")) {
        translateNode(node);
      }
      node = walker.nextNode();
    }

    if (root.querySelectorAll) {
      var tagged = root.querySelectorAll("[alt], [aria-label], [title], [placeholder]");
      for (var i = 0; i < tagged.length; i++) translateAttributes(tagged[i]);
    }
  }

  // The station scripts set document.title after the first paint, so the title
  // is translated again whenever it changes.
  function translateTitle() {
    if (current !== "fil") return;
    var before = document.title;
    var after = translate(before);
    if (after !== before) document.title = after;
  }

  function watch() {
    var observer = new MutationObserver(function (mutations) {
      for (var m = 0; m < mutations.length; m++) {
        var mutation = mutations[m];

        if (mutation.type === "characterData") {
          translateTree(mutation.target);
          continue;
        }

        if (mutation.type === "attributes") {
          translateAttributes(mutation.target);
          continue;
        }

        var added = mutation.addedNodes;
        for (var n = 0; n < added.length; n++) {
          translateTree(added[n]);
        }
      }
    });

    observer.observe(document.body, {
      childList: true,
      subtree: true,
      characterData: true,
      attributes: true,
      attributeFilter: ATTRS
    });

    var title = document.querySelector("title");
    if (title) {
      new MutationObserver(translateTitle).observe(title, {
        childList: true,
        characterData: true,
        subtree: true
      });
    }
  }

  function paint(language) {
    current = language === "fil" ? "fil" : "en";
    document.documentElement.lang = current;

    for (var i = 0; i < buttons.length; i++) {
      var active = buttons[i].getAttribute("data-lang") === current;
      buttons[i].classList.toggle("is-active", active);
      buttons[i].setAttribute("aria-pressed", active ? "true" : "false");
    }

    if (current === "fil") {
      translateTree(document.body);
      translateTitle();
      var meta = [
        ['meta[name="description"]', "content"],
        ['meta[property="og:title"]', "content"]
      ];
      for (var m = 0; m < meta.length; m++) {
        var tag = document.querySelector(meta[m][0]);
        if (tag) {
          tag.setAttribute(meta[m][1], translate(tag.getAttribute(meta[m][1]) || ""));
        }
      }
      watch();
    }
  }

  for (var i = 0; i < buttons.length; i++) {
    buttons[i].addEventListener("click", function () {
      var language = this.getAttribute("data-lang");
      if (language === current) return;
      remember(language);
      try {
        sessionStorage.setItem(SCROLL_KEY, String(window.scrollY));
      } catch (error) {
        // No session storage is fine; the page just starts at the top.
      }
      window.location.reload();
    });
  }

  paint(current);

  try {
    var savedScroll = Number(sessionStorage.getItem(SCROLL_KEY));
    if (!isNaN(savedScroll)) {
      sessionStorage.removeItem(SCROLL_KEY);
      window.addEventListener("load", function () {
        window.scrollTo(0, savedScroll);
      });
    }
  } catch (error) {
    // Ignore storage failures.
  }
})();
