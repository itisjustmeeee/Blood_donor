package ru.mirea.project.android.util;

import android.content.ContentResolver;
import android.content.Context;
import android.database.Cursor;
import android.net.Uri;
import android.provider.OpenableColumns;

import androidx.annotation.NonNull;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;

import okhttp3.MediaType;
import okhttp3.MultipartBody;
import okhttp3.RequestBody;
import okhttp3.ResponseBody;

public final class CsvFileHelper {
    public static final long MAX_IMPORT_BYTES = 10L * 1024L * 1024L;
    private static final int BUFFER_SIZE = 8192;

    public static final class ImportTooLargeException extends IOException {
        public ImportTooLargeException() {
            super("CSV-файл превышает допустимый размер 10 МБ");
        }
    }

    private CsvFileHelper() {
    }

    @NonNull
    public static File copyUriToCache(
            @NonNull Context context,
            @NonNull Uri uri
    ) throws IOException {
        ContentResolver resolver = context.getContentResolver();
        long reportedSize = getReportedSize(resolver, uri);
        if (reportedSize > MAX_IMPORT_BYTES) {
            throw new ImportTooLargeException();
        }

        File directory = new File(context.getCacheDir(), "csv-import");
        if (!directory.exists() && !directory.mkdirs()) {
            throw new IOException("Не удалось создать временную папку для импорта");
        }
        File destination = File.createTempFile("donation-requests-", ".csv", directory);
        try {
            try (InputStream input = resolver.openInputStream(uri);
                 OutputStream output = new FileOutputStream(destination)) {
                if (input == null) {
                    throw new IOException("Выбранный файл недоступен");
                }
                byte[] buffer = new byte[BUFFER_SIZE];
                long totalBytes = 0;
                int read;
                while ((read = input.read(buffer)) != -1) {
                    totalBytes += read;
                    if (totalBytes > MAX_IMPORT_BYTES) {
                        throw new ImportTooLargeException();
                    }
                    output.write(buffer, 0, read);
                }
                if (totalBytes == 0) {
                    throw new IOException("Выбранный CSV-файл пуст");
                }
            }
            return destination;
        } catch (IOException | RuntimeException exception) {
            if (destination.exists() && !destination.delete()) {
                exception.addSuppressed(new IOException(
                        "Не удалось удалить временный CSV-файл"
                ));
            }
            throw exception;
        }
    }

    @NonNull
    public static MultipartBody.Part createMultipartPart(@NonNull File file) {
        RequestBody body = RequestBody.create(MediaType.parse("text/csv"), file);
        return MultipartBody.Part.createFormData("file", file.getName(), body);
    }

    public static void writeResponseBodyToUri(
            @NonNull Context context,
            @NonNull ResponseBody body,
            @NonNull Uri destination
    ) throws IOException {
        OutputStream output = context.getContentResolver()
                .openOutputStream(destination, "wt");
        if (output == null) {
            throw new IOException("Нет доступа на запись в выбранное место");
        }
        try (InputStream input = body.byteStream(); OutputStream closeableOutput = output) {
            byte[] buffer = new byte[BUFFER_SIZE];
            int read;
            while ((read = input.read(buffer)) != -1) {
                closeableOutput.write(buffer, 0, read);
            }
            closeableOutput.flush();
        }
    }

    private static long getReportedSize(ContentResolver resolver, Uri uri) {
        try (Cursor cursor = resolver.query(
                uri,
                new String[]{OpenableColumns.SIZE},
                null,
                null,
                null
        )) {
            if (cursor != null && cursor.moveToFirst()) {
                int sizeColumn = cursor.getColumnIndex(OpenableColumns.SIZE);
                if (sizeColumn >= 0 && !cursor.isNull(sizeColumn)) {
                    return cursor.getLong(sizeColumn);
                }
            }
        } catch (IllegalArgumentException | SecurityException | UnsupportedOperationException ignored) {
            // Some document providers do not expose size metadata.
        }
        return -1;
    }
}
