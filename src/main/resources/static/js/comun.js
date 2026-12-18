// Funciones compartidas por todas las secciones.

const ESCAPES = { '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' };

class Marcado {
    constructor(texto) { this.texto = texto; }
    toString() { return this.texto; }
}

/** Arma HTML escapando cada valor, para que un texto escrito por el usuario nunca se ejecute. */
export function html(partes, ...valores) {
    const convertir = valor => {
        if (valor instanceof Marcado) return valor.texto;
        if (Array.isArray(valor)) return valor.map(convertir).join('');
        return String(valor ?? '').replace(/[&<>"']/g, letra => ESCAPES[letra]);
    };
    return new Marcado(partes.reduce((texto, parte, i) => texto + convertir(valores[i - 1]) + parte));
}

/** Llama a la API. Si responde con error, lanza el mensaje que envió el servidor. */
export async function api(ruta, { metodo = 'GET', datos, filtros = {} } = {}) {
    const consulta = new URLSearchParams(
        Object.entries(filtros).filter(([, valor]) => valor !== '' && valor != null && valor !== false));
    const url = `api/${ruta}${consulta.size ? `?${consulta}` : ''}`;
    let respuesta;
    try {
        respuesta = await fetch(url, {
            method: metodo,
            headers: datos ? { 'Content-Type': 'application/json' } : {},
            body: datos && JSON.stringify(datos),
        });
    } catch {
        throw new Error('No hay conexión con el sistema. Compruebe que esté encendido e intente de nuevo.');
    }
    const cuerpo = await respuesta.json().catch(() => null);
    if (!respuesta.ok) {
        const campos = Object.values(cuerpo?.errores ?? {}).join('. ');
        throw new Error(campos || cuerpo?.detail || `El sistema respondió con el error ${respuesta.status}.`);
    }
    return cuerpo;
}

const PESOS = new Intl.NumberFormat('es-CO',
    { style: 'currency', currency: 'COP', minimumFractionDigits: 0, maximumFractionDigits: 2 });
export const pesos = valor => PESOS.format(valor);

/** El servidor envía la hora de Colombia sin zona; se muestra tal cual. */
export const fechaHora = valor => new Date(valor)
    .toLocaleString('es-CO', { dateStyle: 'medium', timeStyle: 'short' });
export const fecha = valor => new Date(`${valor}T00:00`)
    .toLocaleDateString('es-CO', { weekday: 'short', day: 'numeric', month: 'short' });

export const CATEGORIAS = {
    CASCOS: 'Cascos', PROTECCION: 'Protección', ILUMINACION: 'Iluminación', ESPEJOS: 'Espejos',
    EQUIPAJE: 'Equipaje', ELECTRONICA: 'Electrónica', LUJOS: 'Lujos',
    MANTENIMIENTO: 'Mantenimiento', OTROS: 'Otros',
};
export const METODOS_PAGO = {
    EFECTIVO: 'Efectivo', TRANSFERENCIA: 'Transferencia', NEQUI: 'Nequi',
    DAVIPLATA: 'Daviplata', TARJETA: 'Tarjeta',
};
export const opciones = (lista, elegida) => Object.entries(lista).map(([valor, texto]) =>
    html`<option value="${valor}" ${valor === elegida ? 'selected' : ''}>${texto}</option>`);

/** Nivel de existencias. La escala llega a cuatro veces el stock mínimo. */
export function medidor({ existencias, stockMinimo, stockBajo }) {
    const tope = Math.max(stockMinimo * 4, 1);
    const nivel = Math.min(existencias / tope, 1) * 100;
    const detalle = `${existencias} unidades, mínimo ${stockMinimo}${stockBajo ? ', stock bajo' : ''}`;
    return html`<span class="medidor ${stockBajo ? 'bajo' : ''}" role="img" aria-label="${detalle}" title="${detalle}">
        <span class="pista"><span class="nivel" style="width:${nivel}%"></span><span class="minimo"
            style="left:${stockMinimo / tope * 100}%"></span></span><b>${existencias}</b></span>`;
}

export const paginador = ({ pagina, totalPaginas }) => totalPaginas < 2 ? '' : html`
    <div class="paginas">
        <button class="boton" data-pagina="${pagina - 1}" ${pagina === 0 ? 'disabled' : ''}>Anterior</button>
        <span>Página ${pagina + 1} de ${totalPaginas}</span>
        <button class="boton" data-pagina="${pagina + 1}" ${pagina + 1 >= totalPaginas ? 'disabled' : ''}>Siguiente</button>
    </div>`;

let temporizador;
export function avisar(mensaje) {
    const aviso = document.querySelector('#aviso');
    aviso.textContent = mensaje;
    clearTimeout(temporizador);
    temporizador = setTimeout(() => { aviso.textContent = ''; }, 5000);
}

export const dialogo = () => document.querySelector('#dialogo');

export function abrirDialogo(titulo, contenido) {
    const ventana = dialogo();
    ventana.innerHTML = html`<div class="ventana">
        <header><h2 id="titulo-dialogo">${titulo}</h2>
            <button class="texto-boton" type="button" data-cerrar>Cerrar</button></header>
        ${contenido}</div>`;
    ventana.querySelector('[data-cerrar]').onclick = () => ventana.close();
    if (!ventana.open) ventana.showModal();
    return ventana;
}

/** Envía un formulario una sola vez y muestra en él mismo el error, si lo hay. */
export function alEnviar(formulario, accion) {
    formulario.onsubmit = async evento => {
        evento.preventDefault();
        const boton = formulario.querySelector('[type=submit]');
        const error = formulario.querySelector('.error');
        error.textContent = '';
        boton.disabled = true;
        try {
            await accion(Object.fromEntries(new FormData(formulario)));
        } catch (fallo) {
            error.textContent = fallo.message;
        } finally {
            boton.disabled = false;
        }
    };
}

export function esperarPausa(accion, ms = 250) {
    let espera;
    return () => {
        clearTimeout(espera);
        espera = setTimeout(accion, ms);
    };
}

/** Evita que una respuesta lenta reemplace a otra más reciente. */
export function soloLaUltima() {
    let turno = 0;
    return async (promesa, mostrar, fallar) => {
        const propio = ++turno;
        try {
            const datos = await promesa;
            if (propio === turno) mostrar(datos);
        } catch (error) {
            if (propio === turno) fallar(error);
        }
    };
}
