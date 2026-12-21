package ru.mirea.project.android.model;

import com.google.gson.JsonObject;

public class DonorEntityDto {
    public String id;
    public String fullName;
    public int age;
    public String gender;
    public int weight;
    public JsonObject bloodGroup;
    public boolean active;
    public String createdAt;
    public String updatedAt;
    public long version;
}
