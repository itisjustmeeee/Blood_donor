package ru.mirea.project.android.model;

import java.util.List;

import com.google.gson.JsonElement;

public class CsvPreviewResponse {
    public int validRows;
    public int invalidRows;
    public String mode;
    public List<JsonElement> errors;
}
