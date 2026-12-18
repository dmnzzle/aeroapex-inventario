package com.aeroapex.inventario.service;

import com.aeroapex.inventario.dto.ProductoResponse;
import com.aeroapex.inventario.dto.ProductoVendidoResponse;
import com.aeroapex.inventario.dto.ReporteInventarioResponse;
import com.aeroapex.inventario.dto.ReporteVentasResponse;
import com.aeroapex.inventario.dto.VentasPorDiaResponse;
import com.aeroapex.inventario.entity.Categoria;
import com.aeroapex.inventario.entity.Producto;
import com.aeroapex.inventario.entity.Venta;
import com.aeroapex.inventario.repository.ProductoRepository;
import com.aeroapex.inventario.repository.VentaRepository;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Clock;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class ReporteService {

    private static final DateTimeFormatter FECHA_CSV = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private final VentaRepository ventas;
    private final ProductoRepository productos;
    private final Clock reloj;

    public ReporteService(VentaRepository ventas, ProductoRepository productos, Clock reloj) {
        this.ventas = ventas;
        this.productos = productos;
        this.reloj = reloj;
    }

    public ReporteVentasResponse ventas(LocalDate desde, LocalDate hasta) {
        Periodo periodo = periodo(desde, hasta);
        List<VentasPorDiaResponse> porDia = ventas.totalesPorDia(periodo.inicio(), periodo.fin());
        long cantidad = porDia.stream().mapToLong(VentasPorDiaResponse::ventas).sum();
        BigDecimal ingresos = sumar(porDia, VentasPorDiaResponse::total);
        BigDecimal costo = ventas.costoVendido(periodo.inicio(), periodo.fin()).orElse(BigDecimal.ZERO);
        BigDecimal promedio = cantidad == 0 ? BigDecimal.ZERO
                : ingresos.divide(BigDecimal.valueOf(cantidad), 2, RoundingMode.HALF_UP);
        return new ReporteVentasResponse(periodo.desde(), periodo.hasta(), cantidad, ingresos, costo,
                ingresos.subtract(costo), promedio, porDia,
                ventas.totalesPorMetodoPago(periodo.inicio(), periodo.fin()));
    }

    public List<ProductoVendidoResponse> masVendidos(LocalDate desde, LocalDate hasta, int limite) {
        Periodo periodo = periodo(desde, hasta);
        return ventas.productosMasVendidos(periodo.inicio(), periodo.fin(), PageRequest.of(0, limite));
    }

    public ReporteInventarioResponse inventario() {
        List<Producto> activos = productos.findByActivoTrueOrderByNombreAsc();
        Map<Categoria, List<Producto>> grupos = activos.stream().collect(Collectors.groupingBy(
                Producto::getCategoria, () -> new EnumMap<>(Categoria.class), Collectors.toList()));
        List<ReporteInventarioResponse.PorCategoria> porCategoria = grupos.entrySet().stream()
                .map(grupo -> new ReporteInventarioResponse.PorCategoria(grupo.getKey(), grupo.getValue().size(),
                        unidades(grupo.getValue()), valorCosto(grupo.getValue()), valorVenta(grupo.getValue())))
                .toList();
        List<ProductoResponse> stockBajo = activos.stream()
                .filter(Producto::tieneStockBajo).map(ProductoResponse::desde).toList();
        return new ReporteInventarioResponse(activos.size(), unidades(activos),
                valorCosto(activos), valorVenta(activos), porCategoria, stockBajo);
    }

    /** CSV separado por punto y coma, el formato que abre Excel con configuración regional de Colombia. */
    public String ventasCsv(LocalDate desde, LocalDate hasta) {
        Periodo periodo = periodo(desde, hasta);
        StringBuilder csv = new StringBuilder("Venta;Fecha;Cliente;Metodo de pago;Total\r\n");
        for (Venta venta : ventas.findByFechaGreaterThanEqualAndFechaLessThanOrderByFechaAscIdAsc(
                periodo.inicio(), periodo.fin())) {
            csv.append(venta.getId()).append(';')
                    .append(venta.getFecha().format(FECHA_CSV)).append(';')
                    .append(textoCsv(venta.getCliente())).append(';')
                    .append(venta.getMetodoPago()).append(';')
                    .append(venta.getTotal().toPlainString().replace('.', ',')).append("\r\n");
        }
        return csv.toString();
    }

    /** Sin fechas, el reporte cubre desde el primer día del mes hasta hoy. */
    private Periodo periodo(LocalDate desde, LocalDate hasta) {
        LocalDate fin = hasta != null ? hasta : LocalDate.now(reloj);
        return new Periodo(desde != null ? desde : fin.withDayOfMonth(1), fin);
    }

    /** El apóstrofo inicial impide que Excel ejecute como fórmula un texto escrito por el usuario. */
    private static String textoCsv(String texto) {
        String seguro = !texto.isEmpty() && "=+-@\t\r".indexOf(texto.charAt(0)) >= 0 ? "'" + texto : texto;
        return '"' + seguro.replace("\"", "\"\"") + '"';
    }

    private static long unidades(List<Producto> lista) {
        return lista.stream().mapToLong(Producto::getExistencias).sum();
    }

    private static BigDecimal valorCosto(List<Producto> lista) {
        return sumar(lista, p -> p.getPrecioCosto().multiply(BigDecimal.valueOf(p.getExistencias())));
    }

    private static BigDecimal valorVenta(List<Producto> lista) {
        return sumar(lista, p -> p.getPrecioVenta().multiply(BigDecimal.valueOf(p.getExistencias())));
    }

    private static <T> BigDecimal sumar(List<T> lista, Function<T, BigDecimal> valor) {
        return lista.stream().map(valor).reduce(BigDecimal.ZERO, BigDecimal::add);
    }
}
