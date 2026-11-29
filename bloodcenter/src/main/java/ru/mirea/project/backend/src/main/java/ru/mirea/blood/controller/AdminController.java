package ru.mirea.blood.controller;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;
import ru.mirea.blood.domain.AppUser;
import ru.mirea.blood.domain.Role;
import ru.mirea.blood.dto.UserDto;
import ru.mirea.blood.repository.RoleRepository;
import ru.mirea.blood.repository.UserRepository;
import ru.mirea.blood.service.AuditService;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

@RestController
@RequestMapping("/api/admin")
@PreAuthorize("hasRole('ADMIN')")
@CrossOrigin(origins = "*")
public class AdminController {

    private final UserRepository users;
    private final PasswordEncoder encoder;
    private final AuditService audits;
    private final RoleRepository roles;

    public AdminController(UserRepository users, PasswordEncoder encoder, AuditService audits, RoleRepository roles) {
        this.users = users;
        this.encoder = encoder;
        this.audits = audits;
        this.roles = roles;
    }

    @GetMapping("/users")
    public Page<UserDto> users(@RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        size = Math.min(Math.max(size, 1), 100);
        return users.findAll(PageRequest.of(Math.max(page, 0), size))
                .map(u -> new UserDto(u.getId(), u.getUsername(), u.getFullName(), u.isActive(),
                        u.isTemporaryPassword(), u.getRoles().stream().map(Role::getName).collect(java.util.stream.Collectors.toSet())));
    }

    @PutMapping("/users/{id}")
    public UserDto update(@PathVariable UUID id, @RequestBody Map<String, Object> body) {
        AppUser user = users.findById(id).orElseThrow();
        if (body.containsKey("fullName")) {
            user.setFullName(String.valueOf(body.get("fullName")));
        }
        if (body.containsKey("username")) {
            user.setUsername(String.valueOf(body.get("username")));
        }
        if (body.containsKey("active")) {
            user.setActive(Boolean.parseBoolean(String.valueOf(body.get("active"))));
        }
        if (body.containsKey("roles")) {
            if (!(body.get("roles") instanceof List<?> roleNames)) {
                throw new IllegalArgumentException("Некорректный формат ролей");
            }

            Set<Role> assignedRoles = new java.util.HashSet<>();

            for (Object value : roleNames) {
                String name = String.valueOf(value);

                if (!Set.of(
                    "ROLE_DONOR",
                    "ROLE_EDITOR",
                    "ROLE_ADMIN"
                ).contains(name)) {
                    throw new IllegalArgumentException("Недопустимая роль: " + name);
                }

                Role role = roles.findByName(name)
                    .orElseThrow(() -> new IllegalStateException(
                        "Роль отсутствует в БД: " + name
                    ));

                assignedRoles.add(role);
            }

            if (assignedRoles.isEmpty()) {
                throw new IllegalArgumentException(
                    "Пользователю необходимо назначить хотя бы одну роль"
                );
            }

            user.setRoles(assignedRoles);
        }

        user = users.save(user);
        return toDto(user);
    }

    @PostMapping("/users/{id}/reset-password")
    public Map<String, String> resetPassword(@PathVariable UUID id) {
        AppUser user = users.findById(id).orElseThrow();
        String temporary = "Temp" + UUID.randomUUID().toString().substring(0, 8) + "1";
        user.setPasswordHash(encoder.encode(temporary));
        user.setTemporaryPassword(true);
        users.save(user);
        return Map.of("temporaryPassword", temporary);
    }

    @GetMapping("/audit")
    public Page<ru.mirea.blood.domain.AuditRecord> audit(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(defaultValue = "createdAt,desc") String sort) {
        return audits.list(page, size, sort);
    }

    private UserDto toDto(AppUser user) {
        return new UserDto(user.getId(), user.getUsername(), user.getFullName(), user.isActive(),
                user.isTemporaryPassword(), user.getRoles().stream().map(Role::getName)
                        .collect(java.util.stream.Collectors.toSet()));
    }
}
