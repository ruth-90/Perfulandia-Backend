# Perfulandia Backend

Backend de la tienda online **Perfulandia**. Microservicios en Spring Boot con base de datos H2, API REST documentada en Swagger y autenticación con JWT y roles. El frontend en React está en un repositorio aparte: [Perfulandia-React](https://github.com/ruth-90/Perfulandia-React).

## Arquitectura

```
React (5173) ──► API Gateway (8080) ──► Eureka (8761) descubre los servicios
                        │
        ┌───────────────┼────────────────┬──────────────────┐
        ▼               ▼                ▼                  ▼
  Productos (8081)  Usuarios (8082)  Pedidos (8083)   Contacto (8084)
   H2 productos      H2 usuarios      H2 pedidos       H2 contactos
                     emite JWT        ──► Productos (precios y stock)
```

| Módulo | Responsabilidad |
| --- | --- |
| `eureka-server` | Registro y descubrimiento de servicios |
| `api-gateway` | Punto de entrada único `/api/v1/**`, CORS para React y balanceo `lb://` |
| `usuario-service` | Registro, login, emisión y renovación de JWT, mantenedor de usuarios |
| `producto-service` | Catálogo de perfumes y stock |
| `pedido-service` | Compras, historial y confirmación de inventario |
| `contacto-service` | Mensajes del formulario de contacto |
| `seguridad-jwt` | Biblioteca compartida que valida el JWT en Productos, Pedidos y Contacto |

Tecnologías: Java 21, Spring Boot 4.1.2, Spring Cloud 2025.1.5 (Gateway y Eureka), Spring Security, Spring Data JPA, H2, JJWT 0.12, springdoc-openapi (Swagger), BCrypt y Docker.

## Ejecutar el proyecto

**Requisitos:** Docker Desktop iniciado, conexión a internet en la primera ejecución y los puertos 5173, 8080–8084 y 8761 libres.

1. Descarga o clona este repositorio.
2. Abre PowerShell en la carpeta del proyecto y ejecuta:

   ```powershell
   powershell -ExecutionPolicy Bypass -File .\evaluar.ps1
   ```

   El script genera una clave JWT local, compila los servicios con Docker, levanta el frontend React y espera a que todo responda. La primera vez tarda varios minutos. Termina con el mensaje `Tienda disponible en http://localhost:5173/login`.

   El frontend se toma de la carpeta hermana `../Perfulandia-React` si existe. Si no existe, el script lo descarga automáticamente desde GitHub.

3. Abre **http://localhost:5173/login** e inicia sesión con un usuario de prueba.

| Acción | Comando |
| --- | --- |
| Ver estado de los contenedores | `.\evaluar.ps1 estado` |
| Detener (conserva los datos) | `.\evaluar.ps1 detener` |
| Pruebas unitarias del frontend (Vitest) | `.\evaluar.ps1 pruebas-react` |
| Borrar todo y partir de cero | `docker compose -p perfulandia-evaluacion down -v` |

<details>
<summary>En macOS o Linux</summary>

```sh
test -s .env.evaluacion || (umask 077 && printf 'PERFULANDIA_JWT_SECRET=%s\n' "$(openssl rand -hex 48)" > .env.evaluacion)
REV=cd1b12b722f4042cd7887c85db93d7e907d4182c
if test -f ../Perfulandia-React/package-lock.json; then export FRONTEND_CONTEXT=../Perfulandia-React
else test -f .frontend/Perfulandia-React-$REV/package-lock.json || (mkdir -p .frontend && curl -fsSL https://github.com/ruth-90/Perfulandia-React/archive/$REV.zip -o .frontend/react.zip && unzip -q .frontend/react.zip -d .frontend && rm .frontend/react.zip)
  export FRONTEND_CONTEXT=.frontend/Perfulandia-React-$REV; fi
docker compose --env-file .env.evaluacion -p perfulandia-evaluacion -f compose.yaml -f compose.evaluacion.yaml up -d --build
```

</details>

## Usuarios de prueba

Se crean automáticamente al iniciar con `evaluar.ps1`. Las contraseñas se guardan cifradas con BCrypt.

| Rol | Correo | Contraseña |
| --- | --- | --- |
| Administrador | adminprueba@perfulandia.cl | AdminDemo26 |
| Vendedor | vendedorprueba@perfulandia.cl | VentaDemo26 |
| Cliente (Camila Rojas) | camila.rojas.demo@duoc.cl | ClienteDemo26 |
| Cliente (Diego Soto) | diego.soto.demo@duoc.cl | ClienteDemo26 |
| Cliente (Valentina Vega) | valentina.vega.demo@duoc.cl | ClienteDemo26 |

Estas cuentas existen solo en la base local. Las cuentas creadas en el despliegue de AWS pertenecen a otra base de datos.

## Swagger

Con el proyecto en ejecución, cada servicio publica su documentación:

| Servicio | Swagger UI |
| --- | --- |
| Productos | http://localhost:8081/swagger-ui/index.html |
| Usuarios y autenticación | http://localhost:8082/swagger-ui/index.html |
| Pedidos | http://localhost:8083/swagger-ui/index.html |
| Contacto | http://localhost:8084/swagger-ui/index.html |
| Panel de Eureka | http://localhost:8761 |

Para probar endpoints protegidos:

1. En Swagger de Usuarios (8082), ejecuta `POST /api/v1/auth/login` con un usuario de prueba y copia el valor de `token`.
2. En el Swagger del servicio que quieras probar, pulsa **Authorize**, pega el token y confirma.
3. Usa **Try it out** en cualquier endpoint.

Por ejemplo, para el CRUD de productos (8081) con el token del administrador: `POST` crea (201), `GET /{id}` lee (200), `PUT /{id}` actualiza (200) y `DELETE /{id}` elimina (204).

## Seguridad: JWT y roles

- **Generación:** `POST /api/v1/auth/login` verifica la contraseña con BCrypt y el estado de la cuenta. Luego emite un JWT firmado con HMAC-SHA y una clave secreta de al menos 32 bytes. Incluye correo, rol e ID del usuario, y vence en 1 hora.
- **Verificación:** cada servicio valida la firma y el vencimiento en un filtro de Spring Security (`JwtFilter`). Las sesiones HTTP son *stateless*: el servidor no guarda sesiones. Sin token o con token inválido, la respuesta es **401**; con un rol sin permiso, es **403**.
- **Renovación:** `POST /api/v1/auth/renovar` recibe un token vigente y entrega uno nuevo con otra hora de vigencia. Antes de renovar vuelve a leer la cuenta en la base de datos, así que un usuario desactivado o con el rol cambiado no conserva sus permisos anteriores.
- **En el frontend:** React renueva el token automáticamente 2 minutos antes de que venza si el usuario estuvo activo; si el token vence o el backend responde 401, cierra la sesión y avisa "Tu sesión expiró". Las pantallas se restringen con los mismos roles de esta tabla (el vendedor solo ve Productos y Pedidos).
- La API nunca devuelve la contraseña ni su hash.

| Recurso | Público | Cliente | Vendedor | Administrador |
| --- | :-: | :-: | :-: | :-: |
| Ver catálogo de productos | ✅ | ✅ | ✅ | ✅ |
| Crear, editar o eliminar productos | | | | ✅ |
| Registrarse e iniciar sesión | ✅ | | | |
| Crear pedidos y ver los propios | | ✅ | | ✅ |
| Ver todos los pedidos | | | ✅ | ✅ |
| Confirmar pedido (descuenta stock) | | | | ✅ |
| Mantenedor de usuarios | | | | ✅ |
| Enviar mensaje de contacto | ✅ | ✅ | ✅ | ✅ |
| Gestionar mensajes de contacto | | | | ✅ |

## API REST

Todas las rutas se consumen a través del Gateway: `http://localhost:8080/api/v1`. Los recursos privados requieren el encabezado `Authorization: Bearer <token>`.

| Funcionalidad | Endpoints | Permisos y datos |
| --- | --- | --- |
| Catálogo | `GET /productos`, `GET /productos/{id}` | Público |
| Mantenedor de productos | `POST /productos`, `PUT /productos/{id}`, `DELETE /productos/{id}` | `ADMINISTRADOR`. Campos: `nombre`, `categoria`, `precio`, `stock`, `imagen`, `descripcion` |
| Registro | `POST /usuarios/registro` | Público. `rut` (se valida el dígito verificador), `nombre` (≤ 50), `correo` (≤ 100, solo `@duoc.cl`, `@profesor.duoc.cl` o `@gmail.com`), `password` (8 a 72 caracteres). Opcionales: `apellidos` (≤ 100), `fechaNacimiento` (AAAA-MM-DD, mayor de 18), `telefono`, `direccion`, `region`, `comuna` |
| Login | `POST /auth/login` | Público. Envía `correo` y `password`. Recibe `token`, `id`, `nombre`, `correo` y `rol` |
| Renovar token | `POST /auth/renovar` | Token vigente. Devuelve un token nuevo |
| Usuario actual | `GET /auth/yo` | Token vigente. Devuelve `correo` y `rol` |
| Mantenedor de usuarios | `GET`, `POST /admin/usuarios`; `GET`, `PUT`, `DELETE /admin/usuarios/{id}` | `ADMINISTRADOR`. Mismos campos y reglas del registro, más `rol` (`CLIENTE`, `VENDEDOR` o `ADMINISTRADOR`). Al editar, omitir `password` o `rol` conserva el valor actual. Un administrador no puede modificar ni eliminar su propia cuenta (403) |
| Compra | `POST /pedidos` | `CLIENTE` o `ADMINISTRADOR`. Envía `items` (`productoId`, `cantidad`), `entrega` y `metodoPago` |
| Historial | `GET /pedidos/mis-pedidos`, `GET /pedidos/{id}` | El cliente ve solo sus pedidos |
| Listado general | `GET /pedidos` | `VENDEDOR` o `ADMINISTRADOR` |
| Confirmar inventario | `PUT /pedidos/{id}/confirmacion` | `ADMINISTRADOR`. El pedido pasa a `CONFIRMADO` |
| Contacto | `POST /contactos`; `GET`, `PATCH /{id}/estado`, `DELETE /contactos/{id}` | Envío público: `nombre` (≤ 100), `comentario` (≤ 500) y `correo` opcional (≤ 100) solo de `@duoc.cl`, `@profesor.duoc.cl` o `@gmail.com`. La gestión es solo para `ADMINISTRADOR` |

Las validaciones de la API son las mismas que aplican los formularios de React, así que la API rechaza exactamente lo mismo que la pantalla (respuesta 400 con el detalle del error).

### Lógica de negocio de pedidos

- El cliente envía solo IDs de productos y cantidades. **El servidor consulta los precios reales** en Productos, calcula el subtotal en pesos chilenos y cobra $3.990 de despacho si el subtotal es menor a $40.990.
- El pedido se crea `PENDIENTE`. Al confirmarlo, Productos descuenta el stock de todas las líneas en **una sola transacción**. Si falta stock, responde **409** y no descuenta nada.
- Repetir la confirmación de un mismo pedido no descuenta el stock dos veces.
- Cada detalle guarda el precio del momento de la compra, así que el historial no cambia aunque el producto cambie después.

## Desarrollo sin Docker

El POM raíz centraliza las versiones de todos los módulos. Desde la raíz:

```powershell
.\eureka-server\mvnw.cmd -f pom.xml package
```

Ejecuta cada servicio desde su carpeta con `java -jar target/<servicio>-0.0.1-SNAPSHOT.jar`, en este orden: `eureka-server`, `producto-service`, `usuario-service`, `pedido-service`, `contacto-service` y `api-gateway`.

| Variable | Uso |
| --- | --- |
| `PERFULANDIA_JWT_SECRET` | Clave JWT compartida (≥ 32 bytes). Debe ser la misma en Usuarios, Productos, Pedidos y Contacto |
| `PERFULANDIA_ADMIN_ENABLED=true` y `PERFULANDIA_ADMIN_PASSWORD` | Crean el administrador de prueba |
| `PERFULANDIA_VENDEDOR_PASSWORD` | Crea el vendedor de prueba |
| `PERFULANDIA_CLIENTE_PASSWORD` | Crea los tres clientes de prueba |
| `APP_SEED_ENABLED=true` | Carga el catálogo inicial de perfumes en una base vacía |
| `FRONTEND_ORIGINS` | Orígenes permitidos por CORS en el Gateway (por defecto `http://localhost:5173`) |
| `PRODUCTOS_URL` | URL con la que Pedidos llega a Productos (por defecto `http://localhost:8081`) |

### Perfiles

| Perfil | Uso |
| --- | --- |
| `dev` (predeterminado) | Desarrollo y demostración: Swagger activo, SQL en consola y cuentas de prueba opcionales |
| `prod` | Swagger y panel de Eureka desactivados. Exige `PERFULANDIA_JWT_SECRET` y `FRONTEND_ORIGINS` externos |
