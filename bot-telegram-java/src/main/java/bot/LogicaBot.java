package bot;

// ============================================================
//  LogicaBot.java  ->  LA LOGICA DE TU BOT (ESTE SI ES TUYO)
//
//  Por ahora es un ECO: responde exactamente lo mismo que le
//  escribas. Sirve para comprobar que tu bot ya quedo conectado
//  y respondiendo en Telegram.
//
//  Mas adelante, este metodo responder() es donde va la logica
//  de tu integradora: pedirle los datos a tu API con ClienteApi
//  y armar la respuesta.
// ============================================================

import org.json.JSONArray;
import org.json.JSONObject;

public class LogicaBot {

    private final ClienteApi api = new ClienteApi();

    public String responder(String mensaje) {
        String texto = mensaje.trim();
        String[] partes = texto.split("\\s+", 2);
        String comando = partes[0].toLowerCase().replace("/", "");
        String args = partes.length > 1 ? partes[1].trim() : "";

        try {
            return switch (comando) {
                case "listar"          -> listarProductos();
                case "buscar"          -> buscarProducto(args);
                case "categorias"      -> listarCategoriasConProductos();
                case "nueva_categoria" -> crearCategoria(args);
                case "agregar"         -> agregarProducto(args);
                default                -> menuAyuda();
            };
        } catch (Exception e) {
            return "Error: La API principal no responde en este momento. Intenta de nuevo en unos segundos.";
        }
    }

    private String menuAyuda() {
        return """
               COMANDOS DE LA TIENDA:
               
               Consultas:
               listar - Ver todos los productos y descuentos
               buscar <id> - Buscar detalle de un producto
               categorias - Ver categorias con sus productos (relacion 1 a muchos)
               
               Registros (separado por comas):
               nueva_categoria <nombre>
               agregar <nombre>, <precio>, <stock>, <categoryId>
               """;
    }

    private String listarProductos() throws Exception {
        String json = api.get("/products");
        JSONArray lista = new JSONArray(json);
        if (lista.isEmpty()) return "No hay productos registrados.";

        StringBuilder sb = new StringBuilder("LISTADO DE PRODUCTOS:\n\n");
        for (int i = 0; i < lista.length(); i++) {
            JSONObject p = lista.getJSONObject(i);
            sb.append("[").append(p.getInt("id")).append("] ")
                    .append(p.getString("name"))
                    .append(" (").append(p.getString("categoryName")).append(")\n")
                    .append("   Stock: ").append(p.getInt("stock"))
                    .append(" | Precio: $").append(p.getDouble("price"));

            if (!p.isNull("precioFinal")) {
                sb.append(" -> Final (").append(p.getInt("porcentajeDescuento"))
                        .append("% desc): $").append(p.getDouble("precioFinal"));
            } else if (!p.isNull("notaDescuento")) {
                sb.append(" (").append(p.getString("notaDescuento")).append(")");
            }
            sb.append("\n\n");
        }
        return sb.toString();
    }

    private String buscarProducto(String id) throws Exception {
        if (id.isEmpty()) return "Uso: buscar <id>";
        String json = api.get("/products/" + id);
        if (json == null) return "No existe un producto con el ID " + id;

        JSONObject p = new JSONObject(json);
        String precioFinal = !p.isNull("precioFinal")
                ? "$" + p.getDouble("precioFinal") + " (" + p.getInt("porcentajeDescuento") + "% desc)"
                : p.optString("notaDescuento", "Sin descuento");

        return String.format("""
                PRODUCTO #%d
                Nombre: %s
                Categoria: %s
                Stock: %d
                Precio base: $%.2f
                Precio final: %s""",
                p.getInt("id"), p.getString("name"), p.getString("categoryName"),
                p.getInt("stock"), p.getDouble("price"), precioFinal);
    }

    private String listarCategoriasConProductos() throws Exception {
        String jsonCats = api.get("/categories");
        JSONArray cats = new JSONArray(jsonCats);
        if (cats.isEmpty()) return "No hay categorias registradas.";

        StringBuilder sb = new StringBuilder("CATEGORIAS Y SUS PRODUCTOS:\n\n");
        for (int i = 0; i < cats.length(); i++) {
            JSONObject c = cats.getJSONObject(i);
            int catId = c.getInt("id");
            sb.append("Categoria [").append(catId).append("]: ")
                    .append(c.getString("name")).append("\n");

            String jsonProds = api.get("/products/category/" + catId);
            if (jsonProds == null) {
                sb.append("   (Sin productos)\n\n");
                continue;
            }
            JSONArray prods = new JSONArray(jsonProds);
            if (prods.isEmpty()) {
                sb.append("   (Sin productos)\n");
            } else {
                for (int j = 0; j < prods.length(); j++) {
                    JSONObject p = prods.getJSONObject(j);
                    sb.append("   - [").append(p.getInt("id")).append("] ")
                            .append(p.getString("name"))
                            .append(" ($").append(p.getDouble("price"))
                            .append(" | Stock: ").append(p.getInt("stock")).append(")\n");
                }
            }
            sb.append("\n");
        }
        return sb.toString();
    }

    private String crearCategoria(String nombre) throws Exception {
        if (nombre.isEmpty()) return "Uso: nueva_categoria <nombre>";

        JSONObject body = new JSONObject();
        body.put("name", nombre);

        int status = api.post("/categories", body.toString());
        return interpretarRespuestaPost(status, "Categoria '" + nombre + "' creada con exito.");
    }

    private String agregarProducto(String datos) throws Exception {
        String[] d = datos.split(",");
        if (d.length < 4) {
            return "Formato incorrecto. Usa:\nagregar <nombre>, <precio>, <stock>, <categoryId>";
        }

        JSONObject body = new JSONObject();
        body.put("name", d[0].trim());
        body.put("price", Double.parseDouble(d[1].trim()));
        body.put("stock", Integer.parseInt(d[2].trim()));
        body.put("categoryId", Long.parseLong(d[3].trim()));

        int status = api.post("/products", body.toString());
        return interpretarRespuestaPost(status, "Producto '" + d[0].trim() + "' agregado con exito.");
    }

    private String interpretarRespuestaPost(int status, String exito) {
        return switch (status) {
            case 200, 201 -> exito;
            case 401      -> "Error 401: Revisa que credenciales.txt tenga el formato usuario:contrasena";
            case 400, 404 -> "Error (" + status + "): Verifica que los datos y el categoryId existan.";
            default       -> "Error inesperado de la API (codigo " + status + ").";
        };
    }
}