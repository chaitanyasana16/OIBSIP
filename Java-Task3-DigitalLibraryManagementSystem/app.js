(() => {
  "use strict";

  const STORAGE_KEY = "oibsip_eng_library_v1";
  const FINE_PER_DAY = 5;
  const MAX_ACTIVE_LOANS = 3;
  const MAX_UNPAID_FINE = 100;
  const LOAN_DAYS = 14;

  const DEPARTMENTS = [
    "Computer Science & IT",
    "Electronics (ECE)",
    "Mechanical Engineering",
    "Civil Engineering",
    "Electrical (EEE)",
    "Maths & Physics"
  ];

  function isoDateOffset(days) {
    const d = new Date();
    d.setHours(0, 0, 0, 0);
    d.setDate(d.getDate() + days);
    return d.toISOString().split("T")[0];
  }

  function daysBetween(fromIso, toIso) {
    const a = new Date(fromIso + "T00:00:00");
    const b = new Date(toIso + "T00:00:00");
    return Math.max(0, Math.round((b - a) / 86400000));
  }

  function createInitialState() {
    return {
      nextId: 100,
      users: [
        { id: 1, name: "Chief Librarian", email: "admin@englibrary.edu", username: "admin", password: "Admin@123", role: "ADMIN", enabled: true },
        { id: 2, name: "Aarav Sharma (CSE)", email: "member1@englibrary.edu", username: "member1", password: "Member@123", role: "USER", enabled: true },
        { id: 3, name: "Priya Nair (ECE)", email: "member2@englibrary.edu", username: "member2", password: "Member@123", role: "USER", enabled: true }
      ],
      books: [
        { id: 1, title: "Introduction to Algorithms", author: "Thomas H. Cormen", isbn: "9780000002006", category: "Computer Science & IT", total: 4, available: 3 },
        { id: 2, title: "Operating System Concepts", author: "Abraham Silberschatz", isbn: "9780000002013", category: "Computer Science & IT", total: 1, available: 0 },
        { id: 3, title: "Database System Concepts", author: "Henry F. Korth", isbn: "9780000002020", category: "Computer Science & IT", total: 3, available: 3 },
        { id: 4, title: "Computer Networks", author: "Andrew S. Tanenbaum", isbn: "9780000002037", category: "Computer Science & IT", total: 3, available: 3 },
        { id: 5, title: "Clean Code", author: "Robert C. Martin", isbn: "9780000002044", category: "Computer Science & IT", total: 4, available: 4 },
        { id: 6, title: "Effective Java", author: "Joshua Bloch", isbn: "9780000002051", category: "Computer Science & IT", total: 3, available: 2 },
        { id: 7, title: "Signals and Systems", author: "Alan V. Oppenheim", isbn: "9780000002068", category: "Electronics (ECE)", total: 3, available: 3 },
        { id: 8, title: "Digital Logic and Computer Design", author: "M. Morris Mano", isbn: "9780000002075", category: "Electronics (ECE)", total: 4, available: 4 },
        { id: 9, title: "Microelectronic Circuits", author: "Adel S. Sedra", isbn: "9780000002082", category: "Electronics (ECE)", total: 2, available: 2 },
        { id: 10, title: "Electronic Devices and Circuit Theory", author: "Robert L. Boylestad", isbn: "9780000002099", category: "Electronics (ECE)", total: 3, available: 3 },
        { id: 11, title: "Engineering Thermodynamics", author: "P. K. Nag", isbn: "9780000002105", category: "Mechanical Engineering", total: 4, available: 4 },
        { id: 12, title: "Fluid Mechanics", author: "Frank M. White", isbn: "9780000002112", category: "Mechanical Engineering", total: 3, available: 3 },
        { id: 13, title: "Strength of Materials", author: "R. K. Bansal", isbn: "9780000002129", category: "Mechanical Engineering", total: 3, available: 3 },
        { id: 14, title: "Theory of Machines", author: "S. S. Rattan", isbn: "9780000002136", category: "Mechanical Engineering", total: 2, available: 2 },
        { id: 15, title: "Structural Analysis", author: "R. C. Hibbeler", isbn: "9780000002143", category: "Civil Engineering", total: 3, available: 3 },
        { id: 16, title: "Surveying Vol. 1", author: "B. C. Punmia", isbn: "9780000002150", category: "Civil Engineering", total: 3, available: 3 },
        { id: 17, title: "Soil Mechanics and Foundations", author: "K. R. Arora", isbn: "9780000002167", category: "Civil Engineering", total: 2, available: 2 },
        { id: 18, title: "Concrete Technology", author: "M. S. Shetty", isbn: "9780000002174", category: "Civil Engineering", total: 3, available: 3 },
        { id: 19, title: "Fundamentals of Electric Circuits", author: "Charles K. Alexander", isbn: "9780000002181", category: "Electrical (EEE)", total: 4, available: 4 },
        { id: 20, title: "Modern Control Engineering", author: "Katsuhiko Ogata", isbn: "9780000002198", category: "Electrical (EEE)", total: 2, available: 2 },
        { id: 21, title: "Electric Machinery", author: "A. E. Fitzgerald", isbn: "9780000002204", category: "Electrical (EEE)", total: 2, available: 2 },
        { id: 22, title: "Power System Analysis", author: "John J. Grainger", isbn: "9780000002211", category: "Electrical (EEE)", total: 3, available: 3 },
        { id: 23, title: "Higher Engineering Mathematics", author: "B. S. Grewal", isbn: "9780000002228", category: "Maths & Physics", total: 5, available: 5 },
        { id: 24, title: "Discrete Mathematics", author: "Kenneth H. Rosen", isbn: "9780000002235", category: "Maths & Physics", total: 4, available: 4 },
        { id: 25, title: "Linear Algebra", author: "Gilbert Strang", isbn: "9780000002242", category: "Maths & Physics", total: 3, available: 3 },
        { id: 26, title: "Concepts of Modern Physics", author: "Arthur Beiser", isbn: "9780000002259", category: "Maths & Physics", total: 3, available: 3 }
      ],
      loans: [
        { id: 1, bookId: 1, userId: 2, issueDate: isoDateOffset(-4), dueDate: isoDateOffset(10), returnDate: null, status: "ACTIVE" },
        { id: 2, bookId: 2, userId: 2, issueDate: isoDateOffset(-2), dueDate: isoDateOffset(12), returnDate: null, status: "ACTIVE" },
        { id: 3, bookId: 6, userId: 3, issueDate: isoDateOffset(-20), dueDate: isoDateOffset(-6), returnDate: null, status: "ACTIVE" }
      ],
      fines: [],
      reservations: [],
      queries: [
        { id: 1, userId: 2, subject: "Need more copies of Operating System Concepts", message: "Mid-sem exams are starting soon. Could the library add 2 more copies?", status: "OPEN", adminNote: "", date: isoDateOffset(-1) }
      ]
    };
  }

  function loadState() {
    try {
      const raw = localStorage.getItem(STORAGE_KEY);
      return raw ? JSON.parse(raw) : createInitialState();
    } catch {
      return createInitialState();
    }
  }

  function saveState() {
    localStorage.setItem(STORAGE_KEY, JSON.stringify(state));
  }

  const state = loadState();
  let currentUser = null;
  let selectedDept = "";
  let searchKeyword = "";
  let currentView = "catalogue";

  const $ = (id) => document.getElementById(id);
  const esc = (s) => String(s ?? "").replace(/[&<>"']/g, (c) => ({ "&": "&amp;", "<": "&lt;", ">": "&gt;", '"': "&quot;", "'": "&#39;" }[c]));

  function flash(msg, type = "success") {
    const el = $("flashMessage");
    el.textContent = msg;
    el.className = `alert alert-${type}`;
    el.hidden = false;
    setTimeout(() => { el.hidden = true; }, 4500);
  }

  function renderNav() {
    const nav = $("navLinks");
    let html = `<a href="#catalogue" data-view="catalogue" class="${currentView === "catalogue" ? "active" : ""}">Catalogue</a>`;
    if (currentUser && currentUser.role === "USER") {
      html += `
        <a href="#loans" data-view="loans" class="${currentView === "loans" ? "active" : ""}">My Loans</a>
        <a href="#reservations" data-view="reservations" class="${currentView === "reservations" ? "active" : ""}">My Reservations</a>
        <a href="#fines" data-view="fines" class="${currentView === "fines" ? "active" : ""}">My Fines</a>
        <a href="#queries" data-view="queries" class="${currentView === "queries" ? "active" : ""}">Contact</a>
      `;
    }
    if (currentUser && currentUser.role === "ADMIN") {
      html += `<a href="#admin" data-view="admin" class="${currentView === "admin" ? "active" : ""}">Admin Dashboard</a>`;
    }
    if (!currentUser) {
      html += `
        <a href="#login" data-view="login">Login</a>
        <a href="#register" data-view="register" class="btn btn-primary btn-sm">Register</a>
      `;
    } else {
      html += `
        <span class="nav-user">${esc(currentUser.username)}</span>
        <button type="button" id="logoutBtn" class="btn btn-secondary btn-sm">Logout</button>
      `;
    }
    nav.innerHTML = html;
    const logoutBtn = $("logoutBtn");
    if (logoutBtn) {
      logoutBtn.addEventListener("click", () => {
        currentUser = null;
        flash("Signed out successfully.");
        navigate("catalogue");
      });
    }
    $("demoBanner").hidden = Boolean(currentUser);
  }

  function navigate(view) {
    if (view === "admin" && (!currentUser || currentUser.role !== "ADMIN")) {
      flash("Admin access required.", "error");
      view = "login";
    }
    if (["loans", "reservations", "fines", "queries"].includes(view) && (!currentUser || currentUser.role !== "USER")) {
      flash("Please sign in as a student first.", "error");
      view = "login";
    }
    currentView = view;
    document.querySelectorAll(".view").forEach((v) => { v.hidden = true; });
    $("view-" + view).hidden = false;
    renderNav();
    if (view === "catalogue") renderCatalogue();
    if (view === "loans") renderMyLoans();
    if (view === "reservations") renderMyReservations();
    if (view === "fines") renderMyFines();
    if (view === "queries") renderMyQueries();
    if (view === "admin") renderAdmin();
  }

  function renderDeptChips() {
    const chips = $("departmentChips");
    const catSelect = $("bCat");
    chips.innerHTML = `<button type="button" class="chip ${selectedDept === "" ? "active" : ""}" data-dept="">All Departments</button>` +
      DEPARTMENTS.map((d) => `<button type="button" class="chip ${selectedDept === d ? "active" : ""}" data-dept="${esc(d)}">${esc(d)}</button>`).join("");
    chips.querySelectorAll(".chip").forEach((btn) => {
      btn.addEventListener("click", () => {
        selectedDept = btn.dataset.dept;
        renderCatalogue();
      });
    });
    catSelect.innerHTML = DEPARTMENTS.map((d) => `<option value="${esc(d)}">${esc(d)}</option>`).join("");
  }

  function renderCatalogue() {
    renderDeptChips();
    const kw = searchKeyword.toLowerCase();
    const list = state.books.filter((b) =>
      (!selectedDept || b.category === selectedDept) &&
      (!kw || b.title.toLowerCase().includes(kw) || b.author.toLowerCase().includes(kw))
    );
    $("catalogCount").textContent = `${list.length} textbook(s) found`;
    const body = $("catalogBody");
    if (list.length === 0) {
      body.innerHTML = `<tr><td colspan="5" class="muted" style="text-align:center">No textbooks match your search.</td></tr>`;
      return;
    }
    body.innerHTML = list.map((b) => {
      const availBadge = b.available > 0
        ? `<span class="badge badge-ok">${b.available} of ${b.total} available</span>`
        : `<span class="badge badge-warn">All copies issued</span>`;
      let actionHtml = `<button class="btn btn-secondary btn-sm" data-view-login="1">Sign in</button>`;
      if (currentUser && currentUser.role === "USER") {
        const hasLoan = state.loans.some((l) => l.bookId === b.id && l.userId === currentUser.id && l.status === "ACTIVE");
        const hasRes = state.reservations.some((r) => r.bookId === b.id && r.userId === currentUser.id && ["WAITING", "READY"].includes(r.status));
        const hasReady = state.reservations.some((r) => r.bookId === b.id && r.userId === currentUser.id && r.status === "READY");
        if (hasLoan) {
          actionHtml = `<span class="badge badge-info">Issued to you</span>`;
        } else if (hasReady) {
          actionHtml = `<button class="btn btn-primary btn-sm" data-issue="${b.id}">Issue Held Copy</button>`;
        } else if (b.available > 0) {
          actionHtml = `<button class="btn btn-primary btn-sm" data-issue="${b.id}">Issue Book</button>`;
        } else if (hasRes) {
          actionHtml = `<span class="badge badge-info">Reserved</span>`;
        } else {
          actionHtml = `<button class="btn btn-secondary btn-sm" data-reserve="${b.id}">Reserve (Queue)</button>`;
        }
      } else if (currentUser && currentUser.role === "ADMIN") {
        actionHtml = `<span class="muted">Admin view</span>`;
      }
      return `
        <tr>
          <td><strong>${esc(b.title)}</strong><div class="muted" style="font-size:0.78rem">ISBN: ${esc(b.isbn)}</div></td>
          <td>${esc(b.author)}</td>
          <td>${esc(b.category)}</td>
          <td>${availBadge}</td>
          <td>${actionHtml}</td>
        </tr>
      `;
    }).join("");

    body.querySelectorAll("[data-view-login]").forEach((btn) => btn.addEventListener("click", () => navigate("login")));
    body.querySelectorAll("[data-issue]").forEach((btn) => btn.addEventListener("click", () => issueBook(Number(btn.dataset.issue))));
    body.querySelectorAll("[data-reserve]").forEach((btn) => btn.addEventListener("click", () => reserveBook(Number(btn.dataset.reserve))));
  }

  function issueBook(bookId) {
    const today = isoDateOffset(0);
    const activeLoans = state.loans.filter((l) => l.userId === currentUser.id && l.status === "ACTIVE");
    if (activeLoans.length >= MAX_ACTIVE_LOANS) return flash(`Maximum ${MAX_ACTIVE_LOANS} active loans allowed.`, "error");
    if (activeLoans.some((l) => l.bookId === bookId)) return flash("You already have this book issued.", "error");
    if (activeLoans.some((l) => l.dueDate < today)) return flash("Borrowing blocked: please return overdue books first.", "error");
    const unpaid = state.fines.filter((f) => f.userId === currentUser.id && f.status === "UNPAID").reduce((s, f) => s + f.amount, 0);
    if (unpaid > MAX_UNPAID_FINE) return flash(`Borrowing blocked: unpaid fines (₹${unpaid.toFixed(2)}) exceed ₹${MAX_UNPAID_FINE}.`, "error");

    const book = state.books.find((b) => b.id === bookId);
    const readyHold = state.reservations.find((r) => r.bookId === bookId && r.userId === currentUser.id && r.status === "READY");
    if (readyHold) {
      readyHold.status = "FULFILLED";
    } else {
      if (book.available <= 0) return flash("No copies available. Reserve it instead.", "error");
      book.available--;
    }

    state.loans.push({ id: state.nextId++, bookId, userId: currentUser.id, issueDate: today, dueDate: isoDateOffset(LOAN_DAYS), returnDate: null, status: "ACTIVE" });
    saveState();
    flash(`Issued "${book.title}". Due on ${isoDateOffset(LOAN_DAYS)}.`);
    renderCatalogue();
  }

  function reserveBook(bookId) {
    const book = state.books.find((b) => b.id === bookId);
    if (book.available > 0) return flash("Copies are available — issue it directly.", "error");
    state.reservations.push({ id: state.nextId++, bookId, userId: currentUser.id, date: isoDateOffset(0), status: "WAITING" });
    saveState();
    flash(`Reserved "${book.title}" in the FIFO queue.`);
    renderCatalogue();
  }

  function returnLoan(loanId) {
    if (!confirm("Return this book now?")) return;
    const loan = state.loans.find((l) => l.id === loanId && l.userId === currentUser.id);
    if (!loan || loan.status !== "ACTIVE") return;
    const today = isoDateOffset(0);
    loan.status = "RETURNED";
    loan.returnDate = today;

    const book = state.books.find((b) => b.id === loan.bookId);
    const waiting = state.reservations.find((r) => r.bookId === book.id && r.status === "WAITING");
    if (waiting) {
      waiting.status = "READY";
    } else {
      book.available++;
    }

    const overdue = daysBetween(loan.dueDate, today);
    if (overdue > 0) {
      const amount = overdue * FINE_PER_DAY;
      state.fines.push({ id: state.nextId++, loanId: loan.id, bookTitle: book.title, userId: currentUser.id, dueDate: loan.dueDate, returnDate: today, amount, status: "UNPAID" });
      saveState();
      flash(`Returned "${book.title}". Overdue fine of ₹${amount.toFixed(2)} recorded (${overdue} day(s)).`);
    } else {
      saveState();
      flash(`Returned "${book.title}" on time. Thank you!`);
    }
    renderMyLoans();
  }

  function renderMyLoans() {
    const today = isoDateOffset(0);
    const rows = state.loans.filter((l) => l.userId === currentUser.id).slice().reverse();
    $("myLoansBody").innerHTML = rows.length ? rows.map((l) => {
      const b = state.books.find((x) => x.id === l.bookId);
      const isOver = l.status === "ACTIVE" && l.dueDate < today;
      const badge = l.status === "RETURNED"
        ? `<span class="badge badge-ok">Returned</span>`
        : isOver ? `<span class="badge badge-danger">Overdue (${daysBetween(l.dueDate, today)}d)</span>` : `<span class="badge badge-info">Issued</span>`;
      const action = l.status === "ACTIVE" ? `<button class="btn btn-primary btn-sm" data-ret="${l.id}">Return</button>` : "—";
      return `<tr class="${isOver ? "overdue-row" : ""}"><td>${esc(b?.title)}</td><td>${l.issueDate}</td><td>${l.dueDate}</td><td>${l.returnDate || "—"}</td><td>${badge}</td><td>${action}</td></tr>`;
    }).join("") : `<tr><td colspan="6" class="muted" style="text-align:center">No loans yet.</td></tr>`;
    $("myLoansBody").querySelectorAll("[data-ret]").forEach((btn) => btn.addEventListener("click", () => returnLoan(Number(btn.dataset.ret))));
  }

  function renderMyReservations() {
    const rows = state.reservations.filter((r) => r.userId === currentUser.id).slice().reverse();
    $("myReservationsBody").innerHTML = rows.length ? rows.map((r) => {
      const b = state.books.find((x) => x.id === r.bookId);
      const pos = r.status === "WAITING"
        ? "#" + (state.reservations.filter((x) => x.bookId === r.bookId && x.status === "WAITING").findIndex((x) => x.id === r.id) + 1)
        : "—";
      const badgeCls = r.status === "READY" ? "badge-ok" : r.status === "WAITING" ? "badge-warn" : "badge-info";
      const action = ["WAITING", "READY"].includes(r.status)
        ? `<button class="btn btn-danger btn-sm" data-cancel-res="${r.id}">Cancel</button>` : "—";
      return `<tr><td>${esc(b?.title)}</td><td>${r.date}</td><td><span class="badge ${badgeCls}">${r.status}</span></td><td>${pos}</td><td>${action}</td></tr>`;
    }).join("") : `<tr><td colspan="5" class="muted" style="text-align:center">No reservations yet.</td></tr>`;
    $("myReservationsBody").querySelectorAll("[data-cancel-res]").forEach((btn) => {
      btn.addEventListener("click", () => {
        const r = state.reservations.find((x) => x.id === Number(btn.dataset.cancelRes));
        if (!r || !confirm("Cancel this reservation?")) return;
        const wasReady = r.status === "READY";
        r.status = "CANCELLED";
        if (wasReady) {
          const next = state.reservations.find((x) => x.bookId === r.bookId && x.status === "WAITING");
          if (next) next.status = "READY";
          else {
            const b = state.books.find((x) => x.id === r.bookId);
            if (b) b.available++;
          }
        }
        saveState();
        flash("Reservation cancelled.");
        renderMyReservations();
      });
    });
  }

  function renderMyFines() {
    const rows = state.fines.filter((f) => f.userId === currentUser.id).slice().reverse();
    const unpaid = rows.filter((f) => f.status === "UNPAID").reduce((s, f) => s + f.amount, 0);
    $("myUnpaidTotal").textContent = `Unpaid Total: ₹${unpaid.toFixed(2)}`;
    $("myUnpaidTotal").className = `badge ${unpaid > 0 ? "badge-danger" : "badge-ok"}`;
    $("myFinesBody").innerHTML = rows.length ? rows.map((f) =>
      `<tr><td>${esc(f.bookTitle)}</td><td>${f.dueDate}</td><td>${f.returnDate}</td><td>₹${f.amount.toFixed(2)}</td><td><span class="badge ${f.status === "PAID" ? "badge-ok" : "badge-danger"}">${f.status}</span></td></tr>`
    ).join("") : `<tr><td colspan="5" class="muted" style="text-align:center">No fines recorded.</td></tr>`;
  }

  function renderMyQueries() {
    const rows = state.queries.filter((q) => q.userId === currentUser.id).slice().reverse();
    $("myQueriesBody").innerHTML = rows.length ? rows.map((q) =>
      `<tr><td>${q.date}</td><td>${esc(q.subject)}</td><td><span class="badge ${q.status === "RESOLVED" ? "badge-ok" : "badge-warn"}">${q.status}</span></td><td>${esc(q.adminNote || "—")}</td></tr>`
    ).join("") : `<tr><td colspan="4" class="muted" style="text-align:center">No queries submitted yet.</td></tr>`;
  }

  function renderAdmin() {
    const today = isoDateOffset(0);
    const activeLoans = state.loans.filter((l) => l.status === "ACTIVE");
    const overdue = activeLoans.filter((l) => l.dueDate < today);
    const unpaidTotal = state.fines.filter((f) => f.status === "UNPAID").reduce((s, f) => s + f.amount, 0);
    const openQueries = state.queries.filter((q) => q.status === "OPEN").length;
    const memberCount = state.users.filter((u) => u.role === "USER").length;

    $("adminKpis").innerHTML = [
      ["Total Textbooks", state.books.length, ""],
      ["Copies Issued", activeLoans.length, ""],
      ["Overdue Loans", overdue.length, overdue.length ? "kpi-danger" : ""],
      ["Students", memberCount, ""],
      ["Unpaid Fines", `₹${unpaidTotal.toFixed(2)}`, unpaidTotal ? "kpi-danger" : ""],
      ["Open Queries", openQueries, ""]
    ].map(([l, v, cls]) => `<div class="kpi-card ${cls}"><div class="kpi-label">${l}</div><div class="kpi-value">${v}</div></div>`).join("");

    $("adminBooksBody").innerHTML = state.books.map((b) => `
      <tr>
        <td>${esc(b.title)}</td><td>${esc(b.author)}</td><td>${esc(b.isbn)}</td><td>${esc(b.category)}</td>
        <td>${b.available} / ${b.total}</td>
        <td class="actions">
          <button class="btn btn-secondary btn-sm" data-edit="${b.id}">Edit</button>
          <button class="btn btn-danger btn-sm" data-del="${b.id}">Delete</button>
        </td>
      </tr>
    `).join("");

    $("adminBooksBody").querySelectorAll("[data-edit]").forEach((btn) => btn.addEventListener("click", () => {
      const b = state.books.find((x) => x.id === Number(btn.dataset.edit));
      $("editBookId").value = b.id;
      $("bTitle").value = b.title;
      $("bAuthor").value = b.author;
      $("bIsbn").value = b.isbn;
      $("bCat").value = b.category;
      $("bQty").value = b.total;
      $("saveBookBtn").textContent = "Save Changes";
      $("cancelEditBtn").hidden = false;
    }));
    $("adminBooksBody").querySelectorAll("[data-del]").forEach((btn) => btn.addEventListener("click", () => {
      const id = Number(btn.dataset.del);
      if (state.loans.some((l) => l.bookId === id && l.status === "ACTIVE")) return flash("Cannot delete book with active loans.", "error");
      if (state.reservations.some((r) => r.bookId === id && ["WAITING", "READY"].includes(r.status))) return flash("Cannot delete book with active reservations.", "error");
      if (!confirm("Delete this book?")) return;
      state.books = state.books.filter((x) => x.id !== id);
      saveState();
      flash("Book deleted.");
      renderAdmin();
    }));

    $("adminLoansBody").innerHTML = activeLoans.length ? activeLoans.map((l) => {
      const b = state.books.find((x) => x.id === l.bookId);
      const u = state.users.find((x) => x.id === l.userId);
      const od = daysBetween(l.dueDate, today);
      return `<tr class="${od ? "overdue-row" : ""}"><td>${esc(b?.title)}</td><td>${esc(u?.name)}</td><td>${l.issueDate}</td><td>${l.dueDate}</td><td>${od ? od + "d" : "On time"}</td><td>₹${(od * FINE_PER_DAY).toFixed(2)}</td></tr>`;
    }).join("") : `<tr><td colspan="6" class="muted">No active loans.</td></tr>`;

    $("adminMembersBody").innerHTML = state.users.filter((u) => u.role === "USER").map((u) => `
      <tr>
        <td>${esc(u.name)}</td><td>${esc(u.username)}</td><td>${esc(u.email)}</td>
        <td><span class="badge ${u.enabled ? "badge-ok" : "badge-danger"}">${u.enabled ? "Enabled" : "Disabled"}</span></td>
        <td><button class="btn btn-secondary btn-sm" data-toggle="${u.id}">${u.enabled ? "Disable" : "Enable"}</button></td>
      </tr>
    `).join("");
    $("adminMembersBody").querySelectorAll("[data-toggle]").forEach((btn) => btn.addEventListener("click", () => {
      const u = state.users.find((x) => x.id === Number(btn.dataset.toggle));
      u.enabled = !u.enabled;
      saveState();
      flash(`Account ${u.username} ${u.enabled ? "enabled" : "disabled"}.`);
      renderAdmin();
    }));

    $("adminFinesBody").innerHTML = state.fines.length ? state.fines.map((f) => {
      const u = state.users.find((x) => x.id === f.userId);
      const btn = f.status === "UNPAID" ? `<button class="btn btn-primary btn-sm" data-pay="${f.id}">Mark as Paid</button>` : "—";
      return `<tr><td>${esc(u?.name)}</td><td>${esc(f.bookTitle)}</td><td>₹${f.amount.toFixed(2)}</td><td><span class="badge ${f.status === "PAID" ? "badge-ok" : "badge-danger"}">${f.status}</span></td><td>${btn}</td></tr>`;
    }).join("") : `<tr><td colspan="5" class="muted">No fines recorded yet.</td></tr>`;
    $("adminFinesBody").querySelectorAll("[data-pay]").forEach((btn) => btn.addEventListener("click", () => {
      if (!confirm("Mark this fine as paid?")) return;
      const f = state.fines.find((x) => x.id === Number(btn.dataset.pay));
      f.status = "PAID";
      saveState();
      flash("Fine marked as paid.");
      renderAdmin();
    }));

    $("adminQueriesBody").innerHTML = state.queries.length ? state.queries.slice().reverse().map((q) => {
      const u = state.users.find((x) => x.id === q.userId);
      const btn = q.status === "OPEN" ? `<button class="btn btn-primary btn-sm" data-resolve="${q.id}">Resolve</button>` : esc(q.adminNote || "Resolved");
      return `<tr><td>${q.date}</td><td>${esc(u?.name)}</td><td>${esc(q.subject)}</td><td>${esc(q.message)}</td><td><span class="badge ${q.status === "RESOLVED" ? "badge-ok" : "badge-warn"}">${q.status}</span></td><td>${btn}</td></tr>`;
    }).join("") : `<tr><td colspan="6" class="muted">No queries yet.</td></tr>`;
    $("adminQueriesBody").querySelectorAll("[data-resolve]").forEach((btn) => btn.addEventListener("click", () => {
      const q = state.queries.find((x) => x.id === Number(btn.dataset.resolve));
      const note = prompt("Optional admin reply note:", "We have noted your request.");
      if (note === null) return;
      q.status = "RESOLVED";
      q.adminNote = note.trim();
      saveState();
      flash("Query marked as resolved.");
      renderAdmin();
    }));
  }

  // Global event listeners
  document.addEventListener("click", (e) => {
    const link = e.target.closest("[data-view]");
    if (link) {
      e.preventDefault();
      navigate(link.dataset.view);
    }
  });
  $("heroLoginBtn").addEventListener("click", () => navigate("login"));
  $("searchForm").addEventListener("submit", (e) => {
    e.preventDefault();
    searchKeyword = $("searchInput").value.trim();
    renderCatalogue();
  });
  $("resetSearchBtn").addEventListener("click", () => {
    searchKeyword = "";
    selectedDept = "";
    $("searchInput").value = "";
    renderCatalogue();
  });
  $("loginForm").addEventListener("submit", (e) => {
    e.preventDefault();
    const u = $("loginUser").value.trim();
    const p = $("loginPass").value;
    const found = state.users.find((x) => x.username === u && x.password === p);
    if (!found) return flash("Invalid username or password.", "error");
    if (!found.enabled) return flash("Account disabled, contact the library.", "error");
    currentUser = found;
    $("loginPass").value = "";
    flash(`Welcome back, ${found.name}!`);
    navigate(found.role === "ADMIN" ? "admin" : "catalogue");
  });
  $("registerForm").addEventListener("submit", (e) => {
    e.preventDefault();
    const name = $("regName").value.trim();
    const email = $("regEmail").value.trim().toLowerCase();
    const username = $("regUser").value.trim();
    const pass = $("regPass").value;
    const confirmPass = $("regConfirm").value;
    if (!/^(?=.*[A-Za-z])(?=.*\d).{8,}$/.test(pass)) return flash("Password must be 8+ chars with a letter and a digit.", "error");
    if (pass !== confirmPass) return flash("Passwords do not match.", "error");
    if (state.users.some((u) => u.username === username || u.email === email)) return flash("Username or email already exists.", "error");
    state.users.push({ id: state.nextId++, name, email, username, password: pass, role: "USER", enabled: true });
    saveState();
    flash("Registration successful! Please sign in.");
    navigate("login");
  });
  $("queryForm").addEventListener("submit", (e) => {
    e.preventDefault();
    state.queries.push({ id: state.nextId++, userId: currentUser.id, subject: $("qSubject").value.trim(), message: $("qMessage").value.trim(), status: "OPEN", adminNote: "", date: isoDateOffset(0) });
    saveState();
    $("queryForm").reset();
    flash("Query submitted to the library.");
    renderMyQueries();
  });
  $("adminTabs").addEventListener("click", (e) => {
    const btn = e.target.closest("[data-tab]");
    if (!btn) return;
    $("adminTabs").querySelectorAll(".chip").forEach((c) => c.classList.remove("active"));
    btn.classList.add("active");
    document.querySelectorAll(".admin-tab").forEach((t) => { t.hidden = true; });
    $("admin-tab-" + btn.dataset.tab).hidden = false;
  });
  $("adminBookForm").addEventListener("submit", (e) => {
    e.preventDefault();
    const id = $("editBookId").value ? Number($("editBookId").value) : null;
    const title = $("bTitle").value.trim();
    const author = $("bAuthor").value.trim();
    const isbn = $("bIsbn").value.trim();
    const category = $("bCat").value;
    const total = Number($("bQty").value);
    if (id) {
      const b = state.books.find((x) => x.id === id);
      const issued = state.loans.filter((l) => l.bookId === id && l.status === "ACTIVE").length;
      if (total < issued) return flash(`Cannot reduce below ${issued} issued copies.`, "error");
      const delta = total - b.total;
      b.title = title; b.author = author; b.isbn = isbn; b.category = category;
      b.total = total; b.available += delta;
      flash("Book updated.");
    } else {
      state.books.push({ id: state.nextId++, title, author, isbn, category, total, available: total });
      flash("Book added.");
    }
    $("editBookId").value = "";
    $("adminBookForm").reset();
    $("saveBookBtn").textContent = "Add Book";
    $("cancelEditBtn").hidden = true;
    saveState();
    renderAdmin();
  });
  $("cancelEditBtn").addEventListener("click", () => {
    $("editBookId").value = "";
    $("adminBookForm").reset();
    $("saveBookBtn").textContent = "Add Book";
    $("cancelEditBtn").hidden = true;
  });

  // Boot
  renderNav();
  renderCatalogue();
})();
