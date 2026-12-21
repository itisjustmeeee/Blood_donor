package ru.mirea.project.android.net;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.gson.JsonParseException;

import java.io.IOException;
import java.net.ConnectException;
import java.net.NoRouteToHostException;
import java.net.SocketTimeoutException;
import java.net.UnknownHostException;

import retrofit2.Response;

public final class NetworkErrorHandler {
    private NetworkErrorHandler() {
    }

    public static ApiError fromResponse(Response<?> response) {
        int code = response.code();
        String body = null;
        Throwable cause = null;
        if (response.errorBody() != null) {
            try {
                body = response.errorBody().string();
            } catch (IOException exception) {
                cause = exception;
            }
        }

        String message;
        switch (code) {
            case 400:
                message = extractMessage(body);
                if (message == null) {
                    message = "Проверьте введённые данные.";
                }
                break;
            case 401:
                message = extractMessage(body);
                if (message == null) {
                    message = "Сессия истекла. Войдите снова.";
                }
                break;
            case 403:
                message = "Недостаточно прав для выполнения операции.";
                break;
            case 404:
                message = "Запрашиваемая запись не найдена.";
                break;
            case 409:
                message = extractMessage(body);
                if (message == null) {
                    message = "Данные уже изменены. Обновите экран и повторите.";
                }
                break;
            default:
                message = extractMessage(body);
                if (message == null) {
                    message = "Ошибка сервера. Попробуйте позже.";
                }
                break;
        }
        return new ApiError(code, message, cause);
    }

    public static ApiError fromException(Throwable throwable) {
        Throwable cause = unwrap(throwable);
        if (cause instanceof SocketTimeoutException) {
            return new ApiError(0, "Истекло время ожидания ответа сервера.", cause);
        }
        if (cause instanceof UnknownHostException
                || cause instanceof ConnectException
                || cause instanceof NoRouteToHostException) {
            return new ApiError(0, "Нет подключения к серверу. Проверьте сеть.", cause);
        }
        if (cause instanceof IOException) {
            return new ApiError(0, "Не удалось связаться с сервером.", cause);
        }
        return new ApiError(0, "Не удалось выполнить запрос.", cause);
    }

    private static String extractMessage(String body) {
        if (body == null || body.trim().isEmpty()) {
            return null;
        }
        try {
            JsonElement element = JsonParser.parseString(body);
            if (element.isJsonObject()) {
                JsonObject object = element.getAsJsonObject();
                for (String key : new String[]{"message", "detail", "error"}) {
                    JsonElement value = object.get(key);
                    if (value != null && value.isJsonPrimitive()) {
                        String message = value.getAsString().trim();
                        if (!message.isEmpty()) {
                            return message;
                        }
                    }
                }
            }
        } catch (JsonParseException | IllegalStateException ignored) {
            // Plain-text server error bodies are displayed below.
        }
        return body.trim();
    }

    private static Throwable unwrap(Throwable throwable) {
        Throwable current = throwable;
        while (current.getCause() != null && current.getCause() != current) {
            current = current.getCause();
        }
        return current;
    }
}
