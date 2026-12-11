package bot;

// ============================================================
//  ModoConsola.java  ->  PARA PROBAR LA LOGICA SIN TELEGRAM
//  Corre ESTA clase y platicas con tu bot en la terminal.
//  Sirve para revisar que la logica responde antes de conectar
//  Telegram. (La entrega es con Telegram, con la clase Main.)
// ============================================================

import java.util.Scanner;

public class ModoConsola {
    public static void main(String[] args) {
        LogicaBot logica = new LogicaBot();
        Scanner scanner = new Scanner(System.in);

        System.out.println("Bot en modo consola. Escribe algo y el bot te lo regresa (eco). Escribe 'salir' para terminar.");
        String mensaje = "";
        while (!mensaje.equalsIgnoreCase("salir")) {
            System.out.print("Tu: ");
            mensaje = scanner.nextLine();
            if (!mensaje.equalsIgnoreCase("salir")) {
                System.out.println("Bot: " + logica.responder(mensaje));
            }
        }
        System.out.println("Bot apagado.");
        scanner.close();
    }
}