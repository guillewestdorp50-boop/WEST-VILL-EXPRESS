# WEST-VILL EXPRESS

Aplicación web progresiva (PWA) independiente para la tienda WEST-VILL EXPRESS.

## Estado inicial

- Interfaz mobile-first con el chat como pantalla principal.
- Estética conversacional original: encabezado azul grisáceo, fondo claro y globos diferenciados.
- Respuestas de demostración en el navegador.
- Navegación inicial: Chat, Productos y Mi pedido.
- Manifest e instalación PWA con caché offline básica.

## Importante

Esta primera versión es una base visual y funcional de interfaz. Todavía no incluye cuentas, base de datos, inventario real, pagos ni envío de pedidos. No publicar productos, precios, horarios o disponibilidad hasta cargar y verificar los datos reales del comercio.

El repositorio y la aplicación son independientes de WEST-VILL VIAJES.

## Desarrollo

No requiere dependencias ni build: abrir `index.html` en un servidor estático. Para probar instalación PWA y service worker, servir por HTTPS.

## Próximas etapas

1. Definir personaje y tono de atención del chat.
2. Cargar catálogo real y stock propio.
3. Implementar pedidos, ventas y caja.
4. Conectar almacenamiento/backend propio y autenticación administrativa.
5. Preparar publicación y empaquetado Android.