const yo = sesion.datos;
if (!yo) { location.replace("/"); throw new Error("Sin sesión"); }
const esAdmin = yo.rol === "ADMIN";
const estado = { caja: null, carrito: [], metodo: "EFECTIVO", catalogo: [], categorias: [], itemsEntrada: [], lector: null, controles: null };

$("#titulo").textContent = `${yo.nombre}`;
$$("[data-admin]").forEach((el) => el.classList.toggle("oculto", !esAdmin));
$("#salir").addEventListener("click", () => { sesion.cerrar(); location.href = "/"; });
$$("nav [data-vista]").forEach((b) => b.addEventListener("click", () => mostrar(b.dataset.vista)));

function mostrar(vista) {
  $$("nav [data-vista]").forEach((b) => b.classList.toggle("activa", b.dataset.vista === vista));
  $$(".vista").forEach((v) => v.classList.toggle("oculto", v.id !== `vista-${vista}`));
  if (vista !== "vender") detenerCamara();
  ({ vender: cargarVender, caja: cargarCaja, ventas: cargarVentas, alertas: cargarAlertas, productos: cargarProductos, entradas: cargarEntradas, reportes: cargarReportes, usuarios: cargarUsuarios })[vista]();
}

async function cargarVender() {
  try {
    const [resumen, catalogo] = await Promise.all([api("/api/cajas/actual"), api("/api/productos?soloActivos=true")]);
    estado.caja = resumen?.caja ?? null;
    estado.catalogo = catalogo;
    $("#sin-caja").classList.toggle("oculto", !!estado.caja);
    $("#pos").classList.toggle("oculto", !estado.caja);
    if (estado.caja) $("#codigo").focus();
  } catch (err) { avisar(err.message, true); }
}

$("#codigo").addEventListener("keydown", async (e) => {
  if (e.key !== "Enter") return;
  e.preventDefault();
  const valor = e.target.value.trim();
  if (!valor) return;
  e.target.value = "";
  $("#sugerencias").innerHTML = "";
  await agregarPorCodigo(valor);
});

$("#codigo").addEventListener("input", (e) => {
  const q = e.target.value.trim().toLowerCase();
  if (q.length < 2 || /^\d+$/.test(q)) { $("#sugerencias").innerHTML = ""; return; }
  const hallados = estado.catalogo.filter((p) => p.nombre.toLowerCase().includes(q)).slice(0, 6);
  $("#sugerencias").innerHTML = `<div class="slots">${hallados.map((p) => `<button type="button" data-id="${p.id}">${esc(p.nombre)} · ${pesos(p.precioVenta)}</button>`).join("")}</div>`;
  $$("#sugerencias [data-id]").forEach((b) => b.addEventListener("click", () => {
    agregar(estado.catalogo.find((p) => p.id == b.dataset.id));
    $("#codigo").value = ""; $("#sugerencias").innerHTML = ""; $("#codigo").focus();
  }));
});

async function agregarPorCodigo(codigo) {
  const local = estado.catalogo.find((p) => p.codigoBarras === codigo);
  try { agregar(local ?? (await api(`/api/productos/codigo/${encodeURIComponent(codigo)}`))); }
  catch (err) { avisar(err.message, true); }
}

function agregar(p) {
  if (!p.activo) return avisar(`${p.nombre} está inactivo`, true);
  const linea = estado.carrito.find((l) => l.producto.id === p.id);
  const cantidad = (linea?.cantidad ?? 0) + 1;
  if (cantidad > p.stock) return avisar(`Solo hay ${p.stock} unidad(es) de ${p.nombre}`, true);
  if (linea) linea.cantidad = cantidad; else estado.carrito.push({ producto: p, cantidad: 1 });
  pintarCarrito();
}

function totalCarrito() { return estado.carrito.reduce((s, l) => s + l.cantidad * Number(l.producto.precioVenta), 0); }

function pintarCarrito() {
  $("#carrito").innerHTML = estado.carrito.map((l, i) => `<tr>
    <td>${esc(l.producto.nombre)}<br><span class="ayuda">${esc(l.producto.codigoBarras)}</span></td>
    <td>${pesos(l.producto.precioVenta)}</td>
    <td><input type="number" min="1" max="${l.producto.stock}" value="${l.cantidad}" data-cant="${i}"></td>
    <td>${pesos(l.cantidad * l.producto.precioVenta)}</td>
    <td><button class="mini sec" data-quitar="${i}">✕</button></td></tr>`).join("") || '<tr><td colspan="5" class="ayuda">Escanea un producto para empezar.</td></tr>';
  $$("#carrito [data-cant]").forEach((inp) => inp.addEventListener("change", () => {
    const l = estado.carrito[inp.dataset.cant];
    const n = Math.max(1, Math.min(Number(inp.value) || 1, l.producto.stock));
    l.cantidad = n; pintarCarrito();
  }));
  $$("#carrito [data-quitar]").forEach((b) => b.addEventListener("click", () => { estado.carrito.splice(Number(b.dataset.quitar), 1); pintarCarrito(); }));
  $("#total").textContent = pesos(totalCarrito());
  calcularCambio();
}

$$(".metodos button").forEach((b) => b.addEventListener("click", () => {
  estado.metodo = b.dataset.metodo;
  $$(".metodos button").forEach((x) => x.classList.toggle("sel", x === b));
  $("#campo-recibido").classList.toggle("oculto", estado.metodo !== "EFECTIVO");
  calcularCambio();
}));
$("#recibido").addEventListener("input", calcularCambio);
function calcularCambio() {
  const recibido = Number($("#recibido").value);
  const total = totalCarrito();
  $("#cambio").textContent = estado.metodo === "EFECTIVO" && recibido >= total && total > 0 ? `Cambio: ${pesos(recibido - total)}` : "";
}

$("#btn-vaciar").addEventListener("click", () => { estado.carrito = []; $("#recibido").value = ""; pintarCarrito(); $("#codigo").focus(); });

$("#btn-cobrar").addEventListener("click", async () => {
  if (!estado.carrito.length) return avisar("El carrito está vacío", true);
  const cuerpo = {
    metodoPago: estado.metodo,
    montoRecibido: estado.metodo === "EFECTIVO" && $("#recibido").value ? Number($("#recibido").value) : null,
    items: estado.carrito.map((l) => ({ productoId: l.producto.id, cantidad: l.cantidad })),
  };
  $("#btn-cobrar").disabled = true;
  try {
    const v = await api("/api/ventas", { method: "POST", body: JSON.stringify(cuerpo) });
    $("#ultima").innerHTML = `Venta #${v.id} registrada por ${pesos(v.total)}${v.cambio ? ` · cambio ${pesos(v.cambio)}` : ""}.`;
    avisar("Venta registrada");
    estado.carrito = []; $("#recibido").value = ""; pintarCarrito();
    estado.catalogo = await api("/api/productos?soloActivos=true");
  } catch (err) { avisar(err.message, true); }
  finally { $("#btn-cobrar").disabled = false; $("#codigo").focus(); }
});

$("#btn-camara").addEventListener("click", () => (estado.controles ? detenerCamara() : iniciarCamara()));
async function iniciarCamara() {
  if (typeof ZXingBrowser === "undefined") return avisar("No se pudo cargar el lector de cámara", true);
  estado.lector ||= new ZXingBrowser.BrowserMultiFormatReader();
  $("#video").classList.remove("oculto");
  let ultimo = "", ultimoEn = 0;
  try {
    estado.controles = await estado.lector.decodeFromVideoDevice(undefined, $("#video"), (resultado) => {
      if (!resultado) return;
      const codigo = resultado.getText();
      if (codigo === ultimo && Date.now() - ultimoEn < 2000) return;
      ultimo = codigo; ultimoEn = Date.now();
      agregarPorCodigo(codigo);
    });
    $("#btn-camara").textContent = "Detener";
  } catch (err) { detenerCamara(); avisar("No se pudo usar la cámara: " + err.message, true); }
}
function detenerCamara() {
  estado.controles?.stop();
  estado.controles = null;
  $("#video").classList.add("oculto");
  $("#btn-camara").textContent = "Cámara";
}

async function cargarCaja() {
  try {
    const resumen = await api("/api/cajas/actual");
    estado.caja = resumen?.caja ?? null;
    const panel = $("#panel-caja");
    if (!resumen) {
      panel.innerHTML = `<h2>Abrir caja</h2><form id="form-abrir"><label>Base inicial en efectivo <input name="montoInicial" type="number" min="0" step="100" value="50000" required></label><button>Abrir caja</button></form>`;
      $("#form-abrir").addEventListener("submit", async (e) => {
        e.preventDefault();
        try { await api("/api/cajas/abrir", { method: "POST", body: JSON.stringify({ montoInicial: Number(e.target.montoInicial.value) }) }); avisar("Caja abierta"); cargarCaja(); }
        catch (err) { avisar(err.message, true); }
      });
    } else {
      const c = resumen.caja;
      panel.innerHTML = `<h2>Caja #${c.id} <span class="etiqueta ABIERTA">Abierta</span></h2>
        <p class="ayuda">Abierta ${fechaHora(c.abiertaEn)} con base de ${pesos(c.montoInicial)}</p>
        <table><tbody>
          ${Object.keys(resumen.totalPorMetodo).map((m) => `<tr><td>${m}</td><td>${resumen.ventasPorMetodo[m]} venta(s)</td><td>${pesos(resumen.totalPorMetodo[m])}</td></tr>`).join("")}
          <tr><td>Anuladas</td><td colspan="2">${resumen.anuladas}</td></tr>
          <tr><th>Efectivo esperado</th><th colspan="2">${pesos(resumen.efectivoEsperado)}</th></tr>
        </tbody></table>
        <form id="form-cerrar"><label>Efectivo contado <input name="montoContado" type="number" min="0" step="50" required></label>
        <p id="previa" class="ayuda"></p><button class="peligro">Cerrar caja</button></form>`;
      $("#form-cerrar [name=montoContado]").addEventListener("input", (e) => {
        const dif = Number(e.target.value) - Number(resumen.efectivoEsperado);
        $("#previa").innerHTML = e.target.value === "" ? "" : dif === 0 ? '<span class="positivo">Cuadrada</span>' : `<span class="${dif < 0 ? "negativo" : "positivo"}">${dif < 0 ? "Faltante" : "Sobrante"} de ${pesos(Math.abs(dif))}</span>`;
      });
      $("#form-cerrar").addEventListener("submit", async (e) => {
        e.preventDefault();
        try {
          const r = await api(`/api/cajas/${c.id}/cerrar`, { method: "POST", body: JSON.stringify({ montoContado: Number(e.target.montoContado.value) }) });
          avisar(`Caja cerrada. Diferencia: ${pesos(r.diferencia)}`, Number(r.diferencia) < 0); cargarCaja();
        } catch (err) { avisar(err.message, true); }
      });
    }
    if (esAdmin) {
      const cajas = await api("/api/cajas?limite=30");
      $("#tabla-cajas").innerHTML = cajas.map((c) => `<tr><td>${esc(c.cajero)}</td><td>${fechaHora(c.abiertaEn)}</td><td><span class="etiqueta ${c.estado}">${c.estado}</span></td>
        <td>${c.montoEsperado == null ? "—" : pesos(c.montoEsperado)}</td><td class="${Number(c.diferencia) < 0 ? "negativo" : ""}">${c.diferencia == null ? "—" : pesos(c.diferencia)}</td></tr>`).join("");
    }
  } catch (err) { avisar(err.message, true); }
}

$("#vt-desde").value = hoyISO();
$("#vt-hasta").value = hoyISO();
$("#vt-buscar").addEventListener("click", cargarVentas);
async function cargarVentas() {
  try {
    const ventas = await api(`/api/ventas?desde=${$("#vt-desde").value}&hasta=${$("#vt-hasta").value}`);
    $("#tabla-ventas").innerHTML = ventas.map((v) => `<tr><td>${v.id}</td><td>${fechaHora(v.fecha)}</td><td>${esc(v.cajero)}</td><td>${v.metodoPago}</td>
      <td>${pesos(v.total)}</td><td><span class="etiqueta ${v.estado}">${v.estado}</span></td><td><button class="mini sec" data-venta="${v.id}">Ver</button></td></tr>`).join("") || '<tr><td colspan="7">Sin ventas en el rango.</td></tr>';
    $$("#tabla-ventas [data-venta]").forEach((b) => b.addEventListener("click", () => verVenta(b.dataset.venta)));
  } catch (err) { avisar(err.message, true); }
}

async function verVenta(id) {
  try {
    const v = await api(`/api/ventas/${id}`);
    const panel = $("#detalle-venta");
    panel.classList.remove("oculto");
    panel.innerHTML = `<h2>Venta #${v.id} <span class="etiqueta ${v.estado}">${v.estado}</span></h2>
      <p class="ayuda">${fechaHora(v.fecha)} · ${esc(v.cajero)} · ${v.metodoPago}</p>
      <table><thead><tr><th>Producto</th><th>Cant.</th><th>Precio</th><th>Subtotal</th></tr></thead><tbody>
      ${v.detalles.map((d) => `<tr><td>${esc(d.producto)}</td><td>${d.cantidad}</td><td>${pesos(d.precioUnitario)}</td><td>${pesos(d.subtotal)}</td></tr>`).join("")}
      <tr><th colspan="3">Total</th><th>${pesos(v.total)}</th></tr></tbody></table>
      ${v.estado === "ANULADA" ? `<p>Anulada ${fechaHora(v.anuladaEn)}: ${esc(v.motivoAnulacion)}</p>` : `
      <form id="form-anular" class="fila"><label>Motivo de anulación <input name="motivo" minlength="5" maxlength="200" required></label><button class="peligro">Anular venta</button></form>`}`;
    $("#form-anular")?.addEventListener("submit", async (e) => {
      e.preventDefault();
      try { await api(`/api/ventas/${id}/anular`, { method: "POST", body: JSON.stringify({ motivo: e.target.motivo.value }) }); avisar("Venta anulada y unidades devueltas"); verVenta(id); cargarVentas(); }
      catch (err) { avisar(err.message, true); }
    });
  } catch (err) { avisar(err.message, true); }
}

async function cargarAlertas() {
  try {
    const a = await api("/api/alertas");
    $("#al-titulo-vencer").textContent = `Vencen en los próximos ${a.diasAnticipacion} días`;
    $("#al-stock").innerHTML = a.stockBajo.map((p) => `<tr><td>${esc(p.nombre)}</td><td class="bajo">${p.stock}</td><td>${p.stockMinimo}</td></tr>`).join("") || '<tr><td colspan="3">Todo en orden.</td></tr>';
    $("#al-vencer").innerHTML = a.porVencer.map((p) => `<tr><td>${esc(p.nombre)}</td><td>${fecha(p.fechaVencimiento)}</td><td class="bajo">${p.diasParaVencer}</td><td>${p.stock}</td></tr>`).join("") || '<tr><td colspan="4">Nada por vencer.</td></tr>';
    $("#al-vencidos").innerHTML = a.vencidos.map((p) => `<tr><td>${esc(p.nombre)}</td><td class="negativo">${fecha(p.fechaVencimiento)}</td><td>${p.stock}</td></tr>`).join("") || '<tr><td colspan="3">Ninguno.</td></tr>';
  } catch (err) { avisar(err.message, true); }
}

async function cargarCategorias() {
  estado.categorias = await api("/api/categorias");
  const opciones = estado.categorias.map((c) => `<option value="${c.id}">${esc(c.nombre)}</option>`).join("");
  const filtro = $("#pr-cat").value;
  $("#pr-cat").innerHTML = '<option value="">Todas</option>' + opciones;
  $("#pr-cat").value = filtro;
  $("#form-producto [name=categoriaId]").innerHTML = opciones;
}

async function cargarProductos() {
  try {
    if (!estado.categorias.length) await cargarCategorias();
    const params = new URLSearchParams();
    if ($("#pr-q").value) params.set("q", $("#pr-q").value);
    if ($("#pr-cat").value) params.set("categoriaId", $("#pr-cat").value);
    const lista = await api(`/api/productos?${params}`);
    $("#tabla-productos").innerHTML = lista.map((p) => `<tr>
      <td>${esc(p.codigoBarras)}</td><td>${esc(p.nombre)}${p.activo ? "" : ' <span class="ayuda">(inactivo)</span>'}</td><td>${esc(p.categoria)}</td>
      <td>${pesos(p.precioCompra)}</td><td>${pesos(p.precioVenta)}</td><td>${p.margenPorcentaje}%</td>
      <td class="${p.stockBajo ? "bajo" : ""}">${p.stock}</td><td>${fecha(p.fechaVencimiento)}</td>
      <td><button class="mini sec" data-editar="${p.id}">Editar</button></td></tr>`).join("") || '<tr><td colspan="9">Sin productos.</td></tr>';
    $$("#tabla-productos [data-editar]").forEach((b) => b.addEventListener("click", () => {
      const p = lista.find((x) => x.id == b.dataset.editar);
      const f = $("#form-producto");
      ["id", "codigoBarras", "nombre", "categoriaId", "precioCompra", "precioVenta", "stockMinimo"].forEach((k) => (f[k].value = p[k]));
      f.fechaVencimiento.value = p.fechaVencimiento || ""; f.activo.checked = p.activo;
      $("#titulo-producto").textContent = `Editar ${p.nombre}`;
    }));
  } catch (err) { avisar(err.message, true); }
}
$("#pr-buscar").addEventListener("click", cargarProductos);
$("#pr-q").addEventListener("keydown", (e) => { if (e.key === "Enter") cargarProductos(); });
$("#form-producto").addEventListener("reset", () => { $("#titulo-producto").textContent = "Nuevo producto"; $("#form-producto").id.value = ""; });
$("#form-producto").addEventListener("submit", async (e) => {
  e.preventDefault();
  const f = e.target;
  const cuerpo = {
    codigoBarras: f.codigoBarras.value, nombre: f.nombre.value, categoriaId: Number(f.categoriaId.value),
    precioCompra: Number(f.precioCompra.value), precioVenta: Number(f.precioVenta.value), stockMinimo: Number(f.stockMinimo.value),
    fechaVencimiento: f.fechaVencimiento.value || null, activo: f.activo.checked,
  };
  try {
    await api(f.id.value ? `/api/productos/${f.id.value}` : "/api/productos", { method: f.id.value ? "PUT" : "POST", body: JSON.stringify(cuerpo) });
    avisar("Producto guardado"); f.reset(); cargarProductos();
  } catch (err) { avisar(err.message, true); }
});
$("#btn-cat").addEventListener("click", async () => {
  const nombre = $("#nueva-cat").value.trim();
  if (!nombre) return;
  try { await api("/api/categorias", { method: "POST", body: JSON.stringify({ nombre }) }); $("#nueva-cat").value = ""; await cargarCategorias(); avisar("Categoría creada"); }
  catch (err) { avisar(err.message, true); }
});

async function cargarEntradas() {
  try {
    const [proveedores, productos, entradas] = await Promise.all([
      api("/api/proveedores"), api("/api/productos?soloActivos=true"),
      api(`/api/entradas?desde=${sumarDias(hoyISO(), -30)}&hasta=${hoyISO()}`),
    ]);
    $("#en-proveedor").innerHTML = proveedores.filter((p) => p.activo).map((p) => `<option value="${p.id}">${esc(p.nombre)}</option>`).join("");
    $("#en-producto").innerHTML = productos.map((p) => `<option value="${p.id}" data-costo="${p.precioCompra}">${esc(p.nombre)} (stock ${p.stock})</option>`).join("");
    $("#en-costo").value = $("#en-producto").selectedOptions[0]?.dataset.costo ?? "";
    $("#tabla-entradas").innerHTML = entradas.map((e) => `<tr><td>${fechaHora(e.fecha)}</td><td>${esc(e.producto)}</td><td>${esc(e.proveedor)}</td><td>${e.cantidad}</td><td>${pesos(e.costoUnitario)}</td></tr>`).join("") || '<tr><td colspan="5">Sin entradas.</td></tr>';
    pintarItemsEntrada();
  } catch (err) { avisar(err.message, true); }
}
$("#en-producto").addEventListener("change", (e) => ($("#en-costo").value = e.target.selectedOptions[0]?.dataset.costo ?? ""));
$("#en-agregar").addEventListener("click", () => {
  const opcion = $("#en-producto").selectedOptions[0];
  const cantidad = Number($("#en-cantidad").value);
  if (!opcion || cantidad < 1 || $("#en-costo").value === "") return avisar("Completa producto, cantidad y costo", true);
  estado.itemsEntrada.push({ productoId: Number(opcion.value), nombre: opcion.textContent, cantidad, costoUnitario: Number($("#en-costo").value), fechaVencimiento: $("#en-vence").value || null });
  pintarItemsEntrada();
});
function pintarItemsEntrada() {
  $("#en-items").innerHTML = estado.itemsEntrada.map((i, n) => `<tr><td>${esc(i.nombre)}</td><td>${i.cantidad}</td><td>${pesos(i.costoUnitario)}</td><td>${fecha(i.fechaVencimiento)}</td><td><button class="mini sec" data-q="${n}">✕</button></td></tr>`).join("") || '<tr><td colspan="5" class="ayuda">Agrega productos a la entrada.</td></tr>';
  $$("#en-items [data-q]").forEach((b) => b.addEventListener("click", () => { estado.itemsEntrada.splice(Number(b.dataset.q), 1); pintarItemsEntrada(); }));
}
$("#en-guardar").addEventListener("click", async () => {
  if (!estado.itemsEntrada.length) return avisar("La entrada no tiene productos", true);
  const cuerpo = { proveedorId: Number($("#en-proveedor").value), observacion: $("#en-obs").value || null,
    items: estado.itemsEntrada.map(({ productoId, cantidad, costoUnitario, fechaVencimiento }) => ({ productoId, cantidad, costoUnitario, fechaVencimiento })) };
  try { await api("/api/entradas", { method: "POST", body: JSON.stringify(cuerpo) }); avisar("Entrada registrada"); estado.itemsEntrada = []; $("#en-obs").value = ""; cargarEntradas(); }
  catch (err) { avisar(err.message, true); }
});
$("#form-proveedor").addEventListener("submit", async (e) => {
  e.preventDefault();
  const d = datosForm(e.target);
  try { await api("/api/proveedores", { method: "POST", body: JSON.stringify({ nombre: d.nombre, nit: d.nit || null, telefono: d.telefono || null }) }); e.target.reset(); avisar("Proveedor creado"); cargarEntradas(); }
  catch (err) { avisar(err.message, true); }
});

$("#rp-hasta").value = hoyISO();
$("#rp-desde").value = sumarDias(hoyISO(), -29);
$("#rp-generar").addEventListener("click", cargarReportes);
async function cargarReportes() {
  try {
    const t = await api(`/api/reportes/tablero?desde=${$("#rp-desde").value}&hasta=${$("#rp-hasta").value}&limite=8`);
    const r = t.resumen;
    $("#rp-kpis").innerHTML = [
      [pesos(r.total), "Ventas"], [pesos(r.ganancia), "Ganancia"], [`${t.margenPorcentaje}%`, "Margen"],
      [r.numeroVentas, "Ventas registradas"], [pesos(r.ticketPromedio), "Ticket promedio"], [r.anuladas, "Anuladas"],
    ].map(([v, l]) => `<div class="kpi"><b>${v}</b><span>${l}</span></div>`).join("");
    const max = Math.max(1, ...t.porDia.map((d) => Number(d.total)));
    $("#rp-dias").innerHTML = `<table><tbody>${t.porDia.map((d) => `<tr><td style="width:90px">${fecha(d.periodo)}</td>
      <td><div class="barra-h" style="width:${(Number(d.total) / max) * 100}%"></div></td><td style="width:110px">${pesos(d.total)}</td></tr>`).join("") || "<tr><td>Sin ventas.</td></tr>"}</tbody></table>`;
    $("#rp-cat").innerHTML = t.porCategoria.map((c) => `<tr><td>${esc(c.categoria)}</td><td>${pesos(c.ingresos)}</td><td>${pesos(c.ganancia)}</td><td>${c.margenPorcentaje ?? 0}%</td></tr>`).join("") || '<tr><td colspan="4">Sin datos.</td></tr>';
    const filaProd = (p) => `<tr><td>${esc(p.nombre)}</td><td>${p.unidades}</td><td>${pesos(p.ingresos)}</td></tr>`;
    $("#rp-mas").innerHTML = t.masVendidos.map(filaProd).join("") || '<tr><td colspan="3">Sin datos.</td></tr>';
    $("#rp-menos").innerHTML = t.menosVendidos.map(filaProd).join("") || '<tr><td colspan="3">Sin datos.</td></tr>';
  } catch (err) { avisar(err.message, true); }
}

async function cargarUsuarios() {
  try {
    const lista = await api("/api/usuarios");
    $("#tabla-usuarios").innerHTML = lista.map((u) => `<tr><td>${esc(u.nombre)}</td><td>${esc(u.email)}</td><td>${u.rol}</td>
      <td><input type="checkbox" data-u="${u.id}" ${u.activo ? "checked" : ""} ${u.id === yo.usuarioId ? "disabled" : ""} style="width:auto"></td></tr>`).join("");
    $$("#tabla-usuarios [data-u]").forEach((c) => c.addEventListener("change", async () => {
      try { await api(`/api/usuarios/${c.dataset.u}`, { method: "PATCH", body: JSON.stringify({ activo: c.checked }) }); avisar("Usuario actualizado"); }
      catch (err) { c.checked = !c.checked; avisar(err.message, true); }
    }));
  } catch (err) { avisar(err.message, true); }
}
$("#form-usuario").addEventListener("submit", async (e) => {
  e.preventDefault();
  try { await api("/api/usuarios", { method: "POST", body: JSON.stringify(datosForm(e.target)) }); e.target.reset(); avisar("Usuario creado"); cargarUsuarios(); }
  catch (err) { avisar(err.message, true); }
});

pintarCarrito();
cargarVender();
