# WEST-VILL EXPRESS

Aplicación web progresiva (PWA) independiente para la tienda WEST-VILL EXPRESS.

## Interfaz y funciones

- Se conserva el diseño existente: chat como pantalla principal, navegación Chat / Productos / Mi pedido y paleta visual original.
- Saludo inicial: «¡Hola! Bienvenido a WEST-VILL EXPRESS. ¿Qué necesitás que te consigamos hoy?».
- Cuentas de vendedor y cliente con correo y contraseña.
- Los clientes se vinculan con la tienda mediante un código de invitación de un solo uso creado desde administración.
- Mensajería persistente entre clientes y vendedor, asociada a las cuentas vinculadas; sincronización entre dispositivos y sin cuota fija de mensajes.
- Catálogo compartido con nombre, descripción, precio, categoría, foto y disponibilidad.
- Administración privada en `/admin.html` para gestionar productos, crear invitaciones y responder conversaciones.
- La consulta de un producto que no figura en el catálogo se deriva a atención humana.
- Carrito de consulta: no procesa pagos ni confirma ventas.
- Copia individual por mensaje y ventanas de confirmación propias de la interfaz.
- PWA adaptable a celular y escritorio, con caché versionada.
- APK WebView generado mediante GitHub Actions; usa la misma aplicación alojada en Render.

## Infraestructura

- Repositorio: `guillewestdorp50-boop/WEST-VILL-EXPRESS`.
- Frontend: Render Static Site, rama `main`.
- Autenticación, perfiles, invitaciones, catálogo y mensajería nueva: Supabase.
- Proyecto Supabase: `pda-zona-mensajes` (región `sa-east-1`).
- Los mensajes nuevos usan exclusivamente `wve_messages` en Supabase, con RLS por pareja cliente-vendedor e identificador único de envío.
- Los 7 mensajes históricos del circuito anterior permanecen conservados en Cloudflare D1; no se borraron ni se mezclaron con cuentas sin correspondencia verificada.
- Tablas propias con prefijo `wve_` en el esquema `public`: perfiles, invitaciones, mensajes y productos.
- Las tablas de WEST-VILL EXPRESS tienen RLS y políticas de acceso vinculadas al usuario autenticado.
- No se utiliza la API anterior de Cloudflare desde la nueva interfaz.

**Separación:** WEST-VILL EXPRESS es un proyecto independiente de WEST-VILL VIAJES. La base Supabase utilizada es compartida con otros sistemas, por eso las tablas de WEST-VILL EXPRESS están aisladas por prefijo y sus políticas; no se deben modificar tablas ajenas. Cloudflare D1 conserva únicamente el circuito histórico anterior y el Worker sigue disponible como respaldo del catálogo.

## Cuenta principal

La cuenta vendedora inicial está reservada para `chazoncba@gmail.com`. Desde `/admin.html`, usar «Crear cuenta principal» con ese correo y una contraseña elegida por el propietario. Si Supabase exige confirmar el correo, abrir el mensaje recibido y luego iniciar sesión. La aplicación activa el rol de vendedor después de verificar la sesión y el correo confirmado.

No incluir contraseñas, claves privadas ni claves de servicio en GitHub. El frontend utiliza únicamente la clave publicable de Supabase; nunca usar una clave `service_role` en el navegador.

## Clientes e invitaciones

1. El vendedor inicia sesión en Administración.
2. En la pestaña Clientes, crea una invitación y comparte el código con el cliente.
3. El cliente crea su cuenta con correo, contraseña, nombre y código de invitación.
4. Una vez autenticado y vinculado, puede escribir desde el chat y recibir las respuestas de la tienda en otros dispositivos.

## Límites operativos

- Las fotos de producto se guardan como datos de imagen en el catálogo; máximo 1 MB por foto.
- El carrito es una lista de consulta, no una compra ni una reserva confirmada.
- No hay cobros online ni confirmación automática de stock.
- Los mensajes son atendidos manualmente por la tienda.
- La base conserva los mensajes; la interfaz carga el historial mediante páginas sucesivas, no con un tope fijo de 100 o 500 mensajes.

## Publicación y verificación

- Render debe desplegar automáticamente los cambios de la rama `main`.
- Tras cada publicación, comprobar el estado del deployment, abrir la PWA y probar registro, inicio de sesión, invitación, chat en dos dispositivos y gestión del catálogo.
- El código actualizado ya está en `main`; no considerar la versión publicada hasta que Render confirme un deployment con el commit nuevo.

## Android

El workflow `.github/workflows/build-apk.yml` genera un APK WebView que carga `https://west-vill-express.onrender.com/`. La PWA instalada y el APK comparten la misma cuenta y los mismos mensajes si se inicia sesión con la misma cuenta.
