import { api, avisar, alEnviar, CATEGORIAS, esperarPausa, html, medidor, METODOS_PAGO, opciones, pesos,
    soloLaUltima } from './comun.js';

// El pedido se conserva al cambiar de sección: producto por id, con la cantidad elegida.
const pedido = new Map();
const cliente = { nombre: '', metodoPago: 'EFECTIVO' };

export function vender(vista) {
    vista.innerHTML = html`
        <div class="mostrador">
            <section>
                <div class="encabezado"><h1>Vender</h1></div>
                <div class="filtros">
                    <label class="crece">Buscar producto
                        <input id="texto" type="search" placeholder="Nombre, SKU o marca" autocomplete="off"></label>
                    <label>Categoría
                        <select id="categoria"><option value="">Todas</option>${opciones(CATEGORIAS)}</select></label>
                </div>
                <div id="catalogo"></div>
            </section>
            <aside class="tirilla" aria-label="Venta actual"><div class="papel">
                <h2>Venta actual</h2>
                <ul class="lineas"></ul>
                <p class="total"><span>Total</span><strong aria-live="polite"></strong></p>
                <form>
                    <label>Cliente (opcional)
                        <input name="cliente" maxlength="120" value="${cliente.nombre}" autocomplete="off"></label>
                    <label>Método de pago
                        <select name="metodoPago">${opciones(METODOS_PAGO, cliente.metodoPago)}</select></label>
                    <p class="error" role="alert"></p>
                    <button class="boton principal" type="submit">Registrar venta</button>
                </form>
            </div></aside>
        </div>`;

    const catalogo = vista.querySelector('#catalogo');
    const texto = vista.querySelector('#texto');
    const categoria = vista.querySelector('#categoria');
    const lineas = vista.querySelector('.lineas');
    const formulario = vista.querySelector('form');
    const cargar = soloLaUltima();
    let productos = new Map();

    const buscar = () => cargar(
        api('productos', { filtros: { texto: texto.value, categoria: categoria.value, tamano: 100 } }),
        pagina => {
            productos = new Map(pagina.contenido.map(p => [p.id, p]));
            productos.forEach((producto, id) => {
                if (pedido.has(id)) pedido.get(id).producto = producto;
            });
            catalogo.innerHTML = pagina.contenido.length === 0
                ? html`<p class="catalogo vacio">Ningún producto coincide. Pruebe con otro nombre o elija todas las categorías.</p>`
                : html`<ul class="catalogo">${pagina.contenido.map(fila)}</ul>
                    ${pagina.totalPaginas > 1 ? html`<p class="tenue vacio">Se muestran los primeros 100 productos.
                        Use la búsqueda para encontrar los demás.</p>` : ''}`;
            pintarPedido();
        },
        error => { catalogo.innerHTML = html`<p class="catalogo vacio error">${error.message}</p>`; });

    const fila = p => html`<li><button class="producto" data-id="${p.id}" ${p.existencias ? '' : 'disabled'}>
        <span><strong>${p.nombre}</strong><span class="tenue">${p.existencias ? p.sku : `${p.sku}, agotado`}</span></span>
        ${medidor(p)}
        <span class="precio">${pesos(p.precioVenta)}</span>
        <span class="mas" aria-hidden="true">+</span></button></li>`;

    function pintarPedido() {
        const items = [...pedido.values()];
        lineas.innerHTML = items.length === 0
            ? html`<li class="vacio">Elija un producto de la lista para empezar la venta.</li>`
            : html`${items.map(({ producto: p, cantidad }) => html`<li>
                <span><strong>${p.nombre}</strong><br><span class="tenue">${pesos(p.precioVenta)} c/u</span></span>
                <span class="importe">${pesos(p.precioVenta * cantidad)}</span>
                <span class="cantidad">
                    <button data-id="${p.id}" data-cambio="-1" aria-label="Quitar una unidad de ${p.nombre}">−</button>
                    <output>${cantidad}</output>
                    <button data-id="${p.id}" data-cambio="1" aria-label="Agregar una unidad de ${p.nombre}"
                        ${cantidad >= p.existencias ? 'disabled' : ''}>+</button></span>
                <button class="texto-boton" data-id="${p.id}" data-quitar aria-label="Quitar ${p.nombre}">Quitar</button>
            </li>`)}`;
        vista.querySelector('.total strong').textContent =
            pesos(items.reduce((suma, { producto, cantidad }) => suma + producto.precioVenta * cantidad, 0));
        formulario.querySelector('[type=submit]').disabled = items.length === 0;
    }

    catalogo.onclick = evento => {
        const boton = evento.target.closest('[data-id]');
        if (!boton) return;
        const producto = productos.get(Number(boton.dataset.id));
        const item = pedido.get(producto.id) ?? { producto, cantidad: 0 };
        if (item.cantidad >= producto.existencias) {
            avisar(`Solo hay ${producto.existencias} unidades de ${producto.nombre}.`);
            return;
        }
        item.cantidad++;
        pedido.set(producto.id, item);
        pintarPedido();
    };

    lineas.onclick = evento => {
        const boton = evento.target.closest('button');
        if (!boton) return;
        const id = Number(boton.dataset.id);
        const item = pedido.get(id);
        item.cantidad += Number(boton.dataset.cambio ?? 0);
        if ('quitar' in boton.dataset || item.cantidad < 1) pedido.delete(id);
        pintarPedido();
        // La lista se volvió a dibujar: se devuelve el foco al mismo control.
        lineas.querySelector(`[data-id="${id}"][data-cambio="${boton.dataset.cambio}"]`)?.focus();
    };

    formulario.oninput = () => {
        cliente.nombre = formulario.elements.cliente.value;
        cliente.metodoPago = formulario.elements.metodoPago.value;
    };

    alEnviar(formulario, async datos => {
        try {
            const venta = await api('ventas', {
                metodo: 'POST',
                datos: {
                    ...datos,
                    items: [...pedido.values()].map(i => ({ productoId: i.producto.id, cantidad: i.cantidad })),
                },
            });
            pedido.clear();
            cliente.nombre = '';
            formulario.elements.cliente.value = '';
            avisar(`Venta ${venta.id} registrada por ${pesos(venta.total)}.`);
        } finally {
            await buscar(); // Muestra las existencias reales, también si la venta fue rechazada.
        }
    });
    // alEnviar vuelve a activar el botón; sin productos debe quedar desactivado.
    const enviar = formulario.onsubmit;
    formulario.onsubmit = async evento => {
        await enviar(evento);
        pintarPedido();
    };

    texto.oninput = esperarPausa(buscar);
    categoria.onchange = buscar;
    pintarPedido();
    buscar();
}
