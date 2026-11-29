package ru.mirea.blood.controller;

import jakarta.validation.Valid;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import ru.mirea.blood.domain.Tag;
import ru.mirea.blood.dto.TagDto;
import ru.mirea.blood.dto.TagRequest;
import ru.mirea.blood.error.ApiException;
import ru.mirea.blood.repository.TagRepository;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/tags")
@CrossOrigin(origins = "*")
public class TagController {

    private final TagRepository tags;

    public TagController(TagRepository tags) {
        this.tags = tags;
    }

    // Получение всех тегов
    @GetMapping
    public List<TagDto> getAll() {
        return tags.findAll().stream()
                .map(this::toDto)
                .toList();
    }

    // Получение одного тега
    @GetMapping("/{id}")
    public TagDto getById(@PathVariable UUID id) {
        Tag tag = tags.findById(id)
                .orElseThrow(() -> new ApiException(
                        HttpStatus.NOT_FOUND,
                        "Тег не найден"
                ));

        return toDto(tag);
    }

    // Создание тега
    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    @ResponseStatus(HttpStatus.CREATED)
    public TagDto create(@Valid @RequestBody TagRequest request) {
        String name = request.name().trim();

        if (tags.findByNameIgnoreCase(name).isPresent()) {
            throw new ApiException(
                    HttpStatus.CONFLICT,
                    "Тег с таким названием уже существует"
            );
        }

        Tag tag = new Tag();
        tag.setName(name);

        return toDto(tags.save(tag));
    }

    // Изменение тега
    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public TagDto update(
            @PathVariable UUID id,
            @Valid @RequestBody TagRequest request
    ) {
        Tag tag = tags.findById(id)
                .orElseThrow(() -> new ApiException(
                        HttpStatus.NOT_FOUND,
                        "Тег не найден"
                ));

        String name = request.name().trim();

        tags.findByNameIgnoreCase(name).ifPresent(existing -> {
            if (!existing.getId().equals(id)) {
                throw new ApiException(
                        HttpStatus.CONFLICT,
                        "Тег с таким названием уже существует"
                );
            }
        });

        tag.setName(name);

        return toDto(tags.save(tag));
    }

    // Удаление тега
    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable UUID id) {
        Tag tag = tags.findById(id)
                .orElseThrow(() -> new ApiException(
                        HttpStatus.NOT_FOUND,
                        "Тег не найден"
                ));

        try {
            tags.delete(tag);
            tags.flush();
        } catch (DataIntegrityViolationException ex) {
            throw new ApiException(
                    HttpStatus.CONFLICT,
                    "Нельзя удалить тег, который используется в заявках"
            );
        }
    }

    private TagDto toDto(Tag tag) {
        return new TagDto(tag.getId(), tag.getName());
    }
}