# 📚 Biblioteca IA Backend

Backend de gestión de biblioteca con **chatbot de recomendación de libros potenciado por Gemini**. Una misma `GEMINI_API_KEY` permite generar embeddings y respuestas; PostgreSQL con pgvector recupera los libros reales del catálogo. El backend coordina la consulta, el historial y la persistencia.

## 🚀 Tecnologías

- **Java 17** y **Spring Boot 4.1.1**
- **PostgreSQL** (AWS RDS) con la extensión **pgvector** para búsqueda por similitud de vectores
- **Spring Security + JWT** para autenticación stateless
- **Google Gemini** — `gemini-3.5-flash-lite` para respuestas y `gemini-embedding-001` para embeddings de texto de 1536 dimensiones.
- **Lombok** y **Maven** (wrapper `mvnw` incluido)

## 📋 Requisitos previos

- JDK 17 o superior
- Maven (o usa el wrapper `mvnw` / `mvnw.cmd` incluido, no requiere instalación)
- Acceso a la base de datos PostgreSQL (AWS RDS)
- Una API key válida de Gemini, con acceso a ambos modelos.

## ⚙️ Configuración

Toda la configuración vive en `src/main/resources/application.properties` y se puede sobrescribir con variables de entorno:

| Variable de entorno | Descripción | Valor por defecto |
|---|---|---|
| `DB_URL` | URL JDBC de PostgreSQL | RDS de AWS (ver `application.properties`) |
| `DB_USERNAME` | Usuario de la BD | `postgres` |
| `DB_PASSWORD` | Contraseña de la BD | (ver `application.properties`) |
| `GEMINI_API_KEY` | API key de Google para embeddings y respuestas | vacía |
| `GEMINI_CHAT_MODEL` | Modelo de respuestas | `gemini-3.5-flash-lite` |
| `GEMINI_CHAT_FALLBACK_MODEL` | Respaldo opcional de Gemini ante HTTP 503 | vacío |
| `GEMINI_THINKING_BUDGET` | Presupuesto opcional de razonamiento; `-1` omite el parámetro | `-1` |
| `GEMINI_EMBEDDING_MODEL` | Modelo de embeddings | `gemini-embedding-001` |
| `GEMINI_EMBEDDING_DIMENSIONS` | Dimensiones del embedding | `1536` |
| `GEMINI_REINTENTOS` | Reintentos ante 503/429 de la API | `3` |
| `JWT_SECRET` | Secreto para firmar tokens JWT | (ver `application.properties`) |
| `JWT_EXPIRATION` | Duración del token en ms | `86400000` (24 h) |

### 🔑 Configuración de Gemini

El chatbot necesita una clave de Google Gemini para embeddings y respuestas. Se crea en [Google AI Studio](https://aistudio.google.com/apikey); las claves de otros proveedores no sirven para esta API.

**La key NO se sube al repositorio.** Colócala en el archivo **`.env`** en la **raíz del proyecto** (junto al `pom.xml`). Ese archivo está ignorado por git y la aplicación lo carga automáticamente al iniciar:

```env
GEMINI_API_KEY=tu_api_key_de_gemini_aqui
GEMINI_CHAT_MODEL=gemini-3.5-flash-lite
GEMINI_EMBEDDING_MODEL=gemini-embedding-001
GEMINI_EMBEDDING_DIMENSIONS=1536
GEMINI_THINKING_BUDGET=-1
```

> 💡 Puedes usar `.env.example` como plantilla: copia el archivo como `.env` y completa los valores.
>
> Mantén la clave en `.env` o en variables de entorno; no la subas a git. Reinicia el backend después de cambiar la configuración. El catálogo debe tener embeddings generados antes de usar el chat.

Si el IDE inicia Java desde la carpeta `TIC`, el backend también busca su `.env` a partir de la ubicación de sus clases en `target/classes`. Las variables de entorno y las propiedades Java explícitas mantienen su prioridad.

## 🛠️ Pasos para ejecutar

### 1. Clonar el repositorio

```bash
git clone <url-del-repositorio>
cd biblioteca-ia-backend
```

### 2. Compilar

```bash
# Windows (PowerShell)
.\mvnw.cmd compile

# Linux / macOS
./mvnw compile
```

### 3. Ejecutar las pruebas

```bash
.\mvnw.cmd test
```

> Las pruebas necesitan que la base de datos esté accesible (el test `contextLoads` levanta el contexto completo de Spring).

### 4. Iniciar la aplicación

> Si ya creaste tu `.env` con la API key (paso anterior), no necesitas exportar nada: la app la carga sola. Solo ejecuta:

**Windows (PowerShell):**

```powershell
.\mvnw.cmd spring-boot:run
```

**Linux / macOS:**

```bash
./mvnw spring-boot:run
```

**Alternativa sin `.env`** — pasar la configuración mediante variables de entorno:

```powershell
# Windows (PowerShell)
$env:GEMINI_API_KEY="tu_api_key_de_gemini_aqui"
.\mvnw.cmd spring-boot:run
```

```bash
# Linux / macOS
export GEMINI_API_KEY="tu_api_key_de_gemini_aqui"
./mvnw spring-boot:run
```

La aplicación queda disponible en **http://localhost:8080**.

### 5. Verificar que está viva

```bash
curl http://localhost:8080/api/libros
```

## 📡 Endpoints principales

| Método | Ruta | Acceso | Descripción |
|---|---|---|---|
| POST | `/api/auth/registrar` | Público | Registro de usuario |
| POST | `/api/auth/login` | Público | Login — devuelve JWT |
| GET | `/api/libros` | Público | Catálogo de libros |
| GET | `/api/libros/filtrar?titulo=&editorial=&genero=&orden=` | Público | Filtrar catálogo |
| GET | `/api/libros/{id}/ejemplares/disponibles` | Público | Ejemplares disponibles de un libro |
| GET | `/api/ejemplares/disponibles` | Público | Ejemplares disponibles |
| GET | `/api/ubicaciones` | Público | Ubicaciones físicas |
| POST/PUT/DELETE | `/api/libros/**` | ADMIN | CRUD de libros |
| POST/PUT/DELETE | `/api/ejemplares/**` | ADMIN | CRUD de ejemplares |
| POST | `/api/reservas/crear?usuarioId=&ejemplarId=&fechaRecojo=` | Autenticado | Crear reserva |
| GET | `/api/reservas` | ADMIN / BIBLIOTECARIO | Listar reservas |
| GET | `/api/reservas/pendientes` | ADMIN / BIBLIOTECARIO | Reservas pendientes |
| PUT | `/api/reservas/{id}` | ADMIN / BIBLIOTECARIO | Registrar devolución |
| GET | `/api/usuarios` | ADMIN / BIBLIOTECARIO | Listar usuarios |
| PUT | `/api/usuarios/{id}/activar` \| `/desactivar` | ADMIN / BIBLIOTECARIO | Activar/desactivar usuario |
| **POST** | **`/api/chat/mensaje`** | **Autenticado** | **💬 Chatear con el bot de recomendaciones** |
| GET | `/api/chat/historial?limite=30` | Autenticado | Historial de conversación |
| POST | `/api/chat/embeddings/regenerar` | ADMIN | Regenerar embeddings del catálogo |

### Ejemplo: conversar con el chatbot

```bash
# 1. Login para obtener el token
curl -X POST http://localhost:8080/api/auth/login \
  -H "Content-Type: application/json" \
  -d '{"username":"tu_correo@ejemplo.com","password":"tu_password"}'

# 2. Enviar un mensaje al chatbot (usa el token del paso anterior)
curl -X POST http://localhost:8080/api/chat/mensaje \
  -H "Content-Type: application/json" \
  -H "Authorization: Bearer <TOKEN>" \
  -d '{"mensaje":"Recomiendame un libro que me haga reflexionar"}'
```

Respuesta:

```json
{
  "respuesta": "Te recomiendo 'El Pez en el Agua' de Mario Vargas Llosa...",
  "librosSugeridos": [
    { "id": 4, "titulo": "El Pez en el Agua", "autor": "Mario Vargas Llosa", "genero": "...", "similitud": 0.6412 }
  ]
}
```

## 🤖 Cómo funciona el chatbot de recomendaciones

1. Gemini convierte el mensaje en un embedding de consulta (`RETRIEVAL_QUERY`).
2. El backend combina ese vector con el perfil de lectura del usuario, si existe, y busca candidatos mediante pgvector, excluyendo libros ya reservados y priorizando ejemplares **DISPONIBLES**. Si no hay candidatos, se amplía la búsqueda.
3. Gemini recibe los candidatos reales, los títulos reservados y los intercambios completos recientes para generar la respuesta en español. El sistema le indica que recomiende únicamente títulos del catálogo recuperado.
4. La conversación se guarda en `chat_interaccion`; `similitud` refleja la similitud coseno de los candidatos.

**Preparación inicial y al agregar o modificar libros:** genera los embeddings del catálogo como ADMIN. Esta petición envía los datos descriptivos de los libros a Gemini y guarda sus vectores en PostgreSQL. Si el catálogo no tiene embeddings disponibles, el chat muestra un error que indica este paso; no simula recomendaciones.

```bash
curl -X POST http://localhost:8080/api/chat/embeddings/regenerar -H "Authorization: Bearer <TOKEN_ADMIN>"
```

Se mantiene `gemini-embedding-001` con 1536 dimensiones para conservar la compatibilidad con las tablas existentes. Si cambias de modelo de embeddings, regenera todos los vectores y los perfiles de lectura antes de buscar, porque distintos modelos no comparten el mismo espacio vectorial.

Las pruebas locales, sin llamadas a Google ni acceso a la base de datos, se ejecutan con:

```powershell
.\mvnw.cmd '-Dtest=ChatbotServiceTests,GeminiServiceTests' test
```

Referencias: [modelos de Gemini](https://ai.google.dev/gemini-api/docs/models) y [embeddings](https://ai.google.dev/gemini-api/docs/embeddings).

## 🗄️ Base de datos (PostgreSQL + pgvector)

La BD en uso es una instancia de **AWS RDS PostgreSQL** con la extensión `pgvector` instalada.

### Migraciones con Flyway

El esquema lo gestiona **Flyway** con los scripts de `src/main/resources/db/migration`. Hibernate ya no crea ni modifica tablas: con `spring.jpa.hibernate.ddl-auto=validate` solo comprueba al arrancar que las entidades coinciden con las tablas, y si no coinciden la aplicación no arranca.

- `V1__esquema_inicial.sql` contiene el esquema completo: las tablas de JPA (`usuarios`, `role`, `user_role`, `libro`, `ejemplar`, `ubicacion`, `reserva`, `devolucion`, `danio`, `sancion`, `chat_interaccion`), la extensión `vector` y las tablas vectoriales (`libro_vector`, `perfil_vector_usuario`) con sus índices HNSW.
- **En una base vacía** (local o tests) Flyway ejecuta la V1 y crea todo.
- **En una base que ya existía sin Flyway** (RDS), la V1 **no se ejecuta**: Flyway crea la tabla `flyway_schema_history` y registra la V1 como punto de partida (`baseline-on-migrate`).

**Para cambiar el esquema** (nueva tabla, nueva columna...):

1. Modifica la entidad JPA.
2. Crea una migración nueva con el siguiente número, por ejemplo `V2__agregar_columna_x.sql`, con el `ALTER TABLE` correspondiente.
3. **Nunca** edites una migración que ya se ejecutó: Flyway detecta el cambio por su checksum y la aplicación no arranca.

Si hace falta salir del paso, `JPA_DDL_AUTO=none` desactiva la validación de Hibernate sin tocar el código.

### PostgreSQL local (con Docker)

```bash
docker run -d --name biblioteca-pgvector -p 5432:5432 \
  -e POSTGRES_DB=biblioteca_db -e POSTGRES_USER=postgres -e POSTGRES_PASSWORD=root \
  pgvector/pgvector:pg18
```

Con esos valores no hace falta configurar nada: coinciden con los de `application.properties`. Al arrancar, Flyway crea todas las tablas.

### Tests

```powershell
.\mvnw.cmd test
```

Los tests de integración (`IntegracionPostgresTest` y sus subclases) levantan automáticamente un PostgreSQL + pgvector en Docker con **Testcontainers**. Con ellos se comprueba:

- que las migraciones se aplican y que las entidades coinciden con el esquema;
- el flujo completo de préstamo (reserva → entrega → devolución → daño → sanción);
- las consultas de los reportes;
- la búsqueda vectorial.

Necesitan Docker Desktop encendido; sin Docker se omiten, no fallan.

## 📁 Estructura del proyecto

```
src/main/java/com/biblioteca/
├── BibliotecaApplication.java        # Clase principal
├── presentacion/                     # Capa de presentación
│   ├── config/                       # Configuración (CORS)
│   ├── dto/                          # Objetos de transferencia (request/response)
│   └── web/                          # Controladores REST (API)
├── negocio/                          # Capa de negocio
│   └── service/                      # AuthService, LibroService, ReservaLibroService,
│                                      # ChatbotService, GeminiService, PerfilVectorService...
├── persistencia/                     # Capa de persistencia
│   ├── entity/                       # Entidades JPA
│   ├── repository/                   # Repositorios Spring Data JPA
│   └── vector/                       # Acceso a tablas pgvector (JdbcTemplate)
└── seguridad/                        # JWT, SecurityConfig, UserDetailsService
```

## 👤 Usuario de prueba

| Usuario | Contraseña | Rol |
|---|---|---|
| `chattest@biblioteca.com` | `Chat1234!` | `ROLE_USER` |

## 🔒 Notas de seguridad

- Las API keys **nunca se suben al repositorio**: viven en el archivo `.env` (raíz del proyecto, ignorado por git) o en variables de entorno.
- Los tokens JWT expiran en 24 h por defecto (`JWT_EXPIRATION`).
- Las rutas de escritura (libros, ejemplares, usuarios, reservas) requieren roles `ADMIN` o `BIBLIOTECARIO`; el chat requiere usuario autenticado.



