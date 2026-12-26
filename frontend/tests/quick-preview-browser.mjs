// Run after `BACKEND_URL=http://127.0.0.1:18081 npm run build`:
// node tests/quick-preview-browser.mjs
// Uses an isolated mock API and headless Chrome. No application data or email is touched.
import assert from "node:assert/strict";
import { spawn } from "node:child_process";
import { readFileSync } from "node:fs";
import { createServer } from "node:http";
import { setTimeout as delay } from "node:timers/promises";

const statuses = ["PENDING", "DELAYED", "APPROVED", "REJECTED"];
const kinds = ["material", "event-support", "archived-files", "copying"];
const state = new Map(kinds.map((kind) => [kind, [...statuses]]));
let posts = 0;
const now = "2026-12-26T02:00:00Z";
const manifest = JSON.parse(readFileSync(new URL("../.next/routes-manifest.json", import.meta.url), "utf8"));
assert.equal(manifest.rewrites.afterFiles.find((route) => route.source === "/api/:path*")?.destination,
  "http://127.0.0.1:18081/api/:path*", "Refusing to run: build Next.js with BACKEND_URL=http://127.0.0.1:18081 first.");
const answers = {
  "event-support": { eventType: "Workshop", eventPurpose: "Browser smoke test", eventDate: "2027-02-01", eventTime: "09:00", eventVenue: "PSE hall", eventParticipants: "30", transportNeeded: "Yes", destination: "Campus", letterProcess: ["Appreciation Letter"] },
  "archived-files": { requestType: "Doc. IN", fileTitle: "Smoke test file", filingType: "Examination", academicYear: "2026–2027", boxCount: "2", storingDate: "2026-12-26T09:00" },
  copying: { role: "Teacher", section: "SoB", documentType: "Smoke test handout / Teacher", originalPapers: "2", oneSidedPapers: "10", twoSidedPapers: "5" },
};
function json(res, body) { res.writeHead(200, { "Content-Type": "application/json" }); res.end(JSON.stringify(body)); }
function materialRow(id) { return { id, requester_name: `Requester ${id}`, requester_email: `requester${id}@example.test`, you_are: "Teacher", section: "SoB", status: state.get("material")[id - 1], created_at: now, item_count: 1 }; }
function serviceRow(kind, id) { return { id, service_code: kind, requester_name: `Requester ${id}`, requester_email: `requester${id}@example.test`, summary: `${kind} #${id}`, status: state.get(kind)[id - 1], created_at: now, decided_at: id > 2 ? now : null, answers: JSON.stringify(answers[kind]) }; }

const api = createServer(async (req, res) => {
  const url = new URL(req.url, "http://localhost");
  const path = url.pathname;
  if (path === "/api/auth/me") return json(res, { id: 1, fullName: "Test Admin", email: "admin@example.test", role: "ADMIN", mustChangePassword: false });
  if (path === "/api/admin/dashboard/summary") return json(res, { pending: 1, delayed: 1, approved: 1, rejected: 1, lowStock: 0 });
  if (path === "/api/admin/materials") return json(res, []);
  if (path === "/api/admin/materials/movements") return json(res, [{ id: 1, material_id: 1, material_name: "Marker", unit: "box", movement_type: "REQUEST_APPROVED", quantity_change: -2, quantity_before: 10, quantity_after: 8, reason: null, request_id: 1, created_at: now }]);
  if (path === "/api/admin/archive/movements") return json(res, [{ id: 1, action: "IN", request_id: 1, occurred_at: now, reference: "TEST-1", title: "Smoke test file", location: "OBK1-015", actor_name: "Test Admin" }]);
  if (path === "/api/admin/material-requests/email-settings") return json(res, { mode: "LOG", testMode: false, testRecipient: "" });
  if (path === "/api/admin/material-requests") return json(res, [1, 2, 3, 4].map(materialRow));
  const material = path.match(/^\/api\/admin\/material-requests\/(\d+)(?:\/(approve|delay|reject))?$/);
  if (material) {
    const id = Number(material[1]);
    if (req.method === "POST") { posts++; state.get("material")[id - 1] = { approve: "APPROVED", delay: "DELAYED", reject: "REJECTED" }[material[2]]; res.writeHead(204); return res.end(); }
    return json(res, { ...materialRow(id), items: [{ id: 1, material_name: "Marker", unit: "box", quantity: 2, current_stock: 10, shortage: 0 }], pickup_at: id === 3 ? "2027-02-01T02:00:00Z" : null, approval_instructions: null, delay_reason: id === 2 ? "Awaiting supply" : null, expected_availability: id === 2 ? "2027-02-01" : null, rejection_reason: id === 4 ? "Unavailable" : null, decided_at: id > 2 ? now : null, email: id > 2 ? [{ id, notification_type: "DECISION", status: "SENT", sent_at: now, last_error: null }] : [] });
  }
  const form = path.match(/^\/api\/service-requests\/(event-support|archived-files|copying)\/form$/);
  if (form) return json(res, { code: form[1], title: form[1], description: "", sections: [] });
  const analytics = path.match(/^\/api\/admin\/services\/(event-support|archived-files|copying)\/analytics$/);
  if (analytics) return json(res, { upcoming: analytics[1] === "event-support" ? [{ id: 3, event_date: "2027-02-01", venue: "PSE hall", summary: "Workshop" }] : [], documents: [], quantities: { originals: 2, single_sided: 10, double_sided: 5 } });
  const service = path.match(/^\/api\/admin\/services\/(event-support|archived-files|copying)(?:\/(\d+)(?:\/decision)?)?(?:\/summary)?$/);
  if (service) {
    const kind = service[1];
    if (path.endsWith("/summary")) return json(res, { total: 4, pending: 1, approved: 1, rejected: 1 });
    if (!service[2]) return json(res, [1, 2, 3, 4].map((id) => serviceRow(kind, id)).filter((row) => !url.searchParams.get("status") || row.status === url.searchParams.get("status")));
    const id = Number(service[2]);
    if (req.method === "POST") { posts++; let body = ""; for await (const chunk of req) body += chunk; state.get(kind)[id - 1] = JSON.parse(body).status; res.writeHead(204); return res.end(); }
    return json(res, { ...serviceRow(kind, id), answers: answers[kind], decision_reason: id === 4 ? "Unavailable" : null, decided_by_name: id > 2 ? "Test Admin" : null, history: [], notifications: id > 2 ? [{ id, status: "SENT", attempt_count: 1, provider_message_id: "mock", last_error: null, sent_at: now }] : [] });
  }
  res.writeHead(404); res.end();
});

const children = [];
let socket;
let nextId = 0;
const pending = new Map();
function call(method, params = {}) { return new Promise((resolve, reject) => { const id = ++nextId; pending.set(id, { resolve, reject }); socket.send(JSON.stringify({ id, method, params })); }); }
async function evaluate(expression) {
  const result = await call("Runtime.evaluate", { expression, returnByValue: true, awaitPromise: true });
  if (result.exceptionDetails) throw Error(result.exceptionDetails.text);
  return result.result.value;
}
async function waitFor(expression, timeout = 8000) {
  const end = Date.now() + timeout;
  while (Date.now() < end) { if (await evaluate(expression)) return; await delay(50); }
  throw Error(`Timed out waiting for ${expression}`);
}
async function navigate(path, ready = "document.querySelectorAll('tbody tr').length === 4") {
  await call("Page.navigate", { url: `http://127.0.0.1:3100${path}` });
  await waitFor(`location.pathname === ${JSON.stringify(path)} && (${ready})`);
}
async function moveTo(selector) {
  const point = await evaluate(`(() => { const element = document.querySelector(${JSON.stringify(selector)}); element.scrollIntoView({block:'center',inline:'nearest'}); const r = element.getBoundingClientRect(); return { x: r.left + r.width / 2, y: r.top + r.height / 2 }; })()`);
  await call("Input.dispatchMouseEvent", { type: "mouseMoved", x: point.x, y: point.y });
}
async function open(id) {
  await moveTo(`tbody tr:nth-child(${id}) a[aria-haspopup="dialog"]`);
  try { await waitFor(`document.querySelectorAll('.quick-request-preview').length === 1 && document.querySelector('.quick-request-preview').textContent.includes('Request #${id}')`, 1500); }
  catch (failure) { console.error("Preview debug:", await evaluate(`(() => { const a = document.querySelector('tbody tr:nth-child(${id}) a[aria-haspopup="dialog"]'); const r = a.getBoundingClientRect(); return { path: location.pathname, id: ${id}, rect: {x:r.x,y:r.y,width:r.width,height:r.height}, hovered: a.matches(':hover'), panels: [...document.querySelectorAll('.quick-request-preview')].map(x => x.textContent.slice(0,80)), hit: document.elementFromPoint(r.x+r.width/2,r.y+r.height/2)?.outerHTML.slice(0,180) }; })()`)); throw failure; }
  await waitFor("document.querySelector('.quick-request-preview').textContent.includes('Email notification')");
  return evaluate("document.querySelector('.quick-request-preview').innerText");
}

try {
  await new Promise((resolve) => api.listen(18081, "127.0.0.1", resolve));
  const next = spawn(process.execPath, ["node_modules/next/dist/bin/next", "start", "-p", "3100"], { cwd: new URL("..", import.meta.url), env: { ...process.env, BACKEND_URL: "http://127.0.0.1:18081" }, stdio: ["ignore", "pipe", "pipe"] });
  let serverLog = "";
  next.stdout.on("data", (chunk) => { serverLog += chunk; });
  next.stderr.on("data", (chunk) => { serverLog += chunk; });
  children.push(next);
  let serverReady = false;
  for (let i = 0; i < 100; i++) {
    try { const response = await fetch("http://127.0.0.1:3100/admin/requests"); if (response.ok) { serverReady = true; break; } } catch { /* wait */ }
    await delay(100);
  }
  assert(serverReady, `Next.js did not start: ${serverLog}`);
  const chrome = spawn("google-chrome", ["--headless=new", "--no-sandbox", "--disable-gpu", "--remote-debugging-port=9223", "--user-data-dir=/tmp/sob-preview-chrome", "--window-size=1440,900", "about:blank"], { stdio: "ignore" });
  children.push(chrome);
  let target;
  for (let i = 0; i < 100; i++) {
    try { target = await (await fetch("http://127.0.0.1:9223/json")).json(); if (target[0]?.webSocketDebuggerUrl) break; } catch { /* wait */ }
    await delay(100);
  }
  assert(target?.[0]?.webSocketDebuggerUrl, "Chrome did not start");
  socket = new WebSocket(target[0].webSocketDebuggerUrl);
  await new Promise((resolve, reject) => { socket.onopen = resolve; socket.onerror = reject; });
  socket.onmessage = ({ data }) => { const message = JSON.parse(data); if (!message.id) return; const task = pending.get(message.id); if (!task) return; pending.delete(message.id); message.error ? task.reject(Error(message.error.message)) : task.resolve(message.result); };
  await call("Page.enable"); await call("Runtime.enable");
  try { await navigate("/admin/requests"); }
  catch (failure) { console.error("Browser page:", await evaluate("document.body?.innerText?.slice(0, 1200)")); console.error("Next.js:", serverLog); throw failure; }
  await moveTo('tbody tr:nth-child(1) a[aria-haspopup="dialog"]');
  await delay(400);
  assert.equal(await evaluate("document.querySelectorAll('.quick-request-preview').length"), 0, "Hover opened before 500ms");
  await delay(170);
  assert.equal(await evaluate("document.querySelectorAll('.quick-request-preview').length"), 1, "Hover did not open");
  const placement = await evaluate("(() => { const a = document.querySelector('tbody tr:first-child a[aria-haspopup=dialog]').getBoundingClientRect(); const p = document.querySelector('.quick-request-preview').getBoundingClientRect(); return { linkLeft: a.left, panelRight: p.right, gap: a.left - p.right }; })()");
  assert(placement.panelRight < placement.linkLeft && placement.gap <= 20, "Preview is not beside View");
  await call("Input.dispatchMouseEvent", { type: "mouseMoved", x: 5, y: 5 });
  await delay(200);
  assert.equal(await evaluate("document.querySelectorAll('.quick-request-preview').length"), 1, "Preview closed before 300ms delay");
  await delay(300);
  assert.equal(await evaluate("document.querySelectorAll('.quick-request-preview').length"), 0, "Preview did not close after delay and fade");
  await moveTo('tbody tr:first-child a[aria-haspopup="dialog"]');
  await delay(200);
  await call("Input.dispatchMouseEvent", { type: "mouseMoved", x: 5, y: 5 });
  await delay(400);
  assert.equal(await evaluate("document.querySelectorAll('.quick-request-preview').length"), 0, "Early hover was not cancelled");
  await open(1);
  await moveTo('tbody tr:nth-child(2) a[aria-haspopup="dialog"]');
  await delay(350);
  assert.equal(await evaluate("document.querySelector('.quick-request-preview')?.textContent.includes('Request #2') ?? false"), false, "Preview switched before 450ms");
  await delay(160);
  assert.equal(await evaluate("document.querySelectorAll('.quick-request-preview').length === 1 && document.querySelector('.quick-request-preview').textContent.includes('Request #2')"), true, "Preview did not switch cleanly");
  for (const kind of kinds) {
    if (kind !== "material") await navigate(`/admin/services/${kind}/requests`);
    for (const id of [1, 2, 3, 4]) {
      const text = await open(id);
      assert(text.includes(`Requester ${id}`), `${kind} shows wrong requester`);
      assert(text.includes(kind === "material" ? "Marker" : kind === "event-support" ? "Browser smoke test" : kind === "archived-files" ? "Smoke test file" : "Smoke test handout"), `${kind} omits details`);
      const actions = await evaluate("[...document.querySelectorAll('.quick-request-preview button')].map(b => b.textContent.trim())");
      assert.equal(actions.includes("Approve"), id === 1 || kind === "material" && id === 2, `${kind} #${id} approval action`);
      assert.equal(actions.includes("Delay"), kind === "material" && id === 1, `${kind} #${id} delay action`);
      assert.equal(actions.includes("Reject"), id === 1 || kind === "material" && id === 2, `${kind} #${id} rejection action`);
      assert.equal(await evaluate("document.querySelectorAll('.quick-request-preview').length"), 1, "More than one preview is open");
    }
  }
  await navigate("/admin/services/copying/requests");
  await open(1);
  await evaluate("[...document.querySelectorAll('.quick-request-preview button')].find(b => b.textContent.trim() === 'Approve').click()");
  assert.equal(posts, 0, "Opening decision submitted the request");
  await waitFor("document.querySelector('dialog')?.open === true");
  await evaluate("[...document.querySelectorAll('dialog button')].find(b => b.textContent.trim() === 'Cancel').click()");
  assert.equal(await evaluate("document.querySelectorAll('.quick-request-preview').length"), 1, "Preview closed with dialog");
  await evaluate("[...document.querySelectorAll('.quick-request-preview button')].find(b => b.textContent.trim() === 'Approve').click()");
  await evaluate("[...document.querySelectorAll('dialog button')].find(b => b.textContent.trim() === 'Confirm').click()");
  await waitFor("document.querySelector('tbody tr:nth-child(1)')?.textContent.includes('Approved')");
  assert.equal(posts, 1, "Confirmed decision did not submit exactly once");
  await evaluate("document.querySelector('tbody tr:first-child a[aria-haspopup=dialog]').click()");
  await waitFor("location.pathname === '/admin/services/copying/1'");
  for (const path of ["/admin", "/admin/material-overview", "/admin/services/event-support", "/admin/services/archived-files", "/admin/services/copying", "/admin/services/archived-files/history", "/admin/services/copying/history", "/admin/stock-history"]) {
    await navigate(path, "document.querySelector('a[aria-haspopup=dialog]') !== null");
    await moveTo('a[aria-haspopup="dialog"]');
    await waitFor("document.querySelector('.quick-request-preview')?.textContent.includes('Email notification') ?? false", 1600);
    if (path.includes("history")) assert.equal(await evaluate("[...document.querySelectorAll('.quick-request-preview button')].some(b => ['Approve','Delay','Reject'].includes(b.textContent.trim()))"), false, `${path} should be read-only`);
  }
  await navigate("/admin/services/event-support/calendar", "document.querySelector('button') !== null");
  for (let i = 0; i < 14; i++) {
    if (await evaluate("document.querySelector('a[aria-haspopup=dialog]') !== null")) break;
    await evaluate("[...document.querySelectorAll('button')].find(b => b.textContent.includes('Next month')).click()");
    await delay(100);
  }
  await waitFor("document.querySelector('a[aria-haspopup=dialog]') !== null");
  await moveTo('a[aria-haspopup="dialog"]');
  await waitFor("document.querySelector('.quick-request-preview')?.textContent.includes('PSE hall') ?? false", 1600);
  const cardCenter = await evaluate("(() => { const r = document.querySelector('.quick-request-preview').getBoundingClientRect(); return {x:r.left+r.width/2,y:r.top+r.height/2}; })()");
  await call("Input.dispatchMouseEvent", { type: "mouseMoved", x: cardCenter.x, y: cardCenter.y });
  await delay(400);
  assert.equal(await evaluate("document.querySelectorAll('.quick-request-preview').length"), 1, "Preview closed while pointer was inside");
  await call("Emulation.setDeviceMetricsOverride", { width: 375, height: 640, deviceScaleFactor: 1, mobile: false });
  await call("Emulation.setEmulatedMedia", { features: [{ name: "prefers-reduced-motion", value: "reduce" }] });
  await navigate("/admin/requests");
  await open(1);
  const mobile = await evaluate("(() => { const r = document.querySelector('.quick-request-preview').getBoundingClientRect(); return { left:r.left, right:r.right, top:r.top, bottom:r.bottom, width:innerWidth, height:innerHeight, duration:getComputedStyle(document.querySelector('.quick-request-preview')).animationDuration }; })()");
  assert(mobile.left >= 11 && mobile.right <= mobile.width - 11 && mobile.top >= 11 && mobile.bottom <= mobile.height - 11, "Preview escaped mobile viewport");
  assert.equal(mobile.duration, "0.001s", "Reduced-motion preference was not respected");
  console.log("Quick preview browser smoke: 4 modules × 4 statuses, timing, placement, singleton, decisions, refresh, View navigation, dashboard, overviews, history, calendar, mobile and reduced motion passed.");
} finally {
  socket?.close();
  for (const child of children) child.kill("SIGTERM");
  api.closeAllConnections(); api.close();
  setTimeout(() => process.exit(process.exitCode ?? 0), 1000).unref();
}
