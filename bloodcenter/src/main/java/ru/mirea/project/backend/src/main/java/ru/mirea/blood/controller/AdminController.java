package ru.mirea.blood.controller;

import jakarta.validation.Valid;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;

import ru.mirea.blood.domain.AppUser;
import ru.mirea.blood.domain.Role;
import ru.mirea.blood.dto.UserDto;
import ru.mirea.blood.dto.AuditDto;
import ru.mirea.blood.dto.CreateUserRequest;
import ru.mirea.blood.dto.CreatedUserResponse;
import ru.mirea.blood.dto.UpdateUserRequest;
import ru.mirea.blood.error.ApiException;
import ru.mirea.blood.repository.RoleRepository;
import ru.mirea.blood.repository.UserRepository;
import ru.mirea.blood.service.AuditService;

import java.security.SecureRandom;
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
    public UserDto update(
        @PathVariable UUID id,
        @Valid @RequestBody UpdateUserRequest body
    ) {
        AppUser user = users.findById(id)
            .orElseThrow(() -> new ApiException(
                HttpStatus.NOT_FOUND,
                "Пользователь не найден"
            ));

        String username = body.username().trim().toLowerCase();

        if (!username.equals(user.getUsername())
                && users.existsByUsername(username)) {
            throw new ApiException(
                HttpStatus.CONFLICT,
                "Такой логин уже используется"
            );
        }

        user.setUsername(username);
        user.setFullName(body.fullName().trim());
        user.setActive(body.active());

        Set<String> allowedRoles = Set.of(
            "ROLE_DONOR",
            "ROLE_EDITOR",
            "ROLE_ADMIN"
        );

        Set<Role> assignedRoles = new java.util.HashSet<>();

        for (String roleName : body.roles()) {
            if (roleName == null || !allowedRoles.contains(roleName)) {
                throw new ApiException(
                    HttpStatus.BAD_REQUEST,
                    "Недопустимая роль: " + roleName
                );
            }

            Role role = roles.findByName(roleName)
                .orElseThrow(() -> new ApiException(
                    HttpStatus.INTERNAL_SERVER_ERROR,
                    "Роль отсутствует в БД: " + roleName
                ));

            assignedRoles.add(role);
        }

        user.setRoles(assignedRoles);

        return toDto(users.save(user));
    }


    @PostMapping("/users/{id}/reset-password")
    public Map<String, String> resetPassword(@PathVariable UUID id) {
       AppUser user = users.findById(id)
        .orElseThrow(() -> new ApiException(
            HttpStatus.NOT_FOUND,
            "Пользователь не найден"
        ));
        String temporary = "Temp" + UUID.randomUUID().toString().substring(0, 8) + "1";
        user.setPasswordHash(encoder.encode(temporary));
        user.setTemporaryPassword(true);
        users.save(user);
        return Map.of("temporaryPassword", temporary);
    }

    @GetMapping("/audit")
    public Page<AuditDto> audit(
        @RequestParam(defaultValue = "0") int page,
        @RequestParam(defaultValue = "20") int size,
        @RequestParam(defaultValue = "createdAt,desc") String sort
    ) {
        return audits.list(page, size, sort)
            .map(record -> new AuditDto(
                record.getId(),
                record.getCorrelationId(),
                record.getUserId(),
                record.getEventType(),
                record.getEntityType(),
                record.getEntityUuid(),
                record.getDescription(),
                record.getCreatedAt()
            ));
    }

    @PostMapping("/users")
    @ResponseStatus(HttpStatus.CREATED)
    public CreatedUserResponse createUser(
        @Valid @RequestBody CreateUserRequest request
    ) {
        String username = request.username().trim().toLowerCase();

        if (users.existsByUsername(username)) {
            throw new ApiException(
                HttpStatus.CONFLICT,
                "Пользователь с таким логином уже существует"
            );
        }

        Set<String> allowedRoles = Set.of(
            "ROLE_DONOR",
            "ROLE_EDITOR",
            "ROLE_ADMIN"
        );

        String roleName = request.role().trim().toUpperCase();

        if (!allowedRoles.contains(roleName)) {
            throw new ApiException(
                HttpStatus.BAD_REQUEST,
                "Недопустимая роль пользователя"
            );
        }

        Role role = roles.findByName(roleName)
            .orElseThrow(() -> new ApiException(
                HttpStatus.BAD_REQUEST,
                "Роль не найдена: " + roleName
            ));

        String temporaryPassword = generateTemporaryPassword();

        AppUser user = new AppUser();
        user.setUsername(username);
        user.setFullName(request.fullName().trim());
        user.setPasswordHash(encoder.encode(temporaryPassword));
        user.setActive(true);
        user.setTemporaryPassword(true);
        user.setRoles(Set.of(role));

        AppUser saved = users.save(user);

        return new CreatedUserResponse(
            saved.getId(),
            saved.getUsername(),
            saved.getFullName(),
            roleName,
            temporaryPassword,
            true
        );
    }

    private String generateTemporaryPassword() {
        byte[] bytes = new byte[18];
        new SecureRandom().nextBytes(bytes);

        return java.util.Base64.getUrlEncoder()
            .withoutPadding()
            .encodeToString(bytes) + "A1!";
    }

    private UserDto toDto(AppUser user) {
        return new UserDto(user.getId(), user.getUsername(), user.getFullName(), user.isActive(),
                user.isTemporaryPassword(), user.getRoles().stream().map(Role::getName)
                        .collect(java.util.stream.Collectors.toSet()));
    }
}
