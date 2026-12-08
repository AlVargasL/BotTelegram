import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.telegram.telegrambots.bots.TelegramLongPollingBot;
import org.telegram.telegrambots.meta.TelegramBotsApi;
import org.telegram.telegrambots.meta.api.methods.send.SendMessage;
import org.telegram.telegrambots.meta.api.objects.Update;
import org.telegram.telegrambots.updatesreceivers.DefaultBotSession;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.Base64;
import java.util.List;

public class TiendaBot extends TelegramLongPollingBot {

    private final String botToken;
    private final String apiUrl;
    private final String basicAuthHeader;
    private final HttpClient httpClient;
    private final ObjectMapper mapper = new ObjectMapper();

    public TiendaBot() throws Exception {
        this.botToken = Files.readString(Path.of("token.txt")).trim();
        List<String> creds = Files.readAllLines(Path.of("credenciales.txt"));
        this.apiUrl = creds.get(0).trim();
        String auth = creds.get(1).trim() + ":" + creds.get(2).trim();
        this.basicAuthHeader = "Basic " + Base64.getEncoder().encodeToString(auth.getBytes(StandardCharsets.UTF_8));
        this.httpClient = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build();
    }

    @Override
    public String getBotUsername() {
        return "MiTiendaIntegradoraWEB_bot"; // Pon aqui el username que te dio BotFather
    }

    @Override
    public String getBotToken() {
        return botToken;
    }

    @Override
    public void onUpdateReceived(Update update) {
        if (!update.hasMessage() || !update.getMessage().hasText()) return;

        String texto = update.getMessage().getText().trim();
        long chatId = update.getMessage().getChatId();
        String respuesta;

        try {
            if (texto.equalsIgnoreCase("listar") || texto.equalsIgnoreCase("/listar")) {
                respuesta = ejecutarListar();
            } else if (texto.toLowerCase().startsWith("buscar ") || texto.toLowerCase().startsWith("/buscar ")) {
                String idStr = texto.split("\\s+")[1];
                respuesta = ejecutarBuscar(idStr);
            } else if (texto.equalsIgnoreCase("categorias") || texto.equalsIgnoreCase("/categorias")) {
                respuesta = ejecutarCategorias();
            } else if (texto.toLowerCase().startsWith("agregar ") || texto.toLowerCase().startsWith("/agregar ")) {
                // Formato: agregar Nombre | Precio | Stock | CategoryId
                respuesta = ejecutarAgregar(texto.substring(texto.indexOf(" ") + 1));
            } else {
                respuesta = "Comandos disponibles:\n" +
                        "- listar\n" +
                        "- buscar <id>\n" +
                        "- categorias\n" +
                        "- agregar <nombre> | <precio> | <stock> | <categoryId>";
            }
        } catch (Exception e) {
            respuesta = "Error: La API principal no responde en este momento.";
        }

        enviarMensaje(chatId, respuesta);
    }

    private String ejecutarListar() throws Exception {
        HttpRequest req = HttpRequest.newBuilder().uri(URI.create(apiUrl + "/products")).GET().build();
        HttpResponse<String> res = httpClient.send(req, HttpResponse.BodyHandlers.ofString());
        JsonNode lista = mapper.readTree(res.body());
        if (lista.isEmpty()) return "No hay productos registrados.";

        StringBuilder sb = new StringBuilder("LISTA DE PRODUCTOS:\n\n");
        for (JsonNode p : lista) {
            sb.append("ID: ").append(p.get("id").asInt())
                    .append(" | ").append(p.get("name").asText())
                    .append(" (").append(p.get("categoryName").asText()).append(")\n")
                    .append("   Stock: ").append(p.get("stock").asInt())
                    .append(" | Precio: $").append(p.get("price").asDouble());
            if (!p.get("precioFinal").isNull()) {
                sb.append("\n   Con desc (").append(p.get("porcentajeDescuento").asInt())
                        .append("%): $").append(p.get("precioFinal").asDouble());
            } else {
                sb.append("\n   (").append(p.get("notaDescuento").asText()).append(")");
            }
            sb.append("\n\n");
        }
        return sb.toString();
    }

    private String ejecutarBuscar(String id) throws Exception {
        HttpRequest req = HttpRequest.newBuilder().uri(URI.create(apiUrl + "/products/" + id)).GET().build();
        HttpResponse<String> res = httpClient.send(req, HttpResponse.BodyHandlers.ofString());
        if (res.statusCode() == 404) return "No existe un producto con el ID " + id;

        JsonNode p = mapper.readTree(res.body());
        String desc = p.get("precioFinal").isNull()
                ? p.get("notaDescuento").asText()
                : p.get("porcentajeDescuento").asInt() + "% -> $" + p.get("precioFinal").asDouble();
        return "PRODUCTO ENCONTRADO:\n" +
                "ID: " + p.get("id").asInt() + "\n" +
                "Nombre: " + p.get("name").asText() + "\n" +
                "Categoria: " + p.get("categoryName").asText() + "\n" +
                "Stock: " + p.get("stock").asInt() + "\n" +
                "Precio original: $" + p.get("price").asDouble() + "\n" +
                "Precio final: " + desc;
    }

    private String ejecutarCategorias() throws Exception {
        HttpRequest reqCats = HttpRequest.newBuilder().uri(URI.create(apiUrl + "/categories")).GET().build();
        HttpResponse<String> resCats = httpClient.send(reqCats, HttpResponse.BodyHandlers.ofString());
        JsonNode cats = mapper.readTree(resCats.body());
        if (cats.isEmpty()) return "No hay categorias registradas.";

        StringBuilder sb = new StringBuilder("CATEGORIAS Y SUS PRODUCTOS:\n\n");
        for (JsonNode c : cats) {
            long catId = c.get("id").asLong();
            sb.append("Categoria [").append(catId).append("]: ")
                    .append(c.get("name").asText()).append("\n");

            HttpRequest reqProds = HttpRequest.newBuilder()
                    .uri(URI.create(apiUrl + "/products/category/" + catId)).GET().build();
            HttpResponse<String> resProds = httpClient.send(reqProds, HttpResponse.BodyHandlers.ofString());
            JsonNode prods = mapper.readTree(resProds.body());

            if (prods == null || prods.isEmpty()) {
                sb.append("   (Sin productos)\n");
            } else {
                for (JsonNode p : prods) {
                    sb.append("   - ").append(p.get("name").asText())
                            .append(" ($").append(p.get("price").asDouble()).append(")\n");
                }
            }
            sb.append("\n");
        }
        return sb.toString();
    }

    private String ejecutarAgregar(String datos) throws Exception {
        String[] partes = datos.split("\\|");
        if (partes.length < 4) {
            return "Formato incorrecto. Usa:\nagregar Nombre | Precio | Stock | CategoryId";
        }
        String json = String.format("{\"name\":\"%s\",\"price\":%s,\"stock\":%s,\"categoryId\":%s}",
                partes[0].trim(), partes[1].trim(), partes[2].trim(), partes[3].trim());

        HttpRequest req = HttpRequest.newBuilder()
                .uri(URI.create(apiUrl + "/products"))
                .header("Content-Type", "application/json")
                .header("Authorization", basicAuthHeader)
                .POST(HttpRequest.BodyPublishers.ofString(json))
                .build();

        HttpResponse<String> res = httpClient.send(req, HttpResponse.BodyHandlers.ofString());
        if (res.statusCode() == 201) {
            JsonNode p = mapper.readTree(res.body());
            return "Producto creado con exito (ID " + p.get("id").asInt() + "): " + p.get("name").asText();
        } else if (res.statusCode() == 401) {
            return "Error de autenticacion (401): Revisa credenciales.txt";
        } else {
            return "Error al crear producto (" + res.statusCode() + "): " + res.body();
        }
    }

    private void enviarMensaje(long chatId, String texto) {
        SendMessage msg = new SendMessage(String.valueOf(chatId), texto);
        try { execute(msg); } catch (Exception ignored) {}
    }

    public static void main(String[] args) throws Exception {
        TelegramBotsApi botsApi = new TelegramBotsApi(DefaultBotSession.class);
        botsApi.registerBot(new TiendaBot());
        System.out.println("Bot de Telegram iniciado correctamente...");
    }
}