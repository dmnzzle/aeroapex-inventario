# Aero Apex: inventario y ventas

Aplicación web y API REST para controlar el inventario y las ventas de Aero Apex Accesorios, un negocio de accesorios para motocicletas en Bogotá y Soacha.

El problema que resuelve es concreto: cuando las ventas se anotan por un lado y las existencias por otro, los números dejan de coincidir. Aquí cada venta descuenta las unidades en la misma operación y cada cambio de inventario queda registrado con su motivo.

![Pantalla para registrar una venta](docs/vender.png)

## Funcionalidades

| Necesidad del negocio | Cómo se resuelve |
|---|---|
| Registrar productos | Alta con SKU único, categoría, costo, precio y stock mínimo |
| Actualizar precios | Cambio de costo y precio sin alterar las ventas anteriores |
| Actualizar existencias | Entradas, salidas y ajustes por conteo físico, siempre con motivo |
| Consultar inventario | Búsqueda por nombre, SKU o marca; filtros por categoría y stock bajo |
| Registrar ventas | Uno o varios productos por venta, con cliente y método de pago |
| Descontar productos vendidos | Automático; si falta stock de un producto, se rechaza la venta completa |
| Consultar historial | Filtro por fechas y cliente, con el detalle de cada venta |
| Generar reportes | Ventas y utilidad, productos más vendidos, valor del inventario y archivo CSV para Excel |

## Tecnologías

| Tecnología | Uso |
|---|---|
| Java 17 | Lógica del sistema |
| Spring Boot 3.5 | Backend |
| PostgreSQL 16 | Base de datos |
| Spring Data JPA | Persistencia |
| Flyway | Creación y versionado de las tablas |
| Swagger (springdoc-openapi) | Documentación interactiva |
| JUnit 5 y Mockito | Pruebas |
| HTML, CSS y JavaScript | Pantalla web, sin herramientas de compilación |
| Docker Compose | Ejecución local |
| GitHub Actions | Pruebas automáticas en cada cambio |

## Puesta en marcha

### Opción 1: con Docker

Solo requiere [Docker Desktop](https://www.docker.com/products/docker-desktop/) abierto. Desde la carpeta del proyecto:

```bash
docker compose up --build
```

La primera vez tarda varios minutos, porque descarga las dependencias. Cuando aparezca `Started InventarioApplication`, abra <http://localhost:8080>. La documentación de la API está en <http://localhost:8080/swagger-ui.html>.

Para detenerlo, presione `Ctrl + C`. Los datos se conservan; `docker compose down -v` los borra y deja la base como al inicio.

### Opción 2: desde un IDE

Requiere JDK 17 o superior y PostgreSQL. Si ya tiene Docker, puede usarlo únicamente para la base de datos:

```bash
docker compose up -d db
```

Con PostgreSQL instalado en el equipo, cree el usuario y la base de datos:

```sql
CREATE USER aeroapex WITH PASSWORD 'aeroapex';
CREATE DATABASE aeroapex_inventario OWNER aeroapex;
```

Después abra la carpeta en IntelliJ IDEA, espere a que cargue las dependencias de Maven y ejecute `InventarioApplication`. Desde una terminal con Maven instalado, el equivalente es `mvn spring-boot:run`.

### Configuración

Los valores por defecto sirven para trabajar en el equipo local. Se cambian con variables de entorno.

| Variable | Valor por defecto |
|---|---|
| `DB_URL` | `jdbc:postgresql://localhost:5432/aeroapex_inventario` |
| `DB_USER` | `aeroapex` |
| `DB_PASSWORD` | `aeroapex` |
| `PORT` | `8080` |

Con Docker Compose, copie `.env.example` como `.env` para cambiar la contraseña o los puertos. La contraseña se define al crear la base: para cambiarla después hay que recrearla con `docker compose down -v`, lo que borra los datos.

## Pantalla web

La pantalla usa la misma API que está documentada en Swagger.

| Sección | Qué permite |
|---|---|
| Vender | Buscar productos, armar el pedido y registrar la venta |
| Inventario | Registrar productos, cambiar precios y datos, mover existencias y ver sus movimientos |
| Ventas | Consultar el historial por cliente y fecha, con el detalle de cada venta |
| Reportes | Ver ingresos, utilidad, productos más vendidos y valor del inventario, y descargar el CSV |

La barra junto a cada producto muestra el nivel de existencias. La marca vertical indica el stock mínimo, y la barra cambia a amarillo cuando hay que reponer.

![Inventario con un producto en stock bajo](docs/inventario.png)

## Recorrido de prueba

La base se crea con seis productos ficticios. Este recorrido usa la API directamente. En Swagger, abra cada operación, pulse **Try it out**, complete los datos y pulse **Execute**.

1. Consulte `GET /api/productos/1`. El casco tiene 12 unidades.
2. Registre una venta en `POST /api/ventas`:

   ```json
   {
     "cliente": "Cliente de mostrador",
     "metodoPago": "EFECTIVO",
     "items": [
       { "productoId": 1, "cantidad": 2 },
       { "productoId": 2, "cantidad": 1 }
     ]
   }
   ```

   El total es de 603.000 COP: dos cascos de 269.000 y un par de guantes de 65.000.
3. Consulte de nuevo `GET /api/productos/1`. Ahora tiene 10 unidades.
4. Revise `GET /api/productos/1/movimientos` para ver la salida asociada a la venta.
5. Consulte `GET /api/reportes/ventas`. Si es la única venta del mes, la utilidad bruta es de 205.000 COP.
6. Intente vender 9999 cascos. La API responde con código 409 y las existencias no cambian.

## Operaciones disponibles

| Método | Ruta | Descripción |
|---|---|---|
| POST | `/api/productos` | Registrar un producto |
| GET | `/api/productos` | Consultar el inventario con filtros |
| GET | `/api/productos/{id}` | Consultar un producto |
| PUT | `/api/productos/{id}` | Actualizar sus datos |
| PATCH | `/api/productos/{id}/precios` | Actualizar costo y precio |
| PATCH | `/api/productos/{id}/existencias` | Registrar entrada, salida o ajuste |
| PATCH | `/api/productos/{id}/estado` | Activar o desactivar |
| GET | `/api/productos/{id}/movimientos` | Historial de existencias |
| POST | `/api/ventas` | Registrar una venta |
| GET | `/api/ventas` | Historial de ventas |
| GET | `/api/ventas/{id}` | Detalle de una venta |
| GET | `/api/reportes/ventas` | Ingresos, costo y utilidad del periodo |
| GET | `/api/reportes/productos-mas-vendidos` | Productos más vendidos |
| GET | `/api/reportes/inventario` | Valor del inventario y stock bajo |
| GET | `/api/reportes/ventas.csv` | Ventas del periodo en CSV |

Los errores usan el formato Problem Details (RFC 9457): 400 para datos inválidos, 404 para registros inexistentes y 409 para operaciones que incumplen una regla, como vender sin existencias.

## Diseño

Cada petición pasa por tres capas. El controlador recibe y valida los datos, el servicio aplica las reglas del negocio y el repositorio accede a PostgreSQL.

```text
src/main/java/com/aeroapex/inventario
├── controller   Rutas HTTP y documentación
├── service      Reglas del negocio y transacciones
├── repository   Consultas a la base de datos
├── entity       Tablas representadas como clases
├── dto          Datos que entran y salen de la API
├── exception    Errores y su traducción a HTTP
└── config       Swagger y zona horaria

src/main/resources
├── static       Pantalla web
└── db/migration Tablas y productos de ejemplo
```

```mermaid
erDiagram
    PRODUCTOS ||--o{ DETALLE_VENTAS : "se vende en"
    VENTAS ||--|{ DETALLE_VENTAS : contiene
    PRODUCTOS ||--o{ MOVIMIENTOS_INVENTARIO : registra
```

### Decisiones principales

- **La venta es una sola transacción.** La venta, sus detalles, el descuento y los movimientos se guardan juntos o no se guarda ninguno.
- **Dos ventas simultáneas no toman la misma unidad.** Los productos se bloquean en la base de datos mientras se registra la venta. Además, una restricción de PostgreSQL impide existencias negativas.
- **El historial conserva los precios originales.** Cada línea de venta copia el precio y el costo vigentes, por lo que un cambio posterior no modifica los reportes anteriores.
- **Los productos se desactivan, no se eliminan.** Así las ventas antiguas siguen mostrando qué se vendió.

## Pruebas

Las pruebas unitarias cubren las reglas de ventas, existencias y reportes:

```bash
mvn test
```

Las pruebas de integración recorren la API contra PostgreSQL. Se ejecutan en GitHub Actions con cada `push`. Para ejecutarlas en el equipo, use una base recién creada y defina `PRUEBAS_INTEGRACION=true` antes de `mvn verify`.

## Alcance y próximos pasos

Esta versión está pensada para uso local. No incluye inicio de sesión, por lo que no debe publicarse en internet sin agregar antes autenticación con Spring Security. Tampoco calcula IVA ni emite factura electrónica: los precios se registran como valor final.

Las mejoras previstas son la anulación de ventas con devolución de existencias y los usuarios con roles.

## Autor

Jhony Santiago Cifuentes Barrera, [@dmnzzle](https://github.com/dmnzzle)
