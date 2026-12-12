const TZ = "America/Bogota";
const $ = (s, raiz = document) => raiz.querySelector(s);
const $$ = (s, raiz = document) => [...raiz.querySelectorAll(s)];

const sesion = {
  get token() { try { return localStorage.getItem("pos.token"); } catch { return null; } },
  get datos() { try { return JSON.parse(localStorage.getItem("pos.sesion") || "null"); } catch { return null; } },
  guardar(r) { try { localStorage.setItem("pos.token", r.token); localStorage.setItem("pos.sesion", JSON.stringify(r)); } catch {} },
  cerrar() { try { localStorage.removeItem("pos.token"); localStorage.removeItem("pos.sesion"); } catch {} },
};

async function api(ruta, opciones = {}) {
  const headers = { "Content-Type": "application/json" };
  if (sesion.token) headers.Authorization = `Bearer ${sesion.token}`;
  const resp = await fetch(ruta, { ...opciones, headers });
  if (resp.status === 401 && !ruta.startsWith("/api/auth")) { sesion.cerrar(); location.href = "/"; throw new Error("Sesión expirada"); }
  if (resp.status === 204) return null;
  const cuerpo = await resp.json().catch(() => ({}));
  if (!resp.ok) {
    const campos = cuerpo.campos ? " (" + Object.entries(cuerpo.campos).map(([k, v]) => `${k}: ${v}`).join(", ") + ")" : "";
    throw new Error((cuerpo.detail || `Error ${resp.status}`) + campos);
  }
  return cuerpo;
}

function avisar(msg, error = false) {
  let el = $("#aviso");
  if (!el) { el = document.createElement("div"); el.id = "aviso"; document.body.appendChild(el); }
  el.textContent = msg;
  el.className = "aviso" + (error ? " error" : "");
  clearTimeout(avisar.t);
  avisar.t = setTimeout(() => el.classList.add("oculto"), 4500);
}

const esc = (t) => String(t ?? "").replace(/[&<>"']/g, (c) => ({ "&": "&amp;", "<": "&lt;", ">": "&gt;", '"': "&quot;", "'": "&#39;" }[c]));
const datosForm = (f) => Object.fromEntries(new FormData(f).entries());
const hoyISO = () => new Date().toLocaleDateString("en-CA", { timeZone: TZ });
const sumarDias = (iso, n) => { const d = new Date(iso + "T12:00:00"); d.setDate(d.getDate() + n); return d.toISOString().slice(0, 10); };
const pesos = (v) => Number(v ?? 0).toLocaleString("es-CO", { style: "currency", currency: "COP", maximumFractionDigits: 0 });
const fechaHora = (iso) => iso ? new Date(iso.slice(0, 19)).toLocaleString("es-CO", { day: "2-digit", month: "short", hour: "2-digit", minute: "2-digit" }) : "—";
const fecha = (iso) => iso ? new Date(iso + "T12:00:00").toLocaleDateString("es-CO", { day: "2-digit", month: "short", year: "numeric" }) : "—";
