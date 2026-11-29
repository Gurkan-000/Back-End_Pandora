package com.example.tiendaPandora.services;

import com.example.tiendaPandora.entities.Carrito;
import com.example.tiendaPandora.exceptions.ReglaDeNegocioException;
import com.example.tiendaPandora.repositories.PedidoRepository;
import com.example.tiendaPandora.repositories.TransaccionRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import com.example.tiendaPandora.dtos.request.RequestPedido;
import com.example.tiendaPandora.entities.*;
import com.example.tiendaPandora.entities.enums.EstadoTransaccion;

import java.math.BigDecimal;
import java.util.List;

import org.mockito.ArgumentCaptor;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import java.util.Collections;

@ExtendWith(MockitoExtension.class)
class PedidoServiceTest {

    @Mock
    private CarritoService carritoService;

    @Mock
    private PedidoRepository pedidoRepository;

    @Mock
    private TransaccionRepository transaccionRepository;

    @InjectMocks
    private PedidoService pedidoService;

    @Test
    void crearPedido_CarritoVacio_LanzaExcepcion() {

        String correo = "prueba@pandora.com";

        Carrito carrito = mock(Carrito.class);
        when(carrito.getDetalles()).thenReturn(Collections.emptyList());

        when(carritoService.buscarCarritoPorUsuario(correo))
                .thenReturn(carrito);

        ReglaDeNegocioException excepcion = assertThrows(
                ReglaDeNegocioException.class,
                () -> pedidoService.crearParaPago(correo, null)
        );

        assertEquals("El carrito está vacío", excepcion.getMessage());

        verify(pedidoRepository, never()).save(any());
        verify(transaccionRepository, never()).save(any());
    }

    @Test
    void crearPedido_CarritoConProductos_RetornaPedidoGuardado() {

        String correo = "prueba@pandora.com";

        Usuario usuario = mock(Usuario.class);

        Producto producto = mock(Producto.class);
        when(producto.getNombreProducto()).thenReturn("Polo Pandora");

        VarianteProducto variante = mock(VarianteProducto.class);
        when(variante.getProducto()).thenReturn(producto);

        DetalleCarrito detalleCarrito = mock(DetalleCarrito.class);
        when(detalleCarrito.getVarianteProducto()).thenReturn(variante);
        when(detalleCarrito.getPrecioUnitario()).thenReturn(new BigDecimal("25.00"));
        when(detalleCarrito.getCantidad()).thenReturn(2);

        Carrito carrito = mock(Carrito.class);
        when(carrito.getUsuario()).thenReturn(usuario);
        when(carrito.getDetalles()).thenReturn(List.of(detalleCarrito));

        when(carritoService.buscarCarritoPorUsuario(correo))
                .thenReturn(carrito);

        RequestPedido request = RequestPedido.builder()
                .informacionAdicional("Entregar en recepción")
                .departamentoEntrega("Lima")
                .distritoEntrega("Miraflores")
                .direccionEntrega("Av. Principal 123")
                .build();

        when(pedidoRepository.save(any(Pedido.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        Pedido resultado = pedidoService.crearParaPago(correo, request);

        assertNotNull(resultado);
        assertEquals(new BigDecimal("50.00"), resultado.getPagoTotal());
        assertEquals(1, resultado.getDetalles().size());

        DetallePedido detalle = resultado.getDetalles().get(0);

        assertEquals("Polo Pandora", detalle.getNombreProducto());
        assertEquals(new BigDecimal("25.00"), detalle.getPrecioUnitario());
        assertEquals(2, detalle.getCantidad());
        assertEquals(new BigDecimal("50.00"), detalle.getPagoSubtotal());

        verify(pedidoRepository).save(any(Pedido.class));

        ArgumentCaptor<Transaccion> captor =
                ArgumentCaptor.forClass(Transaccion.class);

        verify(transaccionRepository).save(captor.capture());

        Transaccion transaccion = captor.getValue();

        assertEquals(EstadoTransaccion.PENDIENTE, transaccion.getEstadoTransaccion());
        assertEquals(new BigDecimal("50.00"), transaccion.getMonto());
        assertSame(resultado, transaccion.getPedido());
    }

}
