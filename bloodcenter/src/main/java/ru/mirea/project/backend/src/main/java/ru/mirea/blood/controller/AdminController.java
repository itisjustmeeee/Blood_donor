package ru.mirea.blood.controller;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;
import ru.mirea.blood.domain.AppUser;
import ru.mirea.blood.domain.Role;
import ru.mirea.blood.dto.UserDto;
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

    public AdminController(UserRepository users, PasswordEncoder encoder, AuditService audits) {
        this.users = users;
        this.encoder = encoder;
        this.audits = audits;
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
            Set<Role> roles = new java.util.HashSet<>();
            for (Object roleName : (List<?>) body.get("roles")) {
                roles.add(new Role(String.valueOf(roleName)));
            }
            user.setRoles(roles);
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
