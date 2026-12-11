package bot;

// ============================================================
//  ConexionBot.java  ->  ARCHIVO DE CONEXIÓN (NO SE MODIFICA)
//  Solo hace dos cosas: recibir los mensajes de Telegram y
//  enviar la respuesta que devuelve LogicaBot.responder().
//  La ÚNICA línea que se ajusta es el nombre del bot, marcada.
// ============================================================

import org.telegram.telegrambots.bots.TelegramLongPollingBot;
import org.telegram.telegrambots.meta.api.methods.send.SendMessage;
import org.telegram.telegrambots.meta.api.objects.Update;
import org.telegram.telegrambots.meta.exceptions.TelegramApiException;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

public class ConexionBot extends TelegramLongPollingBot {

    private final LogicaBot logica = new LogicaBot();

    @Override
    public String getBotUsername() {
        return "MiTiendaIntegradoraWEB_bot";
    }

    @Override
    public String getBotToken() {
        try {
            return Files.readString(buscarArchivo("token.txt")).trim();
        } catch (IOException e) {
            throw new RuntimeException("No se encontró el archivo token.txt. Va en la carpeta bot-telegram, junto al pom.xml.");
        }
    }

    static Path buscarArchivo(String nombre) {
        Path directo = Path.of(nombre);
        if (Files.exists(directo)) {
            return directo;
        }
        Path enBotTelegram = Path.of("bot-telegram", nombre);
        if (Files.exists(enBotTelegram)) {
            return enBotTelegram;
        }
        return directo;
    }

    @Override
    public void onUpdateReceived(Update update) {
        if (update.hasMessage() && update.getMessage().hasText()) {
            String chatId = update.getMessage().getChatId().toString();
            String texto = update.getMessage().getText();

            String respuesta = logica.responder(texto);

            SendMessage mensaje = new SendMessage(chatId, respuesta);
            try {
                execute(mensaje);
            } catch (TelegramApiException e) {
                e.printStackTrace();
            }
        }
    }
}