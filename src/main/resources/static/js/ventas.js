import { abrirDialogo, api, avisar, esperarPausa, fechaHora, html, METODOS_PAGO, paginador, pesos,
    soloLaUltima } from './comun.js';

export function ventas(vista) {
    vista.innerHTML = html`
        <div class="encabezado"><h1>Ventas</h1></div>
        <div class="filtros">
            <label class="crece">Cliente<input id="cliente" type="search" autocomplete="off"></label>
            <label>Desde<input id="desde" type="date"></label>
            <label>Hasta<input id="hasta" type="date"></label>
        </div>
        <div id="lista"></div>`;

    const campo = id => vista.querySelector(`#${id}`);
    const lista = campo('lista');
    const cargar = soloLaUltima();
    let pagina = 0;

    const buscar = () => cargar(
        api('ventas', {
            filtros: { cliente: campo('cliente').value, desde: campo('desde').value, hasta: campo('hasta').value, pagina },
        }),
        datos => {
            lista.innerHTML = datos.contenido.length === 0
                ? html`<p class="tabla vacio">No hay ventas para mostrar. <a href="#vender">Registrar una venta</a></p>`
                : html`<div class="tabla"><table>
                    <thead><tr><th>Venta</th><th>Fecha</th><th>Cliente</th><th>Método de pago</th>
                        <th class="numero">Total</th></tr></thead>
                    <tbody>${datos.contenido.map(v => html`<tr>
                        <td><button class="texto-boton" data-venta="${v.id}">No. ${v.id}</button></td>
                        <td>${fechaHora(v.fecha)}</td><td>${v.cliente}</td><td>${METODOS_PAGO[v.metodoPago]}</td>
                        <td class="numero">${pesos(v.total)}</td></tr>`)}</tbody>
                </table></div>${paginador(datos)}`;
        },
        error => { lista.innerHTML = html`<p class="tabla vacio error">${error.message}</p>`; });

    const reiniciar = () => { pagina = 0; buscar(); };
    campo('cliente').oninput = esperarPausa(reiniciar);
    campo('desde').onchange = reiniciar;
    campo('hasta').onchange = reiniciar;

    lista.onclick = async evento => {
        const { venta, pagina: destino } = evento.target.closest('button')?.dataset ?? {};
        if (destino) {
            pagina = Number(destino);
            buscar();
        } else if (venta) {
            try {
                detalle(await api(`ventas/${venta}`));
            } catch (error) {
                avisar(error.message);
            }
        }
    };
    buscar();
}

function detalle(venta) {
    abrirDialogo(`Venta No. ${venta.id}`, html`
        <p>${venta.cliente}, ${fechaHora(venta.fecha)}</p>
        <p class="tenue">Pago: ${METODOS_PAGO[venta.metodoPago]}</p><br>
        <div class="tabla"><table><thead><tr><th>Producto</th><th class="numero">Cantidad</th>
            <th class="numero">Precio</th><th class="numero">Subtotal</th></tr></thead>
            <tbody>${venta.detalles.map(d => html`<tr><td>${d.nombre}<br><span class="tenue">${d.sku}</span></td>
                <td class="numero">${d.cantidad}</td><td class="numero">${pesos(d.precioUnitario)}</td>
                <td class="numero">${pesos(d.subtotal)}</td></tr>`)}</tbody></table></div>
        <p class="total"><span>Total</span><strong>${pesos(venta.total)}</strong></p>`);
}
