import { avisar, dialogo } from './comun.js';
import { vender } from './vender.js';
import { inventario } from './inventario.js';
import { ventas } from './ventas.js';
import { reportes } from './reportes.js';

const SECCIONES = { vender, inventario, ventas, reportes };
const TITULOS = { vender: 'Vender', inventario: 'Inventario', ventas: 'Ventas', reportes: 'Reportes' };

function mostrar() {
    const nombre = location.hash.slice(1) in SECCIONES ? location.hash.slice(1) : 'vender';
    document.querySelectorAll('.barra nav a').forEach(enlace => {
        if (enlace.hash === `#${nombre}`) enlace.setAttribute('aria-current', 'page');
        else enlace.removeAttribute('aria-current');
    });
    document.title = `${TITULOS[nombre]}: Aero Apex`;
    if (dialogo().open) dialogo().close();
    avisar('');

    // Cada sección recibe un contenedor nuevo: así no quedan eventos de la anterior.
    const contenedor = document.createElement('div');
    document.querySelector('#vista').replaceChildren(contenedor);
    SECCIONES[nombre](contenedor);
}

addEventListener('hashchange', () => {
    mostrar();
    document.querySelector('#vista').focus();
});
mostrar();
