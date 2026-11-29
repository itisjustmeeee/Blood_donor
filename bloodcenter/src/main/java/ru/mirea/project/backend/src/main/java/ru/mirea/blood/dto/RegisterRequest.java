
package ru.mirea.blood.dto;

import jakarta.validation.constraints.*;

public record RegisterRequest(

    @NotBlank(message = "Email обязателен")
    @Email(message = "Некорректный email")
    @Size(max = 100, message = "Email слишком длинный")
    String username,

    @NotBlank(message = "Пароль обязателен")
    @Size(min = 10, max = 200, message = "Пароль должен содержать от 10 до 200 символов")
    String password,

    @NotBlank(message = "ФИО обязательно")
    @Size(max = 150, message = "ФИО слишком длинное")
    String fullName,

    @Min(value = 18, message = "Возраст должен быть не менее 18 лет")
    @Max(value = 120, message = "Некорректный возраст")
    int age,

    @Size(max = 30, message = "Слишком длинное значение пола")
    String gender,

    @Min(value = 50, message = "Вес должен быть не менее 50 кг")
    @Max(value = 300, message = "Некорректный вес")
    int weight
) {}
