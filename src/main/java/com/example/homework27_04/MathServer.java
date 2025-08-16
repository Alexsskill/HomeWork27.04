import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.ByteBuffer;
import java.nio.channels.*;
import java.nio.charset.StandardCharsets;
import java.util.Iterator;
import java.util.Set;

public class MathServer {
    private static final int PORT = 8080;

    public static void main(String[] args) {
        try (Selector selector = Selector.open()) {
            ServerSocketChannel serverChannel = ServerSocketChannel.open();
            serverChannel.bind(new InetSocketAddress(PORT));
            serverChannel.configureBlocking(false);
            serverChannel.register(selector, SelectionKey.OP_ACCEPT);

            System.out.println(" Сервер запущен на порту " + PORT);

            while (true) {
                selector.select(); // Блокируется до появления событий

                Set<SelectionKey> keys = selector.selectedKeys();
                Iterator<SelectionKey> keyIterator = keys.iterator();

                while (keyIterator.hasNext()) {
                    SelectionKey key = keyIterator.next();
                    keyIterator.remove();

                    if (key.isAcceptable()) {
                        handleAccept(key, selector);
                    } else if (key.isReadable()) {
                        handleRead(key);
                    } else if (key.isWritable()) {
                        handleWrite(key);
                    }
                }
            }
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    private static void handleAccept(SelectionKey key, Selector selector) throws IOException {
        ServerSocketChannel serverChannel = (ServerSocketChannel) key.channel();
        SocketChannel clientChannel = serverChannel.accept();
        clientChannel.configureBlocking(false);
        clientChannel.register(selector, SelectionKey.OP_READ);
        System.out.println(" Клиент подключился: " + clientChannel.getRemoteAddress());
    }

    private static void handleRead(SelectionKey key) {
        SocketChannel channel = (SocketChannel) key.channel();
        ByteBuffer buffer = ByteBuffer.allocate(1024);
        StringBuilder request = new StringBuilder();

        try {
            int bytesRead;
            while ((bytesRead = channel.read(buffer)) > 0) {
                buffer.flip();
                request.append(StandardCharsets.UTF_8.decode(buffer));
                buffer.clear();
            }

            if (bytesRead == -1) {
                System.out.println(" Клиент отключился: " + channel.getRemoteAddress());
                channel.close();
                key.cancel();
                return;
            }

            String result = processRequest(request.toString().trim());
            ByteBuffer responseBuffer = StandardCharsets.UTF_8.encode(result);

            key.attach(responseBuffer);
            key.interestOps(SelectionKey.OP_WRITE);
        } catch (IOException e) {
            try {
                System.out.println(" Ошибка при чтении от клиента: " + channel.getRemoteAddress());
                channel.close();
                key.cancel();
            } catch (IOException ex) {
                ex.printStackTrace();
            }
        }
    }

    private static void handleWrite(SelectionKey key) {
        SocketChannel channel = (SocketChannel) key.channel();
        ByteBuffer responseBuffer = (ByteBuffer) key.attachment();

        try {
            channel.write(responseBuffer);
            if (!responseBuffer.hasRemaining()) {
                // Ответ полностью отправлен
                key.interestOps(SelectionKey.OP_READ);
                key.attach(null);
            }
        } catch (IOException e) {
            try {
                System.out.println(" Ошибка при отправке ответа: " + channel.getRemoteAddress());
                channel.close();
                key.cancel();
            } catch (IOException ex) {
                ex.printStackTrace();
            }
        }
    }

    private static String processRequest(String request) {
        String[] parts = request.split(" ");
        if (parts.length != 3) {
            return " Неверный формат. Используйте: <операция> <число1> <число2>";
        }

        String operation = parts[0].toUpperCase();
        double num1, num2;

        try {
            num1 = Double.parseDouble(parts[1]);
            num2 = Double.parseDouble(parts[2]);
        } catch (NumberFormatException e) {
            return " Ошибка: числа должны быть корректными";
        }

        return switch (operation) {
            case "ADD" -> String.valueOf(num1 + num2);
            case "SUB" -> String.valueOf(num1 - num2);
            case "MUL" -> String.valueOf(num1 * num2);
            case "DIV" -> {
                if (num2 == 0) {
                    yield " Ошибка: деление на ноль";
                }
                yield String.valueOf(num1 / num2);
            }
            default -> " Неизвестная операция. Доступно: ADD, SUB, MUL, DIV";
        };
    }
}