(function () {
  var mainEl = document.querySelector("main");
  var stationHeading = document.getElementById("stationHeading");
  var stationNameEl = document.getElementById("stationName");
  var stationTitleEl = document.getElementById("stationTitle");
  var stationBlurbEl = document.getElementById("stationBlurb");
  var stationMapEl = document.getElementById("stationMap");
  var statsEl = document.getElementById("stats");
  var listEl = document.getElementById("list");
  var searchEl = document.getElementById("search");
  var categoryEl = document.getElementById("category");
  var countEl = document.getElementById("count");
  var emptyEl = document.getElementById("empty");
  var errorEl = document.getElementById("error");
  var availabilityEl = document.getElementById("availability");
  var updatedEl = document.getElementById("updated");
  var heroHeldEl = document.getElementById("heroHeld");
  var heroUnitsEl = document.getElementById("heroUnits");
  var announcementListEl = document.getElementById("announcementList");
  var announcementEmptyEl = document.getElementById("announcementEmpty");
  var announcementNoteEl = document.getElementById("announcementNote");
  var stationSwitchEl = document.getElementById("stationSwitch");
  var switchCurrentEl = document.getElementById("switchCurrent");

  var station = null;
  var allBarangays = [];
  var medicines = [];
  var announcements = [];

  var escapeHtml = function (value) {
    return String(value === null || value === undefined ? "" : value).replace(
      /[&<>"']/g,
      function (char) {
        return { "&": "&amp;", "<": "&lt;", ">": "&gt;", '"': "&quot;", "'": "&#39;" }[char];
      }
    );
  };

  var formatNumber = function (value) {
    var number = Number(value);
    return isNaN(number) ? "\u2014" : number.toLocaleString();
  };

  var formatDate = function (iso) {
    if (!iso) return "\u2014";
    var parts = String(iso).slice(0, 10).split("-");
    if (parts.length !== 3) return iso;
    var date = new Date(Number(parts[0]), Number(parts[1]) - 1, Number(parts[2]));
    if (isNaN(date.getTime())) return iso;
    return date.toLocaleDateString("en-PH", { day: "2-digit", month: "short", year: "numeric" });
  };

  var formatWhen = function (iso) {
    if (!iso) return "\u2014";
    var date = new Date(iso);
    if (isNaN(date.getTime())) return iso;
    return date.toLocaleString("en-PH", {
      day: "2-digit",
      month: "short",
      year: "numeric",
      hour: "numeric",
      minute: "2-digit"
    });
  };

  var imageFor = function (barangay) {
    var index = allBarangays.indexOf(barangay);
    var ordinal = String(index < 0 ? 1 : index + 1);
    if (ordinal.length < 2) ordinal = "0" + ordinal;
    return "../assets/img/barangays/" + ordinal + "-" + barangay.slug + ".webp";
  };

  var statusClass = function (status) {
    if (status === "OUT_OF_STOCK") return "is-out";
    if (status === "LOW_STOCK") return "is-low";
    return "is-in";
  };

  var stateOf = function (medicine) {
    var units = Number(medicine.stock) || 0;
    var reorder = Number(medicine.reorderLevel) || 0;
    if (units === 0) return { status: "OUT_OF_STOCK", label: "Out of stock" };
    if (units <= reorder) return { status: "LOW_STOCK", label: "Low stock" };
    return { status: "IN_STOCK", label: "In stock" };
  };

  var findStation = function (value, list) {
    var wanted = String(value || "").trim().toLowerCase();
    if (!wanted) return null;
    for (var i = 0; i < list.length; i++) {
      var item = list[i];
      if (
        item.name.toLowerCase() === wanted ||
        item.slug.toLowerCase() === wanted ||
        item.code.toLowerCase() === wanted
      ) {
        return item;
      }
    }
    return null;
  };

  // Without a valid barangay in the URL, offer the 25 stations instead of
  // guessing which shelf the visitor meant.
  var renderChooser = function (list) {
    var cards = list
      .map(function (barangay, index) {
        var ordinal = String(index + 1);
        if (ordinal.length < 2) ordinal = "0" + ordinal;
        var image = "../assets/img/barangays/" + ordinal + "-" + barangay.slug + ".webp";
        return (
          '<a class="choose-card" href="?barangay=' +
          encodeURIComponent(barangay.slug) +
          '">' +
          '<img src="' + escapeHtml(image) + '" alt="Satellite map of ' + escapeHtml(barangay.name) + ', Daet" loading="lazy">' +
          "<b>" + escapeHtml(barangay.name) + "</b>" +
          "<span>" + formatNumber(barangay.available) + " medicines &middot; " + formatNumber(barangay.units) + " units</span>" +
          "</a>"
        );
      })
      .join("");

    mainEl.innerHTML =
      '<section class="choose">' +
      '<p class="kicker">Barangay health stations</p>' +
      "<h2>Pick a barangay.</h2>" +
      '<p class="lead">Each station has its own live shelf and its own health bulletin, plus notices shared by all 25 stations. Choose one of Daet&rsquo;s 25 barangays to open its page.</p>' +
      '<div class="choose-grid">' + cards + "</div>" +
      "</section>";

    document.title = "Choose a Barangay \u2014 Center GO";
  };

  var renderStats = function () {
    var units = 0;
    var low = 0;
    var categories = [];
    medicines.forEach(function (medicine) {
      var unitsHere = Number(medicine.stock) || 0;
      units += unitsHere;
      if (unitsHere <= (Number(medicine.reorderLevel) || 0)) low += 1;
      if (medicine.category && categories.indexOf(medicine.category) === -1) {
        categories.push(medicine.category);
      }
    });

    if (heroHeldEl) heroHeldEl.textContent = formatNumber(medicines.length);
    if (heroUnitsEl) heroUnitsEl.textContent = formatNumber(units);

    var items = [
      ["Medicines on shelf", medicines.length],
      ["Units on hand", units],
      ["Categories", categories.length],
      ["Low stock", low]
    ];

    statsEl.innerHTML = items
      .map(function (item) {
        return (
          '<div class="stat">' +
          '<span class="stat-number">' + formatNumber(item[1]) + "</span>" +
          '<span class="stat-label">' + item[0] + "</span>" +
          "</div>"
        );
      })
      .join("");
  };

  var renderCategories = function () {
    var categories = [];
    medicines.forEach(function (medicine) {
      if (medicine.category && categories.indexOf(medicine.category) === -1) {
        categories.push(medicine.category);
      }
    });
    categories.sort();

    categoryEl.innerHTML =
      '<option value="">All categories</option>' +
      categories
        .map(function (category) {
          return '<option value="' + escapeHtml(category) + '">' + escapeHtml(category) + "</option>";
        })
        .join("");
  };

  var render = function () {
    var query = searchEl.value.trim().toLowerCase();
    var category = categoryEl.value;

    var rows = medicines.filter(function (medicine) {
      var haystack = [medicine.name, medicine.code, medicine.category, medicine.form]
        .join(" ")
        .toLowerCase();
      var matchesQuery = !query || haystack.indexOf(query) !== -1;
      var matchesCategory = !category || medicine.category === category;
      return matchesQuery && matchesCategory;
    });

    listEl.innerHTML = rows
      .map(function (medicine) {
        var state = stateOf(medicine);
        return (
          '<li class="row">' +
          '<span class="cell-name">' +
          '<span class="name">' + escapeHtml(medicine.name) + "</span>" +
          '<span class="meta">' + escapeHtml(medicine.code) + " \u00b7 " + escapeHtml(medicine.form) + "</span>" +
          "</span>" +
          '<span class="cell-cat cat">' + escapeHtml(medicine.category) + "</span>" +
          '<span class="cell-stock stock">' + formatNumber(medicine.stock) +
          ' <span class="meta">' + escapeHtml(medicine.unit) + "</span></span>" +
          '<span class="cell-status"><span class="pill ' + statusClass(state.status) + '">' +
          escapeHtml(state.label) + "</span></span>" +
          '<span class="cell-expiry expiry">' + escapeHtml(formatDate(medicine.expiry)) + "</span>" +
          "</li>"
        );
      })
      .join("");

    countEl.textContent =
      "Showing " + rows.length + " of " + medicines.length +
      (medicines.length === 1 ? " medicine" : " medicines") +
      " on " + (station ? station.name : "this") + "\u2019s shelf";

    emptyEl.hidden = rows.length > 0;
    emptyEl.textContent = medicines.length
      ? "No medicines match that filter."
      : "This station has no medicines recorded on its shelf right now.";
  };

  var renderAnnouncements = function () {
    if (!announcementListEl) return;

    if (!announcements.length) {
      announcementEmptyEl.hidden = false;
      return;
    }

    announcementEmptyEl.hidden = true;
    announcementListEl.innerHTML = announcements
      .map(function (post) {
        var metric = Array.isArray(post.metrics) && post.metrics.length ? post.metrics[0] : null;
        return (
          '<article class="bulletin-card' + (post.pinned ? " is-pinned" : "") + '">' +
          '<div class="bulletin-top">' +
          '<span class="bulletin-category">' + escapeHtml(post.category || "Health") + "</span>" +
          (post.pinned ? '<span class="bulletin-pin">Pinned</span>' : "") +
          "</div>" +
          '<span class="bulletin-date">' + escapeHtml(formatDate(post.date)) + "</span>" +
          '<h3 class="bulletin-title">' + escapeHtml(post.title) + "</h3>" +
          '<p class="bulletin-excerpt">' + escapeHtml(post.excerpt || post.body || "") + "</p>" +
          (metric && metric.value
            ? '<div class="bulletin-metric"><b>' + escapeHtml(metric.value) + "</b><span>" +
              escapeHtml(metric.label || "") + "</span></div>"
            : "") +
          "</article>"
        );
      })
      .join("");
  };

  var open = function (barangay) {
    station = barangay;
    document.title = barangay.name + " Health Station \u2014 Center GO";
    if (stationNameEl) stationNameEl.textContent = barangay.name;
    if (stationTitleEl) stationTitleEl.textContent = barangay.name + " at a glance.";
    if (switchCurrentEl) switchCurrentEl.textContent = barangay.name;
    if (stationSwitchEl) {
      stationSwitchEl.innerHTML = allBarangays
        .map(function (item) {
          var selected = item.code === barangay.code ? " selected" : "";
          return '<option value="' + escapeHtml(item.slug) + '"' + selected + ">" +
            escapeHtml(item.name) + "</option>";
        })
        .join("");
      stationSwitchEl.disabled = !allBarangays.length;
    }
    if (stationMapEl) {
      stationMapEl.src = imageFor(barangay);
      stationMapEl.alt = "Satellite map of " + barangay.name + ", Daet";
    }
    if (announcementNoteEl) {
      announcementNoteEl.textContent =
        "Notices for " + barangay.name + " plus announcements shared by all 25 stations.";
    }

    // The API returns this station's posts and the station-wide ones, never
    // another barangay's. A failed bulletin leaves the medicine list intact.
    fetch("/api/announcements?sort=pinned&barangay=" + encodeURIComponent(barangay.code), {
      headers: { Accept: "application/json" }
    })
      .then(function (response) {
        if (!response.ok) throw new Error("HTTP " + response.status);
        return response.json();
      })
      .then(function (list) {
        announcements = Array.isArray(list) ? list : [];
        renderAnnouncements();
      })
      .catch(function () {
        announcements = [];
        renderAnnouncements();
      });

    return fetch("/api/medicines?barangay=" + encodeURIComponent(barangay.code), {
      headers: { Accept: "application/json" }
    })
      .then(function (response) {
        if (!response.ok) throw new Error("HTTP " + response.status);
        return response.json();
      })
      .then(function (data) {
        var all = Array.isArray(data.medicines) ? data.medicines : [];
        // This page is one station's shelf, so lines with no stock here are
        // deliberately left out instead of being shown as zero.
        medicines = all.filter(function (medicine) {
          return (Number(medicine.stock) || 0) > 0;
        });

        var tracked = all.length;
        var units = medicines.reduce(function (total, medicine) {
          return total + (Number(medicine.stock) || 0);
        }, 0);

        if (stationBlurbEl) {
          stationBlurbEl.textContent =
            barangay.name + " health station holds " + medicines.length + " of " +
            tracked + " medicines in the catalog \u2014 " + formatNumber(units) +
            " units today. The lines it does not hold are left off this page. " +
            "The bulletin below shows this station's posts and station-wide notices.";
        }

        if (availabilityEl) {
          availabilityEl.hidden = false;
          availabilityEl.textContent =
            "Only this station\u2019s shelf is listed. " +
            (barangay.mainStation
              ? "It is one of the eight central barangays."
              : "It is a rural barangay station; central stations hold the larger lines.");
        }

        var latest = all.reduce(function (current, medicine) {
          return !current || medicine.updatedAt > current ? medicine.updatedAt : current;
        }, "");
        if (updatedEl) updatedEl.textContent = latest ? formatWhen(latest) : "\u2014";

        renderCategories();
        render();
        renderStats();
      })
      .catch(function () {
        errorEl.hidden = false;
        countEl.textContent = "";
        listEl.innerHTML = "";
        if (availabilityEl) availabilityEl.hidden = true;
      });
  };

  searchEl.addEventListener("input", render);
  categoryEl.addEventListener("change", render);

  if (stationSwitchEl) {
    stationSwitchEl.addEventListener("change", function () {
      var chosen = findStation(this.value, allBarangays);
      if (!chosen) return;
      window.location.href =
        "?barangay=" + encodeURIComponent(chosen.slug || chosen.code || chosen.name);
    });
  }

  fetch("/api/barangays", { headers: { Accept: "application/json" } })
    .then(function (response) {
      if (!response.ok) throw new Error("HTTP " + response.status);
      return response.json();
    })
    .then(function (result) {
      allBarangays = (result && result.barangays) || [];

      var requested = new URLSearchParams(window.location.search).get("barangay");
      var barangay = findStation(requested, allBarangays);

      if (!barangay) {
        renderChooser(allBarangays);
        return null;
      }

      return open(barangay);
    })
    .catch(function () {
      if (mainEl) {
        mainEl.innerHTML =
          '<section class="choose">' +
          '<p class="kicker">Barangay health stations</p>' +
          "<h2>This page could not load.</h2>" +
          '<p class="lead">The station list is unavailable right now. Check that MySQL is running, then try again.</p>' +
          "</section>";
      }
    });
})();
