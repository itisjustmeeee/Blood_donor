package ru.mirea.blood.dto;
import java.util.*;
public record UserDto(UUID id, String username, String fullName, boolean active, boolean temporaryPassword,
		Set<String> roles) {
}
