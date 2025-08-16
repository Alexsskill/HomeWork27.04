import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.net.InetSocketAddress;
import java.nio.ByteBuffer;
import java.nio.channels.SocketChannel;
import java.nio.charset.StandardCharsets;

public class MathClient {
    private static final String HOST = "localhost";
    private static final int PORT = 8080;

    public static void main(String[] args) {
        try (SocketChannel channel = SocketChannel.open();
             BufferedReader consoleReader = new BufferedReader(new InputStreamReader(System.in))) {

            channel.connect(new InetSocketAddress(HOST, PORT));
            System.out.println(" Подключено к серверу " + HOST + ":" + PORT);

            while (true) {
                System.out.print("\nВведите операцию (ADD/SUB/MUL/DIV) и два числа (или 'exit' для выхода): ");
                String input = consoleReader.readLine();

                if ("exit".equalsIgnoreCase(input)) {
                    break;
                }

                ByteBuffer buffer = StandardCharsets.UTF_8.encode(input + "\n");
                channel.write(buffer);

                ByteBuffer responseBuffer = ByteBuffer.allocate(1024);
                int bytesRead = channel.read(responseBuffer);
                if (bytesRead > 0) {
                    responseBuffer.flip();
                    String response = StandardCharsets.UTF_8.decode(responseBuffer).toString().trim();
                    System.out.println(" Результат: " + response);
                } else {
                    System.out.println(" Нет ответа от сервера.");
                }
            }

        } catch (IOException e) {
            System.err.println("Ошибка клиента: " + e.getMessage());
            e.printStackTrace();
        }
    }
}