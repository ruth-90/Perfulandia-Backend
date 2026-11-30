# Perfulandia Backend

## Descargar y evaluar el proyecto

La entrega local incluye Spring Boot, Eureka, React, Swagger y cinco cuentas de demostración. Se necesita Docker Desktop con contenedores Linux y Compose 2.17 o superior, conexión a internet durante la primera compilación y los puertos 5173, 8080–8084 y 8761 disponibles. Los datos de evaluación se guardan en volúmenes del proyecto `perfulandia-evaluacion`.

1. Extrae el ZIP del backend. Si descargaste también el ZIP del frontend, extrae ambos en la misma carpeta para obtener las carpetas hermanas `Perfulandia-Backend` y `Perfulandia-React`. Con solo el backend, `evaluar.ps1` descarga automáticamente desde GitHub la revisión pública de React usada para esta entrega (carpeta `.frontend`, no requiere Git).
2. Abre PowerShell en la carpeta que contiene `evaluar.ps1`, inicia Docker Desktop y ejecuta `powershell -ExecutionPolicy Bypass -File .\evaluar.ps1`. El script genera una clave JWT local, compila los servicios y espera al registro en Eureka.
3. Abre [la tienda](http://localhost:5173/login). Usa estas credenciales **locales**. Las cuentas y claves creadas en AWS pertenecen a otra base de datos.

| Rol | Correo | Clave de laboratorio |
| --- | --- | --- |
| Administrador | adminprueba@perfulandia.cl | AdminDemo26 |
| Vendedor | vendedorprueba@perfulandia.cl | VentaDemo26 |
| Cliente, Camila Rojas | camila.rojas.demo@duoc.cl | ClienteDemo26 |
| Cliente, Diego Soto | diego.soto.demo@duoc.cl | ClienteDemo26 |
| Cliente, Valentina Vega | valentina.vega.demo@duoc.cl | ClienteDemo26 |

4. Opcional: `.\evaluar.ps1 pruebas-react` ejecuta la suite de Vitest del frontend. Si PowerShell bloquea los scripts, usa el prefijo `powershell -ExecutionPolicy Bypass -File`.
5. Para terminar, `.\evaluar.ps1 detener` conserva los datos. Repite el comando de inicio para continuar. Para borrar todo y partir de cero: `docker compose -p perfulandia-evaluacion down -v`.

En macOS o Linux, desde Bash en la raíz del backend:

```sh
test -s .env.evaluacion || (umask 077 && printf 'PERFULANDIA_JWT_SECRET=%s\n' "$(openssl rand -hex 48)" > .env.evaluacion)
REV=cd1b12b722f4042cd7887c85db93d7e907d4182c
if test -f ../Perfulandia-React/package-lock.json; then export FRONTEND_CONTEXT=../Perfulandia-React
else test -f .frontend/Perfulandia-React-$REV/package-lock.json || (mkdir -p .frontend && curl -fsSL https://github.com/ruth-90/Perfulandia-React/archive/$REV.zip -o .frontend/react.zip && unzip -q .frontend/react.zip -d .frontend && rm .frontend/react.zip)
  export FRONTEND_CONTEXT=.frontend/Perfulandia-React-$REV; fi
evaluar() { docker compose --env-file .env.evaluacion -p perfulandia-evaluacion -f compose.yaml -f compose.evaluacion.yaml "$@"; }
evaluar up -d --build
evaluar ps
evaluar exec -T frontend npm run test:run -- --maxWorkers=1 --testTimeout=20000
```

Espera al registro de los servicios (1–2 minutos) antes de iniciar sesión. [Panel de Eureka](http://localhost:8761). Desde el navegador, Swagger está disponible en los puertos [8081 para Productos](http://localhost:8081/swagger-ui/index.html), [8082 para Usuarios](http://localhost:8082/swagger-ui/index.html), [8083 para Pedidos](http://localhost:8083/swagger-ui/index.html) y [8084 para Contacto](http://localhost:8084/swagger-ui/index.html).

El ejemplo del profesor separa usuarios y productos y usa Axios con JWT para las rutas privadas. Perfulandia conserva esa separación y usa un Gateway como entrada común, con Eureka para descubrir los servicios.

## Desarrollo local

El POM raíz centraliza Java 21, Spring Boot 4.1.2, Spring Cloud 2025.1.5 y las versiones de las bibliotecas compartidas. Desde la raíz, ejecuta `.\eureka-server\mvnw.cmd -f pom.xml package` para compilar, probar y empaquetar todos los servicios. El repositorio incluye una biblioteca interna de validación JWT que se construye en el mismo reactor Maven.

Si Maven no encuentra `seguridad-jwt:0.0.1-SNAPSHOT` al compilar Producto desde su carpeta, instala la biblioteca y su POM padre desde la raíz con `.\producto-service\mvnw.cmd -pl seguridad-jwt -am install`. Después puedes ejecutar `.\mvnw.cmd -U clean compile` desde `producto-service`.

Ejecuta cada JAR desde la carpeta de su módulo con `java -jar target/<servicio>-0.0.1-SNAPSHOT.jar`. Inicia `eureka-server` (8761), luego `producto-service` (8081), `usuario-service` (8082), `pedido-service` (8083), `contacto-service` (8084) y `api-gateway` (8080). Usar cada carpeta como directorio de trabajo conserva la ubicación de sus archivos H2.

La URL base de Axios para el Gateway es `http://localhost:8080/api/v1`. CORS permite React en localhost y 127.0.0.1 por el puerto 5173. Define `FRONTEND_ORIGINS` en el Gateway para configurar otro origen.

Pedidos consulta Productos por HTTP en el puerto 8081. En Docker, usa `PRODUCTOS_URL` con la dirección accesible desde el contenedor. Comparte la misma clave JWT entre Usuarios, Productos, Pedidos y Contacto.

Para crear la cuenta administrativa de demostración (`adminprueba@perfulandia.cl`), define `PERFULANDIA_ADMIN_ENABLED=true` y `PERFULANDIA_ADMIN_PASSWORD` antes de iniciar Usuarios. Para crear `vendedorprueba@perfulandia.cl`, define `PERFULANDIA_VENDEDOR_PASSWORD`. El registro público crea cuentas de cliente.

Para cargar el catálogo de ejemplo en una base nueva, inicia Productos con `APP_SEED_ENABLED=true`. Desactiva esa opción después de la carga si quieres que las eliminaciones se conserven en los próximos arranques.

## Perfiles y Docker

H2 guarda los datos en archivos. Las rutas y la observación de Eureka se configuran en cada módulo y los archivos de base de datos conservan su ubicación al cambiar de perfil.

| Perfil | Uso | Configuración |
| --- | --- | --- |
| `dev` | Desarrollo y demo académica. Es el perfil predeterminado | Swagger disponible, registro SQL y carga opcional de catálogo y cuentas de demostración |
| `prod` | Ejecución con configuración externa | Swagger y panel de Eureka deshabilitados. Los servicios requieren una clave JWT externa y el Gateway usa el origen autorizado que se entregue en `FRONTEND_ORIGINS` |

Para activar `prod`, define `SPRING_PROFILES_ACTIVE=prod` para los servicios. Usa la misma `PERFULANDIA_JWT_SECRET` de al menos 32 bytes para Usuarios, Productos, Pedidos y Contacto. Configura `FRONTEND_ORIGINS` en el Gateway con la URL de React. Crea las cuentas de los roles antes de ejecutar la demo con este perfil usando la misma base persistente.

Cada servicio tiene un Dockerfile. Desde la raíz, define `PERFULANDIA_JWT_SECRET` con al menos 32 bytes y ejecuta `docker compose up --build -d`. Compose publica el Gateway en el puerto 8080, deja Eureka disponible localmente en 8761 y mantiene los cuatro servicios de negocio en su red interna. Los datos H2 se guardan en volúmenes separados. Usa `docker compose ps` y el panel de Eureka para comprobar el registro antes de probar las rutas.

## Swagger y roles

Desde un arranque local, abre `/swagger-ui/index.html` en los puertos 8081 a 8084. En Swagger usa **Authorize** con el JWT que devuelve Usuarios. Las escrituras de productos y la gestión de mensajes están reservadas al administrador. El vendedor puede consultar el listado y el detalle de productos y pedidos. El cliente puede crear pedidos y consultar los propios.

El vendedor consulta precio y stock de los productos y ve las líneas, cantidades, estado, método de pago, despacho y total de cada pedido. La API reserva la administración de usuarios, productos y mensajes al administrador, y la compra a clientes y administradores.

## Contrato para React

| Pantalla | Rutas relativas a /api/v1 | Campos y permisos |
| --- | --- | --- |
| Catálogo y detalle | `GET /productos`, `GET /productos/{id}` | `id`, `nombre`, `categoria`, `precio`, `stock`, `imagen`, `descripcion` |
| Mantenedor de productos | `POST /productos`, `PUT /productos/{id}`, `DELETE /productos/{id}` | JWT de `ADMINISTRADOR`. Usa el ID del producto para editar o eliminar |
| Contacto | `POST /contactos` | `nombre`, `correo`, `comentario` |
| Registro | `POST /usuarios/registro` | `rut`, `nombre`, `correo`, `password`. Campos opcionales `apellidos`, `fechaNacimiento`, `telefono`, `direccion`, `region`, `comuna` |
| Login | `POST /auth/login` | Envía `correo` y `password`. Recibe `token`, `id`, `nombre`, `correo` y `rol` |
| Renovación de sesión | `POST /auth/renovar` | JWT vigente en `Authorization`. Devuelve un token nuevo con una hora de vigencia, usando el rol y estado actuales de la cuenta. Token ausente, alterado o vencido: 401 |
| Usuario actual | `GET /auth/yo` | JWT vigente. Devuelve `correo` y `rol` |
| Mantenedor de usuarios | `GET /admin/usuarios`, `POST /admin/usuarios`, `GET /admin/usuarios/{id}`, `PUT /admin/usuarios/{id}`, `DELETE /admin/usuarios/{id}` | JWT de `ADMINISTRADOR`. La edición y eliminación se aplican a clientes |
| Compra | `POST /pedidos` | JWT de `CLIENTE` o `ADMINISTRADOR`. Envía `items`, `entrega` y `metodoPago` |
| Historial | `GET /pedidos/mis-pedidos`, `GET /pedidos/{id}`, `GET /pedidos` | El cliente consulta sus pedidos. Administrador y vendedor pueden consultar el listado general y sus detalles |
| Confirmación de inventario | `PUT /pedidos/{id}/confirmacion` | JWT de `ADMINISTRADOR`. Sin cuerpo. Devuelve el pedido en estado `CONFIRMADO` |

Envía `Authorization: Bearer <token>` para los recursos privados. La fecha de nacimiento usa `AAAA-MM-DD`. Las contraseñas nuevas requieren 8 a 72 caracteres con un máximo de 72 bytes. Omite `password` al editar para conservar la anterior.

Para crear un pedido, mapea cada elemento del carrito a `{ productoId, cantidad }`. En `entrega` envía `nombre`, `telefono`, `region`, `comuna`, `direccion` y el `correo` opcional. El servidor calcula el subtotal con precios expresados en pesos chilenos enteros y cobra $3.990 de despacho para subtotales bajo $40.990. La respuesta devuelve el identificador, el estado, la fecha, los artículos, la entrega y los importes. El pedido queda `PENDIENTE`. Al confirmarlo, Productos descuenta todas las líneas en una transacción. Si falta inventario, la confirmación devuelve HTTP 409. Si se pierde la respuesta, repetir la confirmación con el mismo ID permite recuperar el resultado sin descontar stock dos veces. La confirmación registra el movimiento de inventario. El procesamiento de pagos queda fuera de este flujo.


## Estado de Perfulandia React

En la carpeta hermana `Perfulandia-React`, el catálogo, el registro, el login, los pedidos y Contacto usan el Gateway. En desarrollo, React apunta a `http://localhost:8080/api/v1`. La compilación de producción usa `/api/v1` del mismo sitio. Si el Gateway está en otro origen, define `VITE_API_URL` antes de compilar.

El cliente entra al catálogo y consulta sus compras en Mis pedidos. El vendedor entra al listado de pedidos y puede consultar el catálogo. El administrador entra al panel y puede confirmar inventario desde Pedidos. Cada ruta consulta la API con el JWT de la sesión. El mantenedor de usuarios de React sigue usando datos locales.
