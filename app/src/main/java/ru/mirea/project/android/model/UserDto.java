package ru.mirea.project.android.model;

import java.util.Set;

public class UserDto {
    public String id;
    public String username;
    public String fullName;
    public boolean active;
    public boolean temporaryPassword;
    public Set<String> roles;
}
