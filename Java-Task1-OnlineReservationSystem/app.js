(() => {
  "use strict";

  const STORAGE_KEY = "oibsip_ors_reservations_v1";
  const DEMO_USER = "admin";
  const DEMO_PASS = "Admin@123";
  const MAX_FAILED_ATTEMPTS = 3;
  const LOCKOUT_SECONDS = 10;
  const MAX_ADVANCE_DAYS = 120;

  const STATIONS = [
    { code: "ADI", name: "Ahmedabad Junction" },
    { code: "ASR", name: "Amritsar Junction" },
    { code: "BBS", name: "Bhubaneswar" },
    { code: "BPL", name: "Bhopal Junction" },
    { code: "BRC", name: "Vadodara Junction" },
    { code: "BSB", name: "Varanasi Junction" },
    { code: "CNB", name: "Kanpur Central" },
    { code: "CSMT", name: "Mumbai CSMT" },
    { code: "GHY", name: "Guwahati" },
    { code: "HWH", name: "Howrah Junction" },
    { code: "HYB", name: "Hyderabad Deccan" },
    { code: "JP", name: "Jaipur Junction" },
    { code: "KGP", name: "Kharagpur Junction" },
    { code: "KOAA", name: "Kolkata" },
    { code: "LKO", name: "Lucknow Charbagh" },
    { code: "MAS", name: "MGR Chennai Central" },
    { code: "MMCT", name: "Mumbai Central" },
    { code: "NDLS", name: "New Delhi" },
    { code: "NGP", name: "Nagpur Junction" },
    { code: "PNBE", name: "Patna Junction" },
    { code: "PUNE", name: "Pune Junction" },
    { code: "SBC", name: "KSR Bengaluru" },
    { code: "SC", name: "Secunderabad Junction" },
    { code: "SDAH", name: "Sealdah" },
    { code: "VSKP", name: "Visakhapatnam Junction" }
  ];

  // Each stop: [stationCode, arrivalTime, departureTime, dayOffset]
  const TRAINS = [
    { no: 12951, name: "Mumbai Rajdhani", stops: [["MMCT", "Source", "17:00", 0], ["BRC", "21:40", "21:50", 0], ["BPL", "03:05", "03:15", 1], ["NDLS", "08:32", "Dest", 1]] },
    { no: 12952, name: "New Delhi Rajdhani", stops: [["NDLS", "Source", "16:55", 0], ["BPL", "22:20", "22:30", 0], ["BRC", "03:45", "03:55", 1], ["MMCT", "08:35", "Dest", 1]] },
    { no: 12301, name: "Howrah Rajdhani", stops: [["HWH", "Source", "16:50", 0], ["PNBE", "23:10", "23:20", 0], ["BSB", "02:05", "02:15", 1], ["CNB", "05:10", "05:15", 1], ["NDLS", "10:05", "Dest", 1]] },
    { no: 12302, name: "Kolkata Rajdhani", stops: [["NDLS", "Source", "16:50", 0], ["CNB", "21:30", "21:35", 0], ["BSB", "00:35", "00:45", 1], ["PNBE", "03:40", "03:50", 1], ["HWH", "09:55", "Dest", 1]] },
    { no: 12002, name: "Bhopal Shatabdi", stops: [["NDLS", "Source", "06:00", 0], ["CNB", "10:25", "10:30", 0], ["BPL", "14:40", "Dest", 0]] },
    { no: 12001, name: "New Delhi Shatabdi", stops: [["BPL", "Source", "15:10", 0], ["CNB", "19:20", "19:25", 0], ["NDLS", "23:50", "Dest", 0]] },
    { no: 12622, name: "Tamil Nadu Express", stops: [["NDLS", "Source", "21:05", 0], ["BPL", "06:45", "06:55", 1], ["NGP", "12:55", "13:05", 1], ["SC", "21:10", "21:20", 1], ["MAS", "07:05", "Dest", 2]] },
    { no: 12621, name: "Tamil Nadu SF Express", stops: [["MAS", "Source", "22:00", 0], ["SC", "07:50", "08:00", 1], ["NGP", "16:15", "16:25", 1], ["BPL", "22:10", "22:20", 1], ["NDLS", "06:30", "Dest", 2]] },
    { no: 12424, name: "Dibrugarh Rajdhani", stops: [["NDLS", "Source", "16:20", 0], ["CNB", "21:05", "21:10", 0], ["PNBE", "04:05", "04:15", 1], ["GHY", "19:30", "Dest", 1]] },
    { no: 12423, name: "New Delhi Dibrugarh Rajdhani", stops: [["GHY", "Source", "06:55", 0], ["PNBE", "21:45", "21:55", 0], ["CNB", "04:50", "04:55", 1], ["NDLS", "10:30", "Dest", 1]] },
    { no: 12259, name: "Sealdah Duronto", stops: [["SDAH", "Source", "18:30", 0], ["PNBE", "00:35", "00:45", 1], ["CNB", "06:10", "06:15", 1], ["NDLS", "11:00", "Dest", 1]] },
    { no: 12904, name: "Golden Temple Mail", stops: [["ASR", "Source", "18:55", 0], ["NDLS", "03:45", "04:00", 1], ["BRC", "18:05", "18:15", 1], ["MMCT", "23:35", "Dest", 1]] },
    { no: 12839, name: "Howrah Chennai Mail", stops: [["HWH", "Source", "23:45", 0], ["KGP", "01:30", "01:35", 1], ["BBS", "06:10", "06:20", 1], ["VSKP", "13:15", "13:35", 1], ["MAS", "03:10", "Dest", 2]] },
    { no: 12840, name: "Chennai Howrah Mail", stops: [["MAS", "Source", "19:15", 0], ["VSKP", "08:50", "09:10", 1], ["BBS", "15:55", "16:05", 1], ["KGP", "20:55", "21:00", 1], ["HWH", "23:05", "Dest", 1]] },
    { no: 22436, name: "Vande Bharat Express", stops: [["NDLS", "Source", "06:00", 0], ["CNB", "10:08", "10:10", 0], ["BSB", "14:00", "Dest", 0]] },
    { no: 22435, name: "Vande Bharat Return", stops: [["BSB", "Source", "15:00", 0], ["CNB", "18:50", "18:52", 0], ["NDLS", "23:00", "Dest", 0]] },
    { no: 12627, name: "Karnataka Express", stops: [["SBC", "Source", "19:20", 0], ["HYB", "07:10", "07:20", 1], ["NGP", "17:40", "17:50", 1], ["BPL", "23:30", "23:40", 1], ["NDLS", "09:00", "Dest", 2]] },
    { no: 12628, name: "Karnataka SF Express", stops: [["NDLS", "Source", "20:20", 0], ["BPL", "06:05", "06:15", 1], ["NGP", "12:15", "12:25", 1], ["HYB", "22:40", "22:50", 1], ["SBC", "12:00", "Dest", 2]] },
    { no: 12955, name: "Mumbai Jaipur SF Express", stops: [["MMCT", "Source", "19:05", 0], ["BRC", "00:15", "00:25", 1], ["ADI", "02:30", "02:45", 1], ["JP", "12:00", "Dest", 1]] },
    { no: 12956, name: "Jaipur Mumbai SF Express", stops: [["JP", "Source", "14:00", 0], ["ADI", "23:15", "23:30", 0], ["BRC", "01:35", "01:45", 1], ["MMCT", "06:55", "Dest", 1]] },
    { no: 12124, name: "Deccan Queen", stops: [["PUNE", "Source", "07:15", 0], ["CSMT", "10:25", "Dest", 0]] },
    { no: 12123, name: "Deccan Queen Return", stops: [["CSMT", "Source", "17:10", 0], ["PUNE", "20:25", "Dest", 0]] },
    { no: 12009, name: "Mumbai Ahmedabad Shatabdi", stops: [["MMCT", "Source", "06:20", 0], ["BRC", "11:10", "11:15", 0], ["ADI", "12:40", "Dest", 0]] },
    { no: 12010, name: "Ahmedabad Mumbai Shatabdi", stops: [["ADI", "Source", "14:40", 0], ["BRC", "16:05", "16:10", 0], ["MMCT", "21:25", "Dest", 0]] },
    { no: 12213, name: "Yesvantpur Duronto", stops: [["NDLS", "Source", "22:10", 0], ["BPL", "07:05", "07:15", 1], ["NGP", "13:00", "13:10", 1], ["SC", "21:30", "21:40", 1], ["SBC", "07:55", "Dest", 2]] },
    { no: 12049, name: "Lucknow Shatabdi", stops: [["NDLS", "Source", "06:10", 0], ["CNB", "11:20", "11:25", 0], ["LKO", "12:55", "Dest", 0]] },
    { no: 12050, name: "Lucknow Return Shatabdi", stops: [["LKO", "Source", "15:35", 0], ["CNB", "17:00", "17:05", 0], ["NDLS", "22:15", "Dest", 0]] }
  ];

  // State
  let loggedInUser = null;
  let failedAttempts = 0;
  let lockoutRemaining = 0;
  let lockoutTimer = null;
  let loadedPnr = null;

  // DOM helpers
  const $ = (id) => document.getElementById(id);

  // Views
  const loginView = $("loginView");
  const appView = $("appView");
  const loginForm = $("loginForm");
  const loginUsername = $("loginUsername");
  const loginPassword = $("loginPassword");
  const loginButton = $("loginButton");
  const loginError = $("loginError");
  const logoutButton = $("logoutButton");
  const userStatusBar = $("userStatusBar");

  // Tabs
  const tabBook = $("tabBook");
  const tabCancel = $("tabCancel");
  const bookPanel = $("bookPanel");
  const cancelPanel = $("cancelPanel");

  // Booking elements
  const bookingForm = $("bookingForm");
  const passengerName = $("passengerName");
  const sourceStation = $("sourceStation");
  const destStation = $("destStation");
  const trainNo = $("trainNo");
  const trainName = $("trainName");
  const trainTiming = $("trainTiming");
  const classType = $("classType");
  const journeyDate = $("journeyDate");
  const availabilityStatus = $("availabilityStatus");
  const availabilityBody = $("availabilityBody");
  const bookingErrors = $("bookingErrors");
  const bookingSuccess = $("bookingSuccess");
  const clearBookingButton = $("clearBookingButton");

  // Cancel elements
  const fetchForm = $("fetchForm");
  const pnrInput = $("pnrInput");
  const cancelMessage = $("cancelMessage");
  const confirmCancelButton = $("confirmCancelButton");

  function loadReservations() {
    try {
      const raw = localStorage.getItem(STORAGE_KEY);
      return raw ? JSON.parse(raw) : {};
    } catch {
      return {};
    }
  }

  function saveReservations(map) {
    localStorage.setItem(STORAGE_KEY, JSON.stringify(map));
  }

  function generatePnr(existingMap) {
    const buffer = new Uint32Array(10);
    for (let attempt = 0; attempt < 5; attempt++) {
      let pnr = "";
      crypto.getRandomValues(buffer);
      pnr += String(1 + (buffer[0] % 9));
      for (let i = 1; i < 10; i++) {
        pnr += String(buffer[i] % 10);
      }
      if (!existingMap[pnr]) {
        return pnr;
      }
    }
    throw new Error("Could not generate a unique PNR.");
  }

  function findTrain(no) {
    return TRAINS.find((t) => t.no === no) || null;
  }

  function findTiming(train, srcCode, dstCode) {
    if (!train || !srcCode || !dstCode || srcCode === dstCode) return null;
    const srcIdx = train.stops.findIndex((s) => s[0] === srcCode);
    const dstIdx = train.stops.findIndex((s) => s[0] === dstCode);
    if (srcIdx === -1 || dstIdx === -1 || srcIdx >= dstIdx) return null;
    const srcStop = train.stops[srcIdx];
    const dstStop = train.stops[dstIdx];
    const dayDiff = dstStop[3] - srcStop[3];
    return {
      departure: srcStop[2],
      arrival: dstStop[1],
      dayDiff,
      formatted: dayDiff > 0
        ? `${srcStop[2]} → ${dstStop[1]} (+${dayDiff}d)`
        : `${srcStop[2]} → ${dstStop[1]} (Same day)`
    };
  }

  function findAvailableTrains(srcCode, dstCode) {
    const matches = [];
    for (const train of TRAINS) {
      const timing = findTiming(train, srcCode, dstCode);
      if (timing) {
        matches.push({ train, timing });
      }
    }
    matches.sort((a, b) => a.timing.departure.localeCompare(b.timing.departure));
    return matches;
  }

  function stationLabel(code) {
    const st = STATIONS.find((s) => s.code === code);
    return st ? `${st.code} - ${st.name}` : code;
  }

  function populateStations() {
    sourceStation.innerHTML = "";
    destStation.innerHTML = "";
    for (const st of STATIONS) {
      const label = `${st.code} - ${st.name}`;
      sourceStation.add(new Option(label, st.code));
      destStation.add(new Option(label, st.code));
    }
    sourceStation.value = "NDLS";
    destStation.value = "MMCT";
  }

  function renderAvailability() {
    const src = sourceStation.value;
    const dst = destStation.value;
    availabilityBody.innerHTML = "";

    if (src === dst) {
      availabilityStatus.textContent = "Source and destination must be different.";
      availabilityStatus.className = "status-text error";
      return;
    }

    const available = findAvailableTrains(src, dst);
    if (available.length === 0) {
      availabilityStatus.textContent = `No direct scheduled train from ${src} to ${dst}. Pick another route or enter a train number.`;
      availabilityStatus.className = "status-text";
      return;
    }

    availabilityStatus.textContent = `${available.length} train(s) available from ${src} to ${dst} (click a row to select)`;
    availabilityStatus.className = "status-text ok";

    for (const { train, timing } of available) {
      const tr = document.createElement("tr");
      if (trainNo.value.trim() === String(train.no)) {
        tr.classList.add("selected");
      }
      const dayText = timing.dayDiff > 0 ? `Day +${timing.dayDiff}` : "Same day";
      tr.innerHTML = `
        <td>${train.no}</td>
        <td>${train.name}</td>
        <td>${timing.departure}</td>
        <td>${timing.arrival}</td>
        <td>${dayText}</td>
      `;
      tr.addEventListener("click", () => {
        trainNo.value = String(train.no);
        updateTrainLookup();
        for (const row of availabilityBody.querySelectorAll("tr")) {
          row.classList.remove("selected");
        }
        tr.classList.add("selected");
      });
      availabilityBody.appendChild(tr);
    }
  }

  function updateTrainLookup() {
    const raw = trainNo.value.replace(/[^0-9]/g, "").slice(0, 5);
    if (trainNo.value !== raw) {
      trainNo.value = raw;
    }

    trainName.classList.remove("text-ok", "text-error");
    trainTiming.classList.remove("text-ok", "text-error");

    if (!raw) {
      trainName.value = "";
      trainTiming.value = "";
      return;
    }
    if (raw.length < 3) {
      trainName.value = "Enter 3 to 5 digits...";
      trainTiming.value = "";
      return;
    }

    const train = findTrain(Number(raw));
    if (!train) {
      trainName.value = "Train not found";
      trainName.classList.add("text-error");
      trainTiming.value = "";
      return;
    }

    trainName.value = train.name;
    trainName.classList.add("text-ok");

    const timing = findTiming(train, sourceStation.value, destStation.value);
    if (timing) {
      trainTiming.value = timing.formatted;
      trainTiming.classList.add("text-ok");
    } else {
      trainTiming.value = "Direct stop not scheduled for this station pair";
    }
  }

  function parseStrictDate(text) {
    const match = /^(\d{4})-(\d{2})-(\d{2})$/.exec(text);
    if (!match) return null;
    const year = Number(match[1]);
    const month = Number(match[2]);
    const day = Number(match[3]);
    const date = new Date(year, month - 1, day);
    if (
      date.getFullYear() !== year ||
      date.getMonth() !== month - 1 ||
      date.getDate() !== day
    ) {
      return null;
    }
    date.setHours(0, 0, 0, 0);
    return date;
  }

  function formatTimestamp(date) {
    const pad = (n) => String(n).padStart(2, "0");
    return `${date.getFullYear()}-${pad(date.getMonth() + 1)}-${pad(date.getDate())} ` +
      `${pad(date.getHours())}:${pad(date.getMinutes())}:${pad(date.getSeconds())}`;
  }

  function showAlert(el, message, type) {
    el.textContent = message;
    el.className = `alert alert-${type}`;
    el.hidden = false;
  }

  function hideAlert(el) {
    el.hidden = true;
    el.textContent = "";
  }

  // LOGIN FLOW
  function showLoginError(msg) {
    showAlert(loginError, msg, "error");
  }

  function startLockout() {
    lockoutRemaining = LOCKOUT_SECONDS;
    loginButton.disabled = true;
    loginUsername.disabled = true;
    loginPassword.disabled = true;
    showLoginError(`Access Denied: invalid username or password\nToo many failed attempts. Try again in ${lockoutRemaining}s.`);

    lockoutTimer = setInterval(() => {
      lockoutRemaining--;
      if (lockoutRemaining <= 0) {
        clearInterval(lockoutTimer);
        lockoutTimer = null;
        failedAttempts = 0;
        loginButton.disabled = false;
        loginUsername.disabled = false;
        loginPassword.disabled = false;
        hideAlert(loginError);
        loginUsername.focus();
      } else {
        showLoginError(`Access Denied: invalid username or password\nToo many failed attempts. Try again in ${lockoutRemaining}s.`);
      }
    }, 1000);
  }

  loginForm.addEventListener("submit", (event) => {
    event.preventDefault();
    if (lockoutRemaining > 0) return;

    const u = loginUsername.value.trim();
    const p = loginPassword.value;
    const errors = [];
    let first = null;
    if (!u) {
      errors.push("Username is required.");
      first = loginUsername;
    }
    if (!p.trim()) {
      errors.push("Password is required.");
      if (!first) first = loginPassword;
    }
    if (errors.length > 0) {
      showLoginError("Please fix the following errors:\n• " + errors.join("\n• "));
      first.focus();
      return;
    }

    if (u === DEMO_USER && p === DEMO_PASS) {
      failedAttempts = 0;
      loggedInUser = u;
      hideAlert(loginError);
      loginPassword.value = "";
      userStatusBar.textContent = `Logged in as: ${loggedInUser}`;
      loginView.hidden = true;
      appView.hidden = false;
      renderAvailability();
      passengerName.focus();
    } else {
      failedAttempts++;
      loginPassword.value = "";
      if (failedAttempts >= MAX_FAILED_ATTEMPTS) {
        startLockout();
      } else {
        const remaining = MAX_FAILED_ATTEMPTS - failedAttempts;
        showLoginError(`Access Denied: invalid username or password\n${remaining} attempt(s) remaining.`);
        loginUsername.focus();
      }
    }
  });

  logoutButton.addEventListener("click", () => {
    loggedInUser = null;
    appView.hidden = true;
    loginView.hidden = false;
    loginUsername.value = "";
    loginPassword.value = "";
    hideAlert(loginError);
    loginUsername.focus();
  });

  // TABS
  function switchTab(active) {
    const isBook = active === "book";
    tabBook.classList.toggle("active", isBook);
    tabBook.setAttribute("aria-selected", String(isBook));
    tabCancel.classList.toggle("active", !isBook);
    tabCancel.setAttribute("aria-selected", String(!isBook));
    bookPanel.hidden = !isBook;
    cancelPanel.hidden = isBook;
    if (isBook) {
      passengerName.focus();
    } else {
      pnrInput.focus();
    }
  }

  tabBook.addEventListener("click", () => switchTab("book"));
  tabCancel.addEventListener("click", () => switchTab("cancel"));

  // BOOKING EVENTS
  sourceStation.addEventListener("change", () => {
    renderAvailability();
    updateTrainLookup();
  });
  destStation.addEventListener("change", () => {
    renderAvailability();
    updateTrainLookup();
  });
  trainNo.addEventListener("input", updateTrainLookup);

  function clearBookingForm() {
    passengerName.value = "";
    trainNo.value = "";
    trainName.value = "";
    trainTiming.value = "";
    trainName.classList.remove("text-ok", "text-error");
    trainTiming.classList.remove("text-ok", "text-error");
    classType.selectedIndex = 0;
    journeyDate.value = "";
    hideAlert(bookingErrors);
    for (const row of availabilityBody.querySelectorAll("tr")) {
      row.classList.remove("selected");
    }
    passengerName.focus();
  }

  clearBookingButton.addEventListener("click", () => {
    hideAlert(bookingSuccess);
    clearBookingForm();
  });

  bookingForm.addEventListener("submit", (event) => {
    event.preventDefault();
    hideAlert(bookingErrors);
    hideAlert(bookingSuccess);

    const errors = [];
    let firstInvalid = null;

    const nameVal = passengerName.value.trim();
    if (!nameVal) {
      errors.push("Passenger name is required.");
      firstInvalid = passengerName;
    } else if (!/^[A-Za-z ]{2,50}$/.test(nameVal)) {
      errors.push("Passenger name must contain only letters and spaces (2 to 50 characters).");
      firstInvalid = passengerName;
    }

    const trainVal = trainNo.value.trim();
    const matchedTrain = /^\d{3,5}$/.test(trainVal) ? findTrain(Number(trainVal)) : null;
    if (!trainVal) {
      errors.push("Train number is required.");
      if (!firstInvalid) firstInvalid = trainNo;
    } else if (!/^\d{3,5}$/.test(trainVal)) {
      errors.push("Train number must be numeric and 3 to 5 digits long.");
      if (!firstInvalid) firstInvalid = trainNo;
    } else if (!matchedTrain) {
      errors.push(`Train number ${trainVal} does not exist in our records.`);
      if (!firstInvalid) firstInvalid = trainNo;
    }

    const dateVal = journeyDate.value.trim();
    if (!dateVal) {
      errors.push("Date of journey is required (format yyyy-MM-dd).");
      if (!firstInvalid) firstInvalid = journeyDate;
    } else {
      const parsed = parseStrictDate(dateVal);
      if (!parsed) {
        errors.push("Date of journey must be a valid calendar date in yyyy-MM-dd format.");
        if (!firstInvalid) firstInvalid = journeyDate;
      } else {
        const today = new Date();
        today.setHours(0, 0, 0, 0);
        const maxDate = new Date(today);
        maxDate.setDate(maxDate.getDate() + MAX_ADVANCE_DAYS);
        if (parsed < today) {
          errors.push("Date of journey cannot be in the past.");
          if (!firstInvalid) firstInvalid = journeyDate;
        } else if (parsed > maxDate) {
          errors.push(`Date of journey must be within ${MAX_ADVANCE_DAYS} days from today.`);
          if (!firstInvalid) firstInvalid = journeyDate;
        }
      }
    }

    const src = sourceStation.value;
    const dst = destStation.value;
    if (src === dst) {
      errors.push("Source and destination stations must be different.");
      if (!firstInvalid) firstInvalid = destStation;
    }

    if (errors.length > 0) {
      showAlert(bookingErrors, "Please fix the following errors:\n• " + errors.join("\n• "), "error");
      if (firstInvalid) firstInvalid.focus();
      return;
    }

    const timing = findTiming(matchedTrain, src, dst);
    const reservations = loadReservations();
    const pnr = generatePnr(reservations);
    const reservation = {
      pnr,
      passengerName: nameVal,
      trainNo: matchedTrain.no,
      trainName: matchedTrain.name,
      classType: classType.value,
      journeyDate: dateVal,
      source: stationLabel(src),
      destination: stationLabel(dst),
      departureTime: timing ? timing.departure : "As per timetable",
      arrivalTime: timing
        ? (timing.dayDiff > 0 ? `${timing.arrival} (+${timing.dayDiff}d)` : timing.arrival)
        : "As per timetable",
      bookedAt: formatTimestamp(new Date()),
      bookedBy: loggedInUser || DEMO_USER
    };

    reservations[pnr] = reservation;
    saveReservations(reservations);

    const summary = [
      "Reservation Confirmed!",
      `PNR: ${reservation.pnr}`,
      `Passenger: ${reservation.passengerName}`,
      `Train: ${reservation.trainNo} - ${reservation.trainName}`,
      `Class: ${reservation.classType}`,
      `Journey Date: ${reservation.journeyDate}`,
      `From: ${reservation.source}`,
      `To: ${reservation.destination}`,
      `Departure: ${reservation.departureTime}`,
      `Arrival: ${reservation.arrivalTime}`,
      `Booked At: ${reservation.bookedAt}`
    ].join("\n");

    showAlert(bookingSuccess, summary, "success");
    clearBookingForm();
  });

  // CANCEL EVENTS
  function clearCancelDetails() {
    loadedPnr = null;
    $("detailPnr").textContent = "—";
    $("detailPassenger").textContent = "—";
    $("detailTrain").textContent = "—";
    $("detailClass").textContent = "—";
    $("detailDate").textContent = "—";
    $("detailSource").textContent = "—";
    $("detailDestination").textContent = "—";
    $("detailTiming").textContent = "—";
    $("detailBookedAt").textContent = "—";
    $("detailBookedBy").textContent = "—";
    confirmCancelButton.disabled = true;
  }

  function showCancelDetails(r) {
    loadedPnr = r.pnr;
    $("detailPnr").textContent = r.pnr;
    $("detailPassenger").textContent = r.passengerName;
    $("detailTrain").textContent = `${r.trainNo} - ${r.trainName}`;
    $("detailClass").textContent = r.classType;
    $("detailDate").textContent = r.journeyDate;
    $("detailSource").textContent = r.source;
    $("detailDestination").textContent = r.destination;
    $("detailTiming").textContent = `${r.departureTime} → ${r.arrivalTime}`;
    $("detailBookedAt").textContent = r.bookedAt;
    $("detailBookedBy").textContent = r.bookedBy;
    confirmCancelButton.disabled = false;
  }

  fetchForm.addEventListener("submit", (event) => {
    event.preventDefault();
    hideAlert(cancelMessage);

    const pnr = pnrInput.value.trim();
    if (!/^\d{10}$/.test(pnr)) {
      clearCancelDetails();
      showAlert(cancelMessage, "PNR must be exactly 10 digits.", "error");
      pnrInput.focus();
      return;
    }

    const reservations = loadReservations();
    const record = reservations[pnr];
    if (!record) {
      clearCancelDetails();
      showAlert(cancelMessage, `No reservation found for PNR ${pnr}.`, "info");
      pnrInput.focus();
      return;
    }

    showCancelDetails(record);
    showAlert(cancelMessage, `Loaded reservation details for PNR ${pnr}.`, "success");
  });

  confirmCancelButton.addEventListener("click", () => {
    if (!loadedPnr) return;
    const confirmed = window.confirm(`Are you sure you want to cancel PNR ${loadedPnr}?`);
    if (!confirmed) return;

    const reservations = loadReservations();
    if (reservations[loadedPnr]) {
      delete reservations[loadedPnr];
      saveReservations(reservations);
      clearCancelDetails();
      pnrInput.value = "";
      showAlert(cancelMessage, "Cancelled successfully", "success");
      pnrInput.focus();
    } else {
      clearCancelDetails();
      showAlert(cancelMessage, "Reservation was already removed.", "info");
    }
  });

  // Init
  populateStations();
  loginUsername.focus();
})();
