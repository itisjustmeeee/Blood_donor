package ru.mirea.project.android.model;

import com.google.gson.JsonElement;

import java.util.List;

public class CsvApplyResponse {
    public int applied;
    public int skipped;
    public String mode;
    public List<JsonElement> errors;
}
