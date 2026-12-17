const API = window.location.origin + "/api";

let currentCategory = "all";

/* ---------------------------------------------------------------- init */
document.addEventListener("DOMContentLoaded", () => {
    // Set min date to today for date inputs
    const today = new Date().toISOString().split("T")[0];
    document.getElementById("checkIn").min = today;
    document.getElementById("checkOut").min = today;

    // Navigation
    document.querySelectorAll(".nav-link").forEach(link => {
        link.addEventListener("click", (e) => {
            e.preventDefault();
            document.querySelectorAll(".nav-link").forEach(l => l.classList.remove("active"));
            link.classList.add("active");
            document.querySelectorAll(".page").forEach(p => p.classList.remove("active"));
            const target = document.getElementById(link.dataset.nav);
            if (target) target.classList.add("active");
            const name = link.dataset.nav;
            if (name === "dashboard") loadDashboard();
            if (name === "rooms") loadRooms();
            if (name === "reservations") loadReservations();
        });
    });

    // Room category filters
    document.querySelectorAll(".filter-btn").forEach(btn => {
        btn.addEventListener("click", () => {
            document.querySelectorAll(".filter-btn").forEach(b => b.classList.remove("active"));
            btn.classList.add("active");
            currentCategory = btn.dataset.category;
            loadRooms();
        });
    });

    // Room number -> type hint
    const roomInput = document.getElementById("roomNumber");
    const hint = document.getElementById("roomTypeHint");
    roomInput.addEventListener("input", () => {
        fetchRoomTypeHint(roomInput.value, hint);
    });

    // Booking form
    document.getElementById("bookForm").addEventListener("submit", handleBook);

    // Initial load
    loadDashboard();
    loadRooms();
    loadReservations();
    setInterval(loadDashboard, 30000);
    setInterval(loadReservations, 30000);
});

/* ---------------------------------------------------------------- fetch helpers */
async function json(path, opts = {}) {
    const res = await fetch(API + path, {
        headers: { "Content-Type": "application/json", ...(opts.headers || {}) },
        ...opts
    });
    const text = await res.text();
    let data = null;
    try { data = text ? JSON.parse(text) : null; } catch (_) {}
    if (!res.ok) throw new Error(data && data.error ? data.error : "Request failed (" + res.status + ")");
    return data;
}

/* ---------------------------------------------------------------- dashboard */
async function loadDashboard() {
    try {
        const stats = await json("/api/stats");
        setText("statTotalRooms", stats.totalRooms);
        setText("statOccupied", stats.occupied);
        setText("statAvailable", stats.available);
        setText("statOccupancy", stats.occupancyRate.toFixed(1) + "%");
        setText("statReservations", stats.activeReservations);
        setText("statRevenue", "$" + stats.totalRevenue.toFixed(2));
        setChip("online");
    } catch (e) {
        setChip("offline");
        console.error("dashboard", e);
    }
}

/* ---------------------------------------------------------------- rooms */
async function loadRooms() {
    try {
        const rooms = await json("/api/rooms");
        const grid = document.getElementById("roomGrid");
        const empty = document.getElementById("roomEmpty");
        grid.innerHTML = "";
        let shown = 0;
        for (const room of rooms) {
            if (currentCategory !== "all" && room.roomType.toLowerCase() !== currentCategory.toLowerCase()) continue;
            const card = document.createElement("div");
            card.className = "room-card " + (room.reserved ? "occupied" : "available");
            card.innerHTML = `
                <div class="room-number">Room ${room.roomNumber}</div>
                <div class="room-type">${room.roomType}</div>
                <div class="room-status ${room.reserved ? "occupied" : "available"}">
                    ${room.reserved ? "Occupied &mdash; " + escapeHtml(room.customerName) : "Available"}
                </div>
            `;
            grid.appendChild(card);
            shown++;
        }
        empty.style.display = shown === 0 ? "block" : "none";
    } catch (e) {
        console.error("rooms", e);
    }
}

async function fetchRoomTypeHint(roomNumberStr, hintEl) {
    if (!roomNumberStr) { hintEl.textContent = ""; return; }
    try {
        const rooms = await json("/api/rooms");
        const room = rooms.find(r => r.roomNumber == roomNumberStr);
        if (room) {
            hintEl.textContent = room.reserved
                ? room.roomType + " &mdash; occupied by " + escapeHtml(room.customerName)
                : room.roomType + " &mdash; available";
            hintEl.style.color = room.reserved ? "#dc2626" : "#16a34a";
        } else {
            hintEl.textContent = "Room not found";
            hintEl.style.color = "#6b7280";
        }
    } catch (_) {
        hintEl.textContent = "";
    }
}

/* ---------------------------------------------------------------- book */
async function handleBook(e) {
    e.preventDefault();
    const btn = document.getElementById("bookBtn");
    const result = document.getElementById("bookResult");
    const name = document.getElementById("name").value.trim();
    const roomNumber = parseInt(document.getElementById("roomNumber").value, 10);
    const checkIn = document.getElementById("checkIn").value;
    const checkOut = document.getElementById("checkOut").value;
    const paymentMethod = document.getElementById("paymentMethod").value;

    btn.disabled = true;
    btn.textContent = "Processing&hellip;";
    result.style.display = "none";

    try {
        const created = await json("/api/reservations", {
            method: "POST",
            body: JSON.stringify({ customerName: name, roomNumber, checkIn, checkOut, paymentMethod })
        });
        showResult(result, true, `
            <div style="font-weight:700;color:#166534;">Booking confirmed!</div>
            <div style="margin-top:0.5rem;">
                <div><b>Booking ID:</b> <span style="font-family:monospace;">${escapeHtml(created.bookingId)}</span></div>
                <div><b>Customer:</b> ${escapeHtml(created.customerName)}</div>
                <div><b>Room:</b> ${created.roomNumber} (${escapeHtml(created.roomType)})</div>
                <div><b>Stay:</b> ${escapeHtml(created.checkIn)} to ${escapeHtml(created.checkOut)} (${created.nights} night${created.nights !== 1 ? "s" : ""})</div>
                <div><b>Total Paid:</b> $${created.totalAmount.toFixed(2)}</div>
                <div><b>Payment:</b> ${escapeHtml(created.paymentMethod)} (simulated)</div>
                <div><b>Status:</b> PAID</div>
            </div>
        `);
    } catch (err) {
        showResult(result, false, `<div style="color:#991b1b;">Booking failed: ${escapeHtml(err.message)}</div>`);
    } finally {
        btn.disabled = false;
        btn.textContent = "Check Price &amp; Book";
    }
}

function showResult(el, success, html) {
    el.innerHTML = html;
    el.className = "result-box " + (success ? "result-success" : "result-error");
    el.style.display = "block";
    el.scrollIntoView({ behavior: "smooth", block: "nearest" });
}

/* ---------------------------------------------------------------- reservations */
async function loadReservations() {
    try {
        const reservations = await json("/api/reservations");
        const tbody = document.getElementById("resTableBody");
        const empty = document.getElementById("resEmpty");
        const table = document.getElementById("resTable");
        tbody.innerHTML = "";
        if (!reservations || reservations.length === 0) {
            table.style.display = "none";
            empty.style.display = "block";
            return;
        }
        table.style.display = "table";
        empty.style.display = "none";
        for (const r of reservations) {
            const tr = document.createElement("tr");
            tr.innerHTML = `
                <td><span class="booking-id">${escapeHtml(r.bookingId)}</span></td>
                <td>${escapeHtml(r.customerName)}</td>
                <td>${r.roomNumber}</td>
                <td>${escapeHtml(r.roomType)}</td>
                <td>${escapeHtml(r.checkIn)}</td>
                <td>${escapeHtml(r.checkOut)}</td>
                <td>${r.nights}</td>
                <td>$${r.totalAmount.toFixed(2)}</td>
                <td><span class="status-badge status-paid">${escapeHtml(r.paymentStatus)}</span></td>
                <td>
                    <button class="btn btn-danger" style="padding:0.35rem 0.7rem;font-size:0.8rem;" onclick="cancelBooking('${escapeJs(r.customerName)}')">Cancel</button>
                </td>
            `;
            tbody.appendChild(tr);
        }
    } catch (e) {
        console.error("reservations", e);
    }
}

async function cancelBooking(customerName) {
    if (!confirm("Cancel reservation for " + customerName + "?")) return;
    try {
        await json("/api/reservations/cancel", {
            method: "POST",
            body: JSON.stringify({ customerName })
        });
        showToast("Reservation cancelled. Room released.");
        loadReservations();
        loadDashboard();
        loadRooms();
    } catch (err) {
        alert("Cancellation failed: " + err.message);
    }
}

/* ---------------------------------------------------------------- utils */
function setText(id, val) {
    const el = document.getElementById(id);
    if (el) el.textContent = val;
}

function setChip(state) {
    const el = document.getElementById("statusChip");
    if (!el) return;
    if (state === "online") { el.textContent = "API online"; el.style.background = "#dcfce7"; el.style.color = "#166534"; }
    else { el.textContent = "API offline"; el.style.background = "#fee2e2"; el.style.color = "#991b1b"; }
}

function escapeHtml(text) {
    if (text == null) return "";
    return String(text)
        .replace(/&/g, "&amp;")
        .replace(/</g, "&lt;")
        .replace(/>/g, "&gt;")
        .replace(/"/g, "&quot;")
        .replace(/'/g, "&#039;");
}

function escapeJs(text) {
    return String(text == null ? "" : text).replace(/\\/g, "\\\\").replace(/'/g, "\\'");
}

function showToast(msg) {
    const toast = document.createElement("div");
    toast.textContent = msg;
    toast.style.cssText = "position:fixed;top:1rem;right:1rem;background:#111827;color:#fff;padding:0.75rem 1rem;border-radius:8px;box-shadow:var(--shadow);z-index:1000;font-size:0.9rem;";
    document.body.appendChild(toast);
    setTimeout(() => toast.remove(), 2500);
}
