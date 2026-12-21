package ru.mirea.project.android.model;

import java.util.Set;

public class UpdateUserRequest {
    public String fullName;
    public String username;
    public Boolean active;
    public Set<String> roles;
}
