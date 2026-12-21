package ru.mirea.project.android.model;

import com.google.gson.JsonObject;

public class BloodBatchDto {
    public String id;
    public JsonObject bloodGroup;
    public String batchNumber;
    public String preparationDate;
    public String expirationDate;
    public int totalVolume;
    public String status;
    public boolean active;
    public String createdAt;
    public String updatedAt;
    public long version;
}
