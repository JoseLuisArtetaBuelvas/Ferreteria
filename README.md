# Ferretería - API REST de Inventario

API REST para gestionar el inventario de una ferretería: categorías, proveedores,
productos, movimientos de inventario (entradas, salidas y ajustes) y reportes.

Proyecto colaborativo de la asignatura Ingeniería de Software.

## Tecnologías

- Java 17
- Spring Boot 3 (Spring Web, Spring Data JPA, Bean Validation)
- PostgreSQL
- JUnit 5 y Mockito
- Docker y Docker Compose
- Postman

## Módulos y responsables

| Módulo | Rama | Responsable |
|---|---|---|
| Configuración inicial | `chore/configuracion-inicial` | Integrante 1 |
| Categorías y proveedores | `feat/categorias-proveedores` | Integrante 2 |
| Productos | `feat/productos` | Integrante 3 |
| Movimientos de inventario | `feat/movimientos-inventario` | Integrante 1 |
| Reportes y colección de Postman | `feat/reportes`, `test/coleccion-postman` | Integrante 4 |

## Flujo de trabajo con Git

1. Partir siempre de `main` actualizado:
   ```
   git switch main
   git pull --ff-only
   git switch -c <tipo>/<tema>
   ```
2. Commits con [Conventional Commits](https://www.conventionalcommits.org/es/v1.0.0/)
   (`feat:`, `fix:`, `test:`, `docs:`, `refactor:`, `chore:`).
3. Subir la rama y abrir un pull request hacia `main`:
   ```
   git push -u origin <tipo>/<tema>
   ```
4. Nadie hace commits directos en `main`: todo entra por pull request.

### Orden de integración

1. `chore/configuracion-inicial`
2. `feat/productos` y `feat/categorias-proveedores` (en paralelo)
3. `feat/movimientos-inventario`
4. `feat/reportes` y `test/coleccion-postman`
