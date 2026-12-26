# WEST-VILL EXPRESS

Aplicación web progresiva (PWA) independiente para la tienda WEST-VILL EXPRESS.

## Aplicación

- Chat como pantalla principal.
- Los mensajes de clientes quedan guardados para que la tienda responda personalmente.
- Si el cliente escribe, recibe el aviso: «Enseguida un supervisor te estará escribiendo».
- Catálogo compartido con productos, descripción, precio, categoría, foto y disponibilidad.
- Administración privada en `/admin.html para cargar, editar, publicar, ocultar y eliminar productos, y responder mensajes.
- Carrito de consulta del cliente; no procesa pagos ni confirma ventas.
- Copia individual por mensaje; no se permite seleccionar el texto de las burbujas.
- Ventanas y confirmaciones propias de la interfaz.
- Diseño de pantalla completa adaptable a celular y escritorio, respetando áreas seguras.
- PWA con caché offline de la interfaz.

## Infraestructura independiente

- Frontend: Render, conectado a este repositorio.
- API: Cloudflare Worker `west-vill-express-api`.
- Base de datos: Cloudflare D1 `west-vill-express-db`.
- Endpoint API: `https://west-vill-express-api.chazoncba.workers.dev/api`.

No comparte recursos ni datos con WEST-VILL VIAJES.

## Configuración de acceso administrativo

El Worker requiere el secreto `ADMIN_PASSWORD` para habilitar el inicio de sesión de administración. Configurarlo en Cloudflare:

1. Abrir **Workers & Pages** y seleccionar `west-vill-express-api`.
2. Ir a **Settings → Variables and Secrets**.
3. Agregar un secreto de tipo **Secret** con nombre `ADMIN_PASSWORD` y una clave robusta elegida por el propietario.
4. Guardar y desplegar la nueva versión del Worker.

No incluir esa clave en GitHub ni compartirla en el chat. Hasta que el secreto esté configurado, el acceso administrativo no puede iniciar sesión.

## Límites actuales

- Las fotos de producto se cargan desde la administración y se guardan junto a los datos del producto; máximo 1 MB por foto.
- El carrito es una lista de consulta, no una compra ni una reserva confirmada.
- No hay cobros online, integración de pagos ni confirmación automática de stock.
- La respuesta de los mensajes es manual por parte de la tienda; no hay IA contestando por su cuenta.

## Desarrollo

No requiere dependencias ni build para el frontend: servir los archivos por HTTPS. La API se ejecuta en Cloudflare Workers con D1.

## Android

El repositorio incluye el workflow de GitHub Actions para empaquetar la PWA en un APK WebView. El APK de prueba previo no implica que las funciones nuevas ya estén verificadas en un dispositivo físico.
