package ru.mirea.blood.dto;
import java.util.*;
public record BulkResult(int successful, Map<UUID, String> errors) {
}
