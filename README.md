# Nudora · Servidor (API REST)

Servidor de **Nudora**, una aplicación para registrar ingresos y gastos personales, desarrollada como Trabajo de Fin de Grado del ciclo de Desarrollo de Aplicaciones Multiplataforma (Digitech, curso 2026/2027).

Este repositorio contiene la API REST y el script de la base de datos. La aplicación Android que la consume está en **[Nudora-Android](https://github.com/BryanSteve67/Nudora-Android)**.

| Tecnología | Versión |
|---|---|
| Java (Eclipse Temurin) | 25.0.5 |
| Spring Boot | 4.1.2 |
| PostgreSQL | 18.3 |

## Requisitos

- JDK 25 (se usó Eclipse Temurin 25.0.5).
- PostgreSQL 18 y pgAdmin (o cualquier otro cliente SQL).
- IntelliJ IDEA (se usó la versión 2025.3.3).
- Puertos libres: 8081 (servidor) y 5432 (PostgreSQL).

## 1. Base de datos

Conectado a PostgreSQL con el usuario administrador `postgres`, crear el usuario de la aplicación y las dos bases de datos. `finanzas_db` es la de uso normal y `finanzas_test` la usan solo las pruebas automáticas:

```sql
CREATE ROLE d_bosch LOGIN PASSWORD 'contraseña_elegida';
CREATE DATABASE finanzas_db   OWNER d_bosch ENCODING 'UTF8';
CREATE DATABASE finanzas_test OWNER d_bosch ENCODING 'UTF8';
```

Después, conectado como `d_bosch`, ejecutar el script [`bd/esquema_bd_v1.sql`](bd/esquema_bd_v1.sql) **en cada una de las dos bases**. El script va dentro de una transacción: si algo falla, no queda nada a medias. Para confirmar antes en qué base se está:

```sql
SELECT current_database(), current_user;
```

No hace falta cargar datos: cada usuario nuevo recibe 13 categorías iniciales al registrarse.

## 2. Variables de entorno

Los secretos **no están en el repositorio**. `application.properties` solo tiene marcadores que se rellenan al arrancar con dos variables de entorno:

| Variable | Contenido |
|---|---|
| `DB_PASSWORD` | La contraseña de `d_bosch` elegida en el paso anterior |
| `JWT_SECRET` | Clave para firmar los tokens; **mínimo 32 bytes** o el servidor no arranca |

## 3. Arranque

1. Abrir la carpeta del proyecto en IntelliJ IDEA y esperar a que Maven descargue las dependencias.
2. Comprobar que el SDK del proyecto es Java 25 (*File → Project Structure*).
3. En *Run → Edit Configurations*, en la configuración de `FinanzasApplication`, añadir en *Environment variables*: `DB_PASSWORD=...;JWT_SECRET=...`
4. Ejecutar `FinanzasApplication`.
5. Comprobar que responde: `GET http://localhost:8081/api/health` debe devolver `{"estado":"OK"}`.

Alternativa sin IntelliJ (no verificada durante el proyecto), desde PowerShell y con `JAVA_HOME` apuntando a un JDK 25:

```powershell
$env:DB_PASSWORD = "..."
$env:JWT_SECRET  = "..."
.\mvnw.cmd spring-boot:run
```

## 4. Pruebas

El proyecto tiene **78 pruebas**: 25 unitarias y 53 de integración. Las de integración envían peticiones HTTP reales y usan la base `finanzas_test`, nunca `finanzas_db`. Antes de borrar nada, comprueban que están conectadas a `finanzas_test`.

Para ejecutarlas: clic derecho sobre `src/test/java` → *Run 'All Tests'*.

> **Importante:** `DB_PASSWORD` tiene que estar también en la plantilla de JUnit (*Run → Edit Configurations → Edit configuration templates → JUnit*). Si no, las pruebas fallan con «la autentificación password falló para el usuario d_bosch».

## 5. La API

| Grupo | Rutas |
|---|---|
| Estado | `GET /api/health` |
| Autenticación | `POST /api/auth/registro`, `POST /api/auth/login` |
| Usuario | `GET /api/usuarios/me` |
| Cuentas | `GET`, `POST /api/cuentas` · `GET`, `PUT`, `DELETE /api/cuentas/{cuentaId}` |
| Categorías | `GET`, `POST /api/categorias` · `GET`, `PUT`, `DELETE /api/categorias/{categoriaId}` |
| Transacciones | `GET`, `POST /api/cuentas/{cuentaId}/transacciones` · `GET`, `PUT`, `DELETE /api/cuentas/{cuentaId}/transacciones/{transaccionId}` |

Salvo el estado, el registro y el inicio de sesión, todas las rutas exigen la cabecera `Authorization: Bearer <token>`. El token se obtiene al iniciar sesión y dura 24 horas. Cada usuario solo ve sus propios datos: pedir un recurso de otro usuario devuelve 404.

El contrato completo (cuerpos, respuestas, errores y validaciones) está en el anexo A de la memoria del proyecto.

## Conectar la aplicación Android

Con el servidor arrancado, la aplicación lo encuentra sola desde el emulador (`http://10.0.2.2:8081/`). Para usarla en un teléfono real, sigue el apartado *Teléfono real* del [README de Nudora-Android](https://github.com/BryanSteve67/Nudora-Android#3-teléfono-real).
