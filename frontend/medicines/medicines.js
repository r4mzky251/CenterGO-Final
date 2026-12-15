(function () {
  var listEl = document.getElementById("list");
  var statsEl = document.getElementById("stats");
  var searchEl = document.getElementById("search");
  var categoryEl = document.getElementById("category");
  var barangayEl = document.getElementById("barangay");
  var chipsEl = document.getElementById("barangayChips");
  var availabilityEl = document.getElementById("availability");
  var countEl = document.getElementById("count");
  var emptyEl = document.getElementById("empty");
  var errorEl = document.getElementById("error");
  var updatedEl = document.getElementById("updated");
  var heroUnitsEl = document.getElementById("heroUnits");
  var heroOutEl = document.getElementById("heroOut");
  var nearbyEl = document.getElementById("nearby");
  var nearbyNameEl = document.getElementById("nearbyName");
  var nearbyCountEl = document.getElementById("nearbyCount");
  var nearbyListEl = document.getElementById("nearbyList");

  var medicines = [];
  var networkSummary = {};
  var barangays = [];
  var barangaysByName = {};
  var barangaysByCode = {};

  // Used until the API answers, so the picker is never empty.
  var BARANGAYS = [
    "Alawihao",
    "Awitan",
    "Bagasbas",
    "Barangay I",
    "Barangay II",
    "Barangay III",
    "Barangay IV",
    "Barangay V",
    "Barangay VI",
    "Barangay VII",
    "Barangay VIII",
    "Bibirao",
    "Borabod",
    "Calasgasan",
    "Camambugan",
    "Cobangbang",
    "Dogongan",
    "Gahonon",
    "Gubat",
    "Lag-on",
    "Magang",
    "Mambalite",
    "Mancruz",
    "Pamorangon",
    "San Isidro"
  ];

  var setBarangays = function (list) {
    barangays = Array.isArray(list) ? list : [];
    barangaysByName = {};
    barangaysByCode = {};
    barangays.forEach(function (barangay) {
      barangaysByName[barangay.name] = barangay;
      barangaysByCode[barangay.code] = barangay;
    });
  };

  var barangayNames = function () {
    if (barangays.length) {
      return barangays.map(function (barangay) {
        return barangay.name;
      });
    }
    return BARANGAYS;
  };

  // How many units one station has of a medicine. With no station picked the
  // answer is the sum of all 25 stations.
  var unitsAt = function (medicine, code) {
    if (!code) {
      var total = Number(medicine.totalStock);
      if (!isNaN(total)) return total;
      return Number(medicine.stock) || 0;
    }
    var counts = medicine.stations || {};
    return Number(counts[code]) || 0;
  };

  // The badge for one station's count: out, low, or in stock.
  var stateAt = function (medicine, code) {
    if (!code) {
      return {
        stock: unitsAt(medicine, ""),
        status: medicine.status,
        statusLabel: medicine.statusLabel
      };
    }

    var units = unitsAt(medicine, code);
    var reorder = Number(medicine.reorderLevel) || 0;
    if (units === 0) {
      return { stock: 0, status: "OUT_OF_STOCK", statusLabel: "Out of stock" };
    }
    if (units <= reorder) {
      return { stock: units, status: "LOW_STOCK", statusLabel: "Low stock" };
    }
    return { stock: units, status: "IN_STOCK", statusLabel: "In stock" };
  };

  // Counts for the whole network, or for the station that is picked.
  var summaryFor = function (code) {
    if (!code) return networkSummary;

    var summary = { tracked: medicines.length, belowReorder: 0, outOfStock: 0, unitsOnHand: 0 };
    medicines.forEach(function (medicine) {
      var units = unitsAt(medicine, code);
      var reorder = Number(medicine.reorderLevel) || 0;
      summary.unitsOnHand += units;
      if (units === 0) summary.outOfStock += 1;
      if (units <= reorder) summary.belowReorder += 1;
    });
    return summary;
  };

  var escapeHtml = function (value) {
    return String(value === null || value === undefined ? "" : value).replace(
      /[&<>"']/g,
      function (char) {
        return { "&": "&amp;", "<": "&lt;", ">": "&gt;", '"': "&quot;", "'": "&#39;" }[char];
      }
    );
  };

  var formatDate = function (iso) {
    if (!iso) return "\u2014";
    var parts = String(iso).slice(0, 10).split("-");
    if (parts.length !== 3) return iso;
    var date = new Date(Number(parts[0]), Number(parts[1]) - 1, Number(parts[2]));
    if (isNaN(date.getTime())) return iso;
    return date.toLocaleDateString("en-PH", { day: "2-digit", month: "short", year: "numeric" });
  };

  var formatNumber = function (value) {
    var number = Number(value);
    return isNaN(number) ? "\u2014" : number.toLocaleString();
  };

  var statusClass = function (status) {
    if (status === "OUT_OF_STOCK") return "is-out";
    if (status === "LOW_STOCK") return "is-low";
    return "is-in";
  };

  // Lists the medicines this station has none of, and the stations that have
  // them. This is the "check next door" part of the page.
  var renderNearby = function (barangay) {
    if (!nearbyEl) return;

    var info = barangay ? barangaysByName[barangay] : null;
    if (!info) {
      nearbyEl.hidden = true;
      return;
    }

    var unavailable = medicines.filter(function (medicine) {
      return unitsAt(medicine, info.code) === 0;
    });

    nearbyEl.hidden = false;
    nearbyNameEl.textContent = barangay;
    nearbyCountEl.textContent =
      unavailable.length === 0
        ? "Every line is on this shelf"
        : unavailable.length +
          (unavailable.length === 1 ? " line" : " lines") +
          " not on this shelf";

    if (!unavailable.length) {
      nearbyListEl.innerHTML =
        '<li class="nearby-none">This station holds every line, and none of them are out of stock.</li>';
      return;
    }

    nearbyListEl.innerHTML = unavailable
      .map(function (medicine) {
        var holders = [];
        barangays.forEach(function (station) {
          if (unitsAt(medicine, station.code) > 0) holders.push(station.name);
        });

        var where;
        if (!holders.length) {
          where = '<span class="nearby-out">Out of stock at every station</span>';
        } else {
          var shown = holders.slice(0, 3);
          var rest = holders.length - shown.length;

          where = shown
            .map(function (name) {
              return (
                '<button type="button" class="nearby-place" data-barangay="' +
                escapeHtml(name) +
                '">' +
                escapeHtml(name) +
                "</button>"
              );
            })
            .join("");

          if (rest > 0) {
            where += '<span class="nearby-more">+' + rest + " more</span>";
          }
        }

        return (
          '<li class="nearby-row' +
          (!holders.length ? " is-out" : "") +
          '">' +
          '<span class="nearby-med"><b>' +
          escapeHtml(medicine.name) +
          "</b><span>" +
          escapeHtml(medicine.code) +
          " \u00b7 " +
          escapeHtml(medicine.category) +
          "</span></span>" +
          '<span class="nearby-where">' +
          where +
          "</span></li>"
        );
      })
      .join("");
  };

  var render = function () {
    var query = searchEl.value.trim().toLowerCase();
    var category = categoryEl.value;
    var barangay = barangayEl.value;
    var info = barangay ? barangaysByName[barangay] : null;
    var code = info ? info.code : "";

    var rows = medicines.filter(function (medicine) {
      var haystack = [medicine.name, medicine.code, medicine.category, medicine.form]
        .join(" ")
        .toLowerCase();
      var matchesQuery = !query || haystack.indexOf(query) !== -1;
      var matchesCategory = !category || medicine.category === category;
      // With a station picked the list is that station's shelf: only the lines
      // it has at least one unit of. The rest are listed under "Find it nearby".
      var matchesBarangay = !code || unitsAt(medicine, code) > 0;
      return matchesQuery && matchesCategory && matchesBarangay;
    });

    listEl.innerHTML = rows
      .map(function (medicine) {
        var state = stateAt(medicine, code);
        return (
          '<li class="row">' +
          '<span class="cell-name">' +
          '<span class="name">' + escapeHtml(medicine.name) + "</span>" +
          '<span class="meta">' + escapeHtml(medicine.code) + " \u00b7 " + escapeHtml(medicine.form) + "</span>" +
          "</span>" +
          '<span class="cell-cat cat">' + escapeHtml(medicine.category) + "</span>" +
          '<span class="cell-stock stock">' + formatNumber(state.stock) +
          ' <span class="meta">' + escapeHtml(medicine.unit) + "</span></span>" +
          '<span class="cell-status"><span class="pill ' + statusClass(state.status) + '">' +
          escapeHtml(state.statusLabel) + "</span></span>" +
          '<span class="cell-expiry expiry">' + escapeHtml(formatDate(medicine.expiry)) + "</span>" +
          "</li>"
        );
      })
      .join("");

    countEl.textContent =
      "Showing " +
      rows.length +
      " of " +
      medicines.length +
      " medicines" +
      (barangay ? " \u00b7 " + barangay + " only" : " \u00b7 all 25 stations added up");
    emptyEl.hidden = rows.length > 0;

    renderNearby(barangay);
    renderStats(summaryFor(code));

    if (availabilityEl) {
      if (!info) {
        availabilityEl.hidden = true;
        availabilityEl.textContent = "";
      } else {
        var note;

        if (info.mainStation) {
          note =
            barangay +
            " is one of the eight central barangays. Its own shelf holds " +
            formatNumber(info.available) +
            " of " +
            formatNumber(medicines.length) +
            " medicines \u2014 " +
            formatNumber(info.units) +
            " units today.";
        } else {
          note =
            barangay +
            " health station holds " +
            formatNumber(info.available) +
            " of " +
            formatNumber(medicines.length) +
            " medicines \u2014 " +
            formatNumber(info.units) +
            " units today. The lines it does not hold are listed below with the stations that do.";
        }

        availabilityEl.hidden = false;
        availabilityEl.textContent = note + " Out-of-stock lines are hidden from the table.";
      }
    }
  };

  var renderStats = function (summary) {
    if (heroUnitsEl) heroUnitsEl.textContent = formatNumber(summary.unitsOnHand);
    if (heroOutEl) heroOutEl.textContent = formatNumber(summary.outOfStock);

    var items = [
      ["Tracked", summary.tracked],
      ["Below reorder", summary.belowReorder],
      ["Out of stock", summary.outOfStock],
      ["Units on hand", summary.unitsOnHand]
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

  var renderUpdated = function () {
    var latest = medicines.reduce(function (current, medicine) {
      return !current || medicine.updatedAt > current ? medicine.updatedAt : current;
    }, "");

    if (!latest) {
      updatedEl.textContent = "\u2014";
      return;
    }

    updatedEl.textContent = new Date(latest).toLocaleString("en-PH", {
      day: "2-digit",
      month: "short",
      year: "numeric",
      hour: "numeric",
      minute: "2-digit"
    });
  };

  var syncUrl = function () {
    var url = new URL(window.location.href);
    if (categoryEl.value) url.searchParams.set("category", categoryEl.value);
    else url.searchParams.delete("category");
    if (barangayEl.value) url.searchParams.set("barangay", barangayEl.value);
    else url.searchParams.delete("barangay");
    window.history.replaceState({}, "", url);
  };

  var resolveBarangayName = function (requested) {
    if (!requested) return "";
    var needle = String(requested).trim().toLowerCase();
    for (var i = 0; i < barangays.length; i++) {
      var b = barangays[i];
      if (
        (b.name && b.name.toLowerCase() === needle) ||
        (b.slug && b.slug.toLowerCase() === needle) ||
        (b.code && b.code.toLowerCase() === needle)
      ) {
        return b.name;
      }
    }
    var names = barangayNames();
    for (var j = 0; j < names.length; j++) {
      if (names[j].toLowerCase() === needle) return names[j];
    }
    return "";
  };

  var applyUrlFilters = function () {
    var params = new URLSearchParams(window.location.search);
    var reqCategory = params.get("category");
    if (reqCategory) {
      var catLower = reqCategory.trim().toLowerCase();
      Array.prototype.some.call(categoryEl.options, function (option) {
        if (option.value.toLowerCase() === catLower) {
          categoryEl.value = option.value;
          return true;
        }
        return false;
      });
    }
    var reqBarangay = resolveBarangayName(params.get("barangay"));
    if (reqBarangay) {
      var known = Array.prototype.some.call(barangayEl.options, function (option) {
        return option.value === reqBarangay;
      });
      if (known) barangayEl.value = reqBarangay;
    }
  };

  var renderBarangays = function () {
    if (!barangayEl) return;
    var current = barangayEl.value;
    var names = barangayNames();

    barangayEl.innerHTML =
      '<option value="">All barangays</option>' +
      names
        .map(function (barangay) {
          return '<option value="' + escapeHtml(barangay) + '">' + escapeHtml(barangay) + "</option>";
        })
        .join("");
    barangayEl.value = current;

    if (chipsEl) {
      chipsEl.innerHTML = [""]
        .concat(names)
        .map(function (barangay) {
          return (
            '<button type="button" class="chip-btn" data-barangay="' +
            escapeHtml(barangay) +
            '" aria-pressed="false">' +
            (barangay ? escapeHtml(barangay) : "All barangays") +
            "</button>"
          );
        })
        .join("");
    }
  };

  var syncChips = function () {
    if (!chipsEl) return;
    var current = barangayEl.value;
    Array.prototype.forEach.call(chipsEl.querySelectorAll(".chip-btn"), function (button) {
      var active = button.getAttribute("data-barangay") === current;
      button.classList.toggle("is-active", active);
      button.setAttribute("aria-pressed", active ? "true" : "false");
      if (active) button.scrollIntoView({ block: "nearest", inline: "nearest" });
    });
  };

  renderBarangays();

  searchEl.addEventListener("input", render);
  categoryEl.addEventListener("change", function () {
    render();
    syncUrl();
  });
  barangayEl.addEventListener("change", function () {
    render();
    syncUrl();
    syncChips();
  });

  if (chipsEl) {
    chipsEl.addEventListener("click", function (event) {
      var button = event.target.closest(".chip-btn");
      if (!button) return;
      barangayEl.value = button.getAttribute("data-barangay");
      barangayEl.dispatchEvent(new Event("change"));
    });
  }

  if (nearbyListEl) {
    nearbyListEl.addEventListener("click", function (event) {
      var button = event.target.closest(".nearby-place");
      if (!button) return;
      barangayEl.value = button.getAttribute("data-barangay");
      barangayEl.dispatchEvent(new Event("change"));
    });
  }

  var medicinesRequest = fetch("/api/medicines", { headers: { Accept: "application/json" } }).then(
    function (response) {
      if (!response.ok) throw new Error("HTTP " + response.status);
      return response.json();
    }
  );

  var barangaysRequest = fetch("/api/barangays", { headers: { Accept: "application/json" } }).then(
    function (response) {
      if (!response.ok) throw new Error("HTTP " + response.status);
      return response.json();
    }
  );

  Promise.all([medicinesRequest, barangaysRequest])
    .then(function (results) {
      var data = results[0];
      setBarangays(results[1].barangays);
      medicines = Array.isArray(data.medicines) ? data.medicines : [];
      networkSummary = data.summary || {};
      renderCategories();
      renderUpdated();
      renderBarangays();
      applyUrlFilters();
      render();
      syncChips();
    })
    .catch(function () {
      errorEl.hidden = false;
      countEl.textContent = "";
      listEl.innerHTML = "";
      if (nearbyEl) nearbyEl.hidden = true;
    });
})();
