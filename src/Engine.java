import java.io.*;
import java.util.concurrent.TimeUnit;
import static java.nio.charset.StandardCharsets.UTF_8;

class Engine {
    static String[] call(String request) throws IOException, InterruptedException {
        Process process;
        try {
            String launcher = System.getProperty("jpackage.app-path");
            File home = launcher == null ? null : new File(launcher).getParentFile();
            String python = home == null ? System.getProperty("python", "python")
                    : new File(home, "app/python/python.exe").getAbsolutePath();
            process = new ProcessBuilder(python, "-B", "-X", "utf8", "-m", "engine.service")
                    .directory(home).redirectError(ProcessBuilder.Redirect.INHERIT).start();
        } catch (IOException e) {
            throw new IOException("Python не найден. Проверь путь к интерпретатору.", e);
        }
        try {
            try (var input = process.getOutputStream()) {
                input.write(request.getBytes(UTF_8));
            }
            // Ответ ограничен десятью строками истории или результатом одного штриха.
            if (!process.waitFor(12, TimeUnit.SECONDS))
                throw new IOException("Python не ответил вовремя. Проверь историю.");
            String[] fields = new String(process.getInputStream().readAllBytes(), UTF_8)
                    .strip().split("\t");
            if (process.exitValue() != 0 || !fields[0].equals("OK"))
                throw new IOException(fields.length == 2 ? fields[1] : "Ошибка Python. Проверь запуск из папки проекта.");
            return fields;
        } finally {
            process.destroyForcibly();
        }
    }
}
