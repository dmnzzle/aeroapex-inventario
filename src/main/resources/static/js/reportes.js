import { api, CATEGORIAS, fecha, html, medidor, METODOS_PAGO, pesos, soloLaUltima } from './comun.js';

export function reportes(vista) {
    vista.innerHTML = html`
        <div class="encabezado"><h1>Reportes</h1></div>
        <div class="filtros">
            <label>Desde<input id="desde" type="date"></label>
            <label>Hasta<input id="hasta" type="date"></label>
            <a class="boton" id="csv" download="ventas.csv">Descargar ventas para Excel</a>
        </div>
        <div id="contenido"></div>`;

    const desde = vista.querySelector('#desde');
    const hasta = vista.querySelector('#hasta');
    const contenido = vista.querySelector('#contenido');
    const cargar = soloLaUltima();

    const consultar = () => {
        const filtros = { desde: desde.value, hasta: hasta.value };
        return cargar(
            Promise.all([api('reportes/ventas', { filtros }),
                api('reportes/productos-mas-vendidos', { filtros }), api('reportes/inventario')]),
            ([ventas, masVendidos, inventario]) => {
                // Sin fechas, el servidor usa el mes en curso e informa qué periodo tomó.
                desde.value = ventas.desde;
                hasta.value = ventas.hasta;
                vista.querySelector('#csv').href =
                    `api/reportes/ventas.csv?desde=${ventas.desde}&hasta=${ventas.hasta}`;
                contenido.innerHTML = html`${resumen(ventas)}
                    ${ventas.numeroVentas ? detalleVentas(ventas, masVendidos) : ''}
                    ${valorInventario(inventario)}`;
            },
            error => { contenido.innerHTML = html`<p class="tabla vacio error">${error.message}</p>`; });
    };
    desde.onchange = consultar;
    hasta.onchange = consultar;
    consultar();
}

const resumen = v => html`<div class="resumen">
    <div class="destacado"><dl><dt>Ingresos del periodo</dt><dd>${pesos(v.ingresos)}</dd></dl>
        <p class="tenue">${v.numeroVentas === 0 ? 'No hubo ventas en estas fechas'
            : `${v.numeroVentas} ${v.numeroVentas === 1 ? 'venta' : 'ventas'}, ${pesos(v.ticketPromedio)} en promedio`}</p></div>
    <div><dl><dt>Costo de lo vendido</dt><dd>${pesos(v.costoVendido)}</dd></dl></div>
    <div><dl><dt>Utilidad bruta</dt><dd>${pesos(v.utilidadBruta)}</dd></dl></div></div>`;

function detalleVentas(v, masVendidos) {
    const mayor = Math.max(...v.porDia.map(d => d.total));
    return html`<div class="columnas">
        <section><h2>Ventas por día</h2><div class="tabla dias"><table>
            <thead><tr><th>Día</th><th></th><th class="numero">Total</th></tr></thead>
            <tbody>${v.porDia.map(d => html`<tr><td>${fecha(d.fecha)}</td>
                <td class="franja"><span style="width:${d.total / mayor * 100}%"></span></td>
                <td class="numero">${pesos(d.total)}</td></tr>`)}</tbody></table></div></section>
        <section><h2>Productos más vendidos</h2><div class="tabla dias"><table>
            <thead><tr><th>Producto</th><th class="numero">Unidades</th><th class="numero">Ingresos</th></tr></thead>
            <tbody>${masVendidos.map(p => html`<tr><td>${p.nombre}</td><td class="numero">${p.unidades}</td>
                <td class="numero">${pesos(p.ingresos)}</td></tr>`)}</tbody></table></div></section></div>
    <section class="bloque"><h2>Métodos de pago</h2><div class="tabla"><table>
        <thead><tr><th>Método</th><th class="numero">Ventas</th><th class="numero">Total</th></tr></thead>
        <tbody>${v.porMetodoPago.map(m => html`<tr><td>${METODOS_PAGO[m.metodoPago]}</td>
            <td class="numero">${m.ventas}</td><td class="numero">${pesos(m.total)}</td></tr>`)}</tbody></table></div></section>`;
}

const valorInventario = i => html`<div class="columnas bloque">
    <section><h2>Valor del inventario hoy</h2><div class="tabla"><table>
        <thead><tr><th>Categoría</th><th class="numero">Unidades</th><th class="numero">Al costo</th>
            <th class="numero">A precio de venta</th></tr></thead>
        <tbody>${i.porCategoria.map(c => html`<tr><td>${CATEGORIAS[c.categoria] ?? c.categoria}</td>
            <td class="numero">${c.unidades}</td><td class="numero">${pesos(c.valorCosto)}</td>
            <td class="numero">${pesos(c.valorVenta)}</td></tr>`)}
            <tr><td><strong>Total</strong></td><td class="numero"><strong>${i.unidades}</strong></td>
                <td class="numero"><strong>${pesos(i.valorCosto)}</strong></td>
                <td class="numero"><strong>${pesos(i.valorVenta)}</strong></td></tr></tbody></table></div></section>
    <section><h2>Por reponer</h2><div class="tabla">${i.stockBajo.length === 0
        ? html`<p class="vacio">Todos los productos están por encima de su stock mínimo.</p>`
        : html`<table><thead><tr><th>Producto</th><th>Existencias</th></tr></thead>
            <tbody>${i.stockBajo.map(p => html`<tr><td>${p.nombre}</td><td>${medidor(p)}</td></tr>`)}</tbody></table>`}</div></section></div>`;
