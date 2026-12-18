import { abrirDialogo, alEnviar, api, avisar, CATEGORIAS, esperarPausa, fechaHora, html, medidor,
    opciones, paginador, pesos, soloLaUltima } from './comun.js';

const MOVIMIENTOS = { ENTRADA: 'Entrada', SALIDA: 'Salida', AJUSTE: 'Ajuste por conteo' };
const numero = { precioCosto: Number, precioVenta: Number, existencias: Number, stockMinimo: Number, cantidad: Number };
const convertir = datos => Object.fromEntries(
    Object.entries(datos).map(([campo, valor]) => [campo, numero[campo] ? numero[campo](valor) : valor]));

export function inventario(vista) {
    vista.innerHTML = html`
        <div class="encabezado"><h1>Inventario</h1>
            <button class="boton principal" id="nuevo">Registrar producto</button></div>
        <div class="filtros">
            <label class="crece">Buscar
                <input id="texto" type="search" placeholder="Nombre, SKU o marca" autocomplete="off"></label>
            <label>Categoría
                <select id="categoria"><option value="">Todas</option>${opciones(CATEGORIAS)}</select></label>
            <label class="casilla"><input id="bajo" type="checkbox"> Solo stock bajo</label>
            <label class="casilla"><input id="inactivos" type="checkbox"> Incluir inactivos</label>
        </div>
        <div id="lista"></div>`;

    const campo = id => vista.querySelector(`#${id}`);
    const lista = campo('lista');
    const cargar = soloLaUltima();
    let pagina = 0;

    const buscar = () => cargar(
        api('productos', {
            filtros: {
                texto: campo('texto').value, categoria: campo('categoria').value,
                soloStockBajo: campo('bajo').checked, incluirInactivos: campo('inactivos').checked, pagina,
            },
        }),
        datos => {
            lista.innerHTML = datos.contenido.length === 0
                ? html`<p class="tabla vacio">No hay productos con estos filtros.</p>`
                : html`<div class="tabla"><table>
                    <thead><tr><th>Producto</th><th>Categoría</th><th>Existencias</th>
                        <th class="numero">Costo</th><th class="numero">Precio</th></tr></thead>
                    <tbody>${datos.contenido.map(p => html`<tr class="${p.activo ? '' : 'inactivo'}">
                        <td><button class="texto-boton" data-producto="${p.id}">${p.nombre}</button><br>
                            <span class="tenue">${p.sku}${p.activo ? '' : ', inactivo'}</span></td>
                        <td>${CATEGORIAS[p.categoria] ?? p.categoria}</td>
                        <td>${medidor(p)}</td>
                        <td class="numero">${pesos(p.precioCosto)}</td>
                        <td class="numero">${pesos(p.precioVenta)}</td></tr>`)}</tbody>
                </table></div>${paginador(datos)}`;
        },
        error => { lista.innerHTML = html`<p class="tabla vacio error">${error.message}</p>`; });

    const reiniciar = () => { pagina = 0; buscar(); };
    campo('texto').oninput = esperarPausa(reiniciar);
    ['categoria', 'bajo', 'inactivos'].forEach(id => { campo(id).onchange = reiniciar; });

    lista.onclick = async evento => {
        const { producto, pagina: destino } = evento.target.closest('button')?.dataset ?? {};
        if (destino) {
            pagina = Number(destino);
            buscar();
        } else if (producto) {
            try {
                administrar(await api(`productos/${producto}`), 'existencias', buscar);
            } catch (error) {
                avisar(error.message);
            }
        }
    };
    campo('nuevo').onclick = () => registrar(buscar);
    buscar();
}

const pie = texto => html`<p class="error ancho" role="alert"></p>
    <div class="acciones"><button class="boton principal" type="submit">${texto}</button></div>`;

const camposDatos = (p = {}) => html`
    <label class="ancho">Nombre<input name="nombre" required maxlength="120" value="${p.nombre}"></label>
    <label>Categoría<select name="categoria" required>${opciones(CATEGORIAS, p.categoria)}</select></label>
    <label>Marca<input name="marca" maxlength="60" value="${p.marca}"></label>
    <label class="ancho">Descripción<textarea name="descripcion" rows="2" maxlength="500">${p.descripcion}</textarea></label>`;

const camposPrecios = (p = {}) => html`
    <label>Costo (COP)<input name="precioCosto" type="number" min="0" step="0.01" required value="${p.precioCosto}"></label>
    <label>Precio de venta (COP)<input name="precioVenta" type="number" min="0.01" step="0.01" required value="${p.precioVenta}"></label>`;

const campoMinimo = valor => html`<label>Avisar cuando queden
    <input name="stockMinimo" type="number" min="0" max="1000000" step="1" required value="${valor}"></label>`;

function registrar(alGuardar) {
    const ventana = abrirDialogo('Registrar producto', html`<form>
        <label class="ancho">SKU<input name="sku" required maxlength="30" placeholder="CHA-001"></label>
        ${camposDatos()}${camposPrecios()}
        <label>Existencias iniciales
            <input name="existencias" type="number" min="0" max="1000000" step="1" required value="0"></label>
        ${campoMinimo(3)}${pie('Registrar producto')}</form>`);
    alEnviar(ventana.querySelector('form'), async datos => {
        const producto = await api('productos', { metodo: 'POST', datos: convertir(datos) });
        ventana.close();
        avisar(`${producto.nombre} quedó registrado.`);
        alGuardar();
    });
}

function administrar(producto, seccion, alGuardar) {
    const contenidos = {
        existencias: html`<p>Hay ${producto.existencias} unidades registradas.</p><br><form>
            <label>Movimiento<select name="tipo">${opciones(MOVIMIENTOS)}</select></label>
            <label><span id="rotulo">Unidades que entran</span>
                <input name="cantidad" type="number" min="1" max="1000000" step="1" required></label>
            <label class="ancho">Motivo<input name="motivo" required maxlength="200" placeholder="Compra a proveedor"></label>
            ${pie('Guardar movimiento')}</form>`,
        precios: html`<form>${camposPrecios(producto)}
            <p class="tenue ancho">Las ventas ya registradas conservan el precio anterior.</p>
            ${pie('Guardar precios')}</form>`,
        datos: html`<form>${camposDatos(producto)}${campoMinimo(producto.stockMinimo)}${pie('Guardar datos')}</form>
            <br><p class="tenue">${producto.activo
                ? 'Un producto inactivo no se puede vender, pero conserva su historial.'
                : 'Este producto está inactivo y no aparece al vender.'}</p>
            <button class="texto-boton" id="estado">${producto.activo ? 'Desactivar producto' : 'Activar producto'}</button>`,
        movimientos: html`<div id="movimientos">Cargando movimientos…</div>`,
    };
    const ventana = abrirDialogo(producto.nombre, html`
        <div class="pestanas">${Object.entries({
            existencias: 'Existencias', precios: 'Precios', datos: 'Datos', movimientos: 'Movimientos',
        }).map(([clave, texto]) => html`<button type="button" data-seccion="${clave}"
            aria-pressed="${clave === seccion}">${texto}</button>`)}</div>
        ${contenidos[seccion]}`);

    ventana.querySelector('.pestanas').onclick = evento => {
        const destino = evento.target.dataset.seccion;
        if (!destino) return;
        administrar(producto, destino, alGuardar);
        ventana.querySelector(`[data-seccion="${destino}"]`).focus();
    };

    const terminar = mensaje => {
        ventana.close();
        avisar(mensaje);
        alGuardar();
    };
    const rutas = {
        existencias: ['PATCH', `productos/${producto.id}/existencias`, 'Movimiento guardado'],
        precios: ['PATCH', `productos/${producto.id}/precios`, 'Precios guardados'],
        datos: ['PUT', `productos/${producto.id}`, 'Datos guardados'],
    };
    const formulario = ventana.querySelector('form');
    if (formulario) {
        const [metodo, ruta, mensaje] = rutas[seccion];
        alEnviar(formulario, async datos => {
            await api(ruta, { metodo, datos: convertir(datos) });
            terminar(`${mensaje}: ${producto.nombre}.`);
        });
    }
    if (seccion === 'existencias') {
        const rotulos = {
            ENTRADA: ['Unidades que entran', 'Compra a proveedor'],
            SALIDA: ['Unidades que salen', 'Producto dañado'],
            AJUSTE: ['Unidades contadas', 'Conteo físico'],
        };
        formulario.elements.tipo.onchange = ({ target }) => {
            const [rotulo, ejemplo] = rotulos[target.value];
            ventana.querySelector('#rotulo').textContent = rotulo;
            formulario.elements.motivo.placeholder = ejemplo;
            formulario.elements.cantidad.min = target.value === 'AJUSTE' ? 0 : 1;
        };
    }
    if (seccion === 'datos') {
        ventana.querySelector('#estado').onclick = async () => {
            try {
                await api(`productos/${producto.id}/estado`, { metodo: 'PATCH', filtros: { activo: String(!producto.activo) } });
                terminar(`${producto.nombre} quedó ${producto.activo ? 'inactivo' : 'activo'}.`);
            } catch (error) {
                ventana.querySelector('.error').textContent = error.message;
            }
        };
    }
    if (seccion === 'movimientos') mostrarMovimientos(producto.id, ventana.querySelector('#movimientos'), 0);
}

async function mostrarMovimientos(id, destino, pagina) {
    try {
        const datos = await api(`productos/${id}/movimientos`, { filtros: { pagina, tamano: 8 } });
        destino.innerHTML = datos.contenido.length === 0
            ? html`<p class="tenue">Este producto todavía no tiene movimientos.</p>`
            : html`<div class="tabla"><table><thead><tr><th>Fecha</th><th>Motivo</th>
                <th class="numero">Cambio</th><th class="numero">Quedan</th></tr></thead>
                <tbody>${datos.contenido.map(m => html`<tr><td>${fechaHora(m.fecha)}</td><td>${m.motivo}</td>
                    <td class="numero">${m.cambio > 0 ? `+${m.cambio}` : m.cambio}</td>
                    <td class="numero">${m.existenciaNueva}</td></tr>`)}</tbody></table></div>${paginador(datos)}`;
        destino.onclick = ({ target }) => {
            if (target.dataset.pagina) mostrarMovimientos(id, destino, Number(target.dataset.pagina));
        };
    } catch (error) {
        destino.innerHTML = html`<p class="error">${error.message}</p>`;
    }
}
