# Ferretería - API REST de Inventario

API REST para gestionar el inventario de una ferretería: categorías, proveedores,
productos, movimientos de inventario (entradas, salidas y ajustes) y reportes.

Proyecto colaborativo de la asignatura Ingeniería de Software.

## Tecnologías

- Java 17
- Spring Boot 4.1 (Spring Web MVC, Spring Data JPA, Bean Validation, Actuator)
- PostgreSQL 16 y Flyway (migraciones)
- Swagger UI (springdoc-openapi)
- JUnit 5, Mockito y H2 (solo para pruebas)
- Docker y Docker Compose
- Postman

## Cómo ejecutar

### Con Docker (recomendado)

Levanta PostgreSQL y la API juntos:

```
docker compose up --build
```

- API: http://localhost:8080
- Swagger UI: http://localhost:8080/swagger-ui.html
- Estado: http://localhost:8080/actuator/health

Para cambiar usuario, contraseña o puertos, copie `.env.example` como `.env` y edítelo.

### Desde el IDE

1. Levante solo la base de datos: `docker compose up db`
2. Ejecute `InventarioApplication` desde el IDE, o en consola:
   - Windows: `.\mvnw.cmd spring-boot:run`
   - Linux/Mac: `./mvnw spring-boot:run`

### Pruebas

No necesitan Docker ni PostgreSQL: usan H2 en memoria en modo PostgreSQL.

```
.\mvnw.cmd test
```

### Colección de Postman

En `docs/postman/` están la colección (`Ferreteria.postman_collection.json`) y el entorno
(`Ferreteria-local.postman_environment.json`, con `baseUrl = http://localhost:8080`).

1. Levantar la API con Docker.
2. En Postman: *Import* → seleccionar los dos archivos → elegir el entorno `Ferreteria-local`.
3. Ejecutar la carpeta **0. Flujo de demostración** con el *Collection Runner*. Crea sus propios
   datos con un sufijo único, así que se puede repetir sin borrar la base, y guarda los ids que
   usan las demás carpetas.
4. Las carpetas 1 a 5 tienen todas las operaciones de cada módulo. Cada petición trae pruebas
   del código HTTP esperado (incluidos los errores 400, 404, 409 y 422).

## Modelo de datos

El diagrama entidad-relación está en
[`docs/diagramas/diagrama-entidad-relacion.drawio`](docs/diagramas/diagrama-entidad-relacion.drawio)
(se abre con [draw.io](https://app.diagrams.net/)).

| Tabla | Descripción |
|---|---|
| `categoria` | Agrupa los productos (herramientas, tornillería, eléctricos...) |
| `proveedor` | Empresa que surte productos |
| `producto` | Artículo con su stock actual, stock mínimo, precio y costo promedio |
| `movimiento_inventario` | Entradas, salidas y ajustes de cada producto (kardex) |

El esquema lo crea **Flyway** con los scripts de `src/main/resources/db/migration`
(`V1__esquema_inicial.sql` y `V2__datos_iniciales.sql`, con datos de ejemplo).
Hibernate solo **valida** que las entidades coincidan con las tablas (`ddl-auto: validate`).
Si una entidad necesita un cambio en la base de datos, se agrega un script nuevo
(`V3__descripcion.sql`); nunca se editan los scripts que ya están en `main`.

## Diagramas

Todos están en [`docs/diagramas`](docs/diagramas) en formato draw.io (`.drawio`).
Se abren o importan en [app.diagrams.net](https://app.diagrams.net/) con *Archivo → Abrir desde → Dispositivo*.

| Diagrama | Archivo |
|---|---|
| Casos de uso | `diagrama-casos-de-uso.drawio` |
| Entidad-relación | `diagrama-entidad-relacion.drawio` |
| Arquitectura | `diagrama-arquitectura.drawio` |
| Componentes | `diagrama-componentes.drawio` |
| Despliegue | `diagrama-despliegue.drawio` |
| Clases del módulo de movimientos | `diagrama-clases-movimientos.drawio` |
| Secuencia: registrar salida | `diagrama-secuencia-salida.drawio` |

## Estructura del proyecto

```
src/main/java/com/ferreteria/inventario
├── config/        Configuración (Swagger)
├── controller/    Controladores REST (@RestController)
├── dto/           Objetos de petición y respuesta (records con validaciones)
├── entity/        Entidades JPA (ya creadas)
├── exception/     Excepciones del negocio y manejador global de errores
├── mapper/        Conversión de entidades a DTO
├── repository/    Repositorios Spring Data JPA (ya creados)
└── service/       Lógica de negocio (interfaz + implementación)
```

Para listados paginados use `PaginaResponse.de(pagina)` (`dto/PaginaResponse.java`), así todas
las respuestas paginadas de la API tienen el mismo formato.

### Convenciones para los módulos

- **Capas:** el controlador recibe y devuelve DTO, nunca entidades. La lógica va en el
  servicio; el controlador solo delega.
- **Servicios:** una interfaz (`ProductoService`) y su implementación
  (`ProductoServiceImpl`), inyectadas por constructor.
- **Validaciones:** anotaciones de Bean Validation en los DTO (`@NotBlank`, `@Positive`...)
  y `@Valid` en el controlador.
- **Errores:** los servicios lanzan estas excepciones y el `GlobalExceptionHandler`
  arma la respuesta JSON:

  | Excepción | Código HTTP | Ejemplo |
  |---|---|---|
  | `RecursoNoEncontradoException.porId("Producto", id)` | 404 | El id no existe |
  | `RecursoDuplicadoException` | 409 | Código, NIT o nombre repetido |
  | `ReglaNegocioException` | 422 | Stock insuficiente, categoría con productos |

  Formato de la respuesta de error:

  ```json
  {
    "fecha": "2026-12-01T10:30:00",
    "estado": 404,
    "error": "Not Found",
    "mensaje": "Producto con id 99 no existe",
    "ruta": "/api/productos/99"
  }
  ```

- **Rutas:** en plural y bajo `/api`: `/api/categorias`, `/api/proveedores`,
  `/api/productos`, `/api/movimientos`, `/api/reportes`.
- **Stock:** el stock y el costo promedio de un producto **solo** los modifica el módulo de
  movimientos. El CRUD de productos no los recibe en las peticiones.
- **Pruebas:** cada servicio lleva pruebas unitarias con JUnit 5 y Mockito.

## Endpoints

La documentación interactiva de todos los endpoints está en Swagger UI
(`http://localhost:8080/swagger-ui.html`).

### Categorías y proveedores

| Método | Ruta | Descripción |
|---|---|---|
| GET | `/api/categorias?soloActivas=` | Lista las categorías por nombre |
| GET | `/api/categorias/{id}` | Una categoría |
| POST | `/api/categorias` | Crea una categoría; nombre único (409 si se repite) |
| PUT | `/api/categorias/{id}` | Actualiza una categoría |
| PATCH | `/api/categorias/{id}/estado?activo=` | Activa o desactiva |
| DELETE | `/api/categorias/{id}` | Elimina; 422 si tiene productos |
| GET, POST, PUT, PATCH, DELETE | `/api/proveedores` | Las mismas operaciones; el NIT es único (409 si se repite) |

### Productos

| Método | Ruta | Descripción |
|---|---|---|
| GET | `/api/productos?categoriaId=&soloActivos=&texto=` | Lista por nombre; `texto` busca en código o nombre |
| GET | `/api/productos/{id}` | Un producto, con `stockBajo` |
| POST | `/api/productos` | Crea un producto con stock 0; código único (409 si se repite) |
| PUT | `/api/productos/{id}` | Actualiza el catálogo; no cambia stock ni costo promedio |
| PATCH | `/api/productos/{id}/estado?activo=` | Activa o desactiva |
| DELETE | `/api/productos/{id}` | Elimina; 422 si ya tiene movimientos (se debe desactivar) |

### Reportes

| Método | Ruta | Descripción |
|---|---|---|
| GET | `/api/reportes/stock-bajo` | Productos activos con stock en el mínimo o por debajo |
| GET | `/api/reportes/valor-inventario-categoria` | Valor del inventario (stock x costo promedio) por categoría |
| GET | `/api/reportes/productos-mas-movidos` | Unidades realmente movidas por producto, de mayor a menor |

### Movimientos de inventario

| Método | Ruta | Descripción |
|---|---|---|
| POST | `/api/movimientos/entradas` | Compra: suma stock y recalcula el costo promedio ponderado |
| POST | `/api/movimientos/salidas` | Venta: resta stock; responde 422 si no alcanza |
| POST | `/api/movimientos/ajustes` | Conteo físico: el stock queda en la cantidad contada |
| GET | `/api/movimientos/{id}` | Un movimiento |
| GET | `/api/movimientos?productoId=&tipo=&desde=&hasta=&pagina=&tamano=` | Listado filtrado y paginado, del más reciente al más antiguo |
| GET | `/api/movimientos/kardex/{productoId}?desde=&hasta=` | Kardex: saldo actual, valor del inventario y movimientos en orden cronológico |

Ejemplo de entrada:

```json
POST /api/movimientos/entradas
{ "productoId": 1, "cantidad": 10, "costoUnitario": 20000, "referencia": "FAC-1023", "motivo": "Compra" }
```

Reglas:

- El stock nunca queda negativo.
- Costo promedio ponderado: `(stock x costo promedio + cantidad x costo unitario) / (stock + cantidad)`.
- Los productos por `UNIDAD`, `CAJA`, `PAQUETE` o `ROLLO` no admiten cantidades decimales;
  por `METRO`, `KILOGRAMO`, `LITRO` o `GALON`, sí.
- Un producto inactivo no admite movimientos.
- Si el movimiento deja el stock en el mínimo o por debajo, la respuesta incluye `alerta`.
  La regla está en `Producto.tieneStockBajo()`; el reporte de stock bajo aplica la misma
  condición (stock actual menor o igual al mínimo).

## Integrantes y responsables

| Integrante | Rol Scrum | Módulo | Rama |
|---|---|---|---|
| José Luis Arteta Buelvas | Scrum Master y Developer | Configuración inicial, diagramas, movimientos de inventario y colección de Postman | `chore/configuracion-inicial`, `docs/diagramas`, `feat/movimientos-inventario`, `test/coleccion-postman` |
| Hector Luis Rodriguez Rico | Developer | Categorías y proveedores | `feature/categorias-proveedores` |
| Luis Alberto Avena Suarez | Developer | Productos | `feat/productos` |
| Yoiner Cesar Solis Riveira | Product Owner y Developer | Reportes | `feat/reportes` |

## Flujo de trabajo con Git

1. Partir siempre de `main` actualizado:
   ```
   git switch main
   git pull --ff-only
   git switch -c <tipo>/<tema>
   ```
2. Commits con [Conventional Commits](https://www.conventionalcommits.org/es/v1.0.0/)
   (`feat:`, `fix:`, `test:`, `docs:`, `refactor:`, `chore:`).
3. Antes de subir, verificar que las pruebas pasan: `.\mvnw.cmd test`
4. Subir la rama y abrir un pull request hacia `main`:
   ```
   git push -u origin <tipo>/<tema>
   ```
5. Nadie hace commits directos en `main`: todo entra por pull request.

### Orden de integración

| Orden | Pull request | Rama |
|---|---|---|
| 1 | #1 | `chore/configuracion-inicial` |
| 2 | #2 | `docs/diagramas` |
| 3 | #17 | `feature/categorias-proveedores` |
| 4 | #18 | `feat/reportes` |
| 5 | #19 | `feat/productos` |
| 6 | #20 | `feat/movimientos-inventario` |
| 7 | #21 | `docs/nombres-integrantes` |
| 8 | #22 | `docs/swagger-reportes` |
| 9 | — | `test/coleccion-postman` |
