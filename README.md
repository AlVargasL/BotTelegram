# Proyecto Integrador: Tienda en Línea con Microservicios y Bot de Telegram

Aplicación distribuida que implementa el dominio de una **Tienda en Línea** compuesta por tres servicios independientes comunicados mediante HTTP:
1. **Servicio Principal (`tienda`):** API REST desarrollada en Java con Spring Boot y base de datos MySQL en Aiven, desplegada en Render.
2. **Servicio Auxiliar (`servicio-auxiliar-node`):** Microservicio sin base de datos desarrollado en Node.js (Express), desplegado en Render.
3. **Bot de Telegram (`bot-telegram-java`):** Cliente interactivo en Java que se ejecuta de manera local y consume únicamente al servicio principal.

**Nota:** Se usaron **Aiven** y **Render** porque en Railway se acabo la cuota gratuita y no se puede desplegar el proyecto completo. Aiven ofrece un plan gratuito para bases de datos MySQL, mientras que Render permite desplegar aplicaciones web y servicios Node.js de manera gratuita.

---

## Arquitectura y Modelo de Datos

* **Dominio:** Tienda en línea.
* **Relación 1 a muchos (1:N):** `Categoria` $\rightarrow$ `Productos` (una categoría puede contener múltiples productos; cada producto pertenece a una sola categoría).
* **Flujo de comunicación:**
    1. El usuario envía comandos desde Telegram al bot local.
    2. El bot realiza peticiones HTTP (`GET` públicos y `POST` protegidos con Basic Auth) al servicio principal en Spring Boot.
    3. Al consultar productos, Spring Boot consulta los datos base en MySQL (Aiven) y realiza una petición HTTP (`POST /descuento`) al servicio auxiliar en Node.js para calcular el descuento en tiempo real. Si el servicio auxiliar no responde, el servicio principal entrega los productos con su precio base sin interrumpir el servicio.

---

## Tabla de Descuentos por Categoría (Servicio Auxiliar)

El servicio auxiliar recibe el precio original y el nombre de la categoría del producto, aplicando los siguientes porcentajes de descuento definidos en la lógica de negocio:

| Categoría | Palabra clave evaluada | Porcentaje de descuento |
| :--- | :--- | :---: |
| **Electrónica** | `electronica` / `electrónica` | **15%** |
| **Ropa** | `ropa` | **20%** |
| **Videojuegos** | `videojuegos` | **10%** |
| **General (otras categorías)** | Cualquier otra categoría | **5%** |

---

## Datos de Despliegue y Acceso

* **URL Servicio Principal (Spring Boot):** `https://bottelegram-1-9tlw.onrender.com`
* **URL Servicio Auxiliar (Node.js):** `https://bottelegram-qpjl.onrender.com` *(reemplaza con la URL de tu servicio `BotTelegram` en Render)*
* **Username del Bot de Telegram:** `@MiTiendaIntegradoraWEB_bot`
* **Credenciales de prueba (Basic Auth para endpoints `POST`):**
    * **Usuario:** `admin`
    * **Contraseña:** `Test12345`

---

## Endpoints Principales

### Servicio Principal (Spring Boot)
* `GET /products` — Lista todos los productos con su descuento calculado (`200 OK`, público).
* `GET /products/{id}` — Obtiene el detalle de un producto por ID (`200 OK` o `404 Not Found`, público).
* `GET /products/category/{categoryId}` — Lista los productos de una categoría (`200 OK` o `404 Not Found`, público).
* `GET /categories` — Lista todas las categorías (`200 OK`, público).
* `POST /categories` — Crea una nueva categoría (`201 Created`, requiere Basic Auth).
* `POST /products` — Crea un nuevo producto (`201 Created`, `400 Bad Request` si faltan datos, requiere Basic Auth).

### Servicio Auxiliar (Node.js)
* `POST /descuento` — Recibe `{ "precio": number, "categoria": string }` y devuelve `porcentajeDescuento` y `precioFinal`.
* `GET /health` — Verifica el estado activo del servicio.

---

## Cómo ejecutar el Bot de Telegram en local

1. Clona este repositorio en tu computadora y abre la carpeta `bot-telegram-java` en IntelliJ IDEA (o tu IDE de Java preferido con JDK 17+ y Maven).
2. En la raíz de `bot-telegram-java`, crea dos archivos de texto plano (ignorados en `.gitignore` por seguridad):
    * `token.txt`: pega únicamente el token generado por `@BotFather`.
    * `credenciales.txt`: pega únicamente `admin:Test12345`.
3. Ejecuta la clase principal `src/main/java/bot/Main.java`.
4. Abre Telegram, busca `@MiTiendaIntegradoraWEB_bot` y envía cualquiera de los siguientes comandos:
    * `/listar` — Muestra todos los productos y su precio final con descuento.
    * `/buscar <id>` — Muestra el detalle de un producto específico.
    * `/categorias` — Muestra cada categoría junto con su lista de productos asociados.
    * `/nueva_categoria <nombre>` — Registra una nueva categoría.
    * `/agregar <nombre>, <precio>, <stock>, <categoryId>` — Registra un nuevo producto.