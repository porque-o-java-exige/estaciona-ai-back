package com.estaciona_ai.users;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record UserResetPasswordRequest(
        @NotBlank(message = "O e-mail é obrigatório")
        @Email(message = "Formato de e-mail inválido")
        String email,

        @NotBlank(message = "O código é obrigatório")
        @Pattern(regexp = "^[0-9]{6}$", message = "O código deve conter 6 dígitos numéricos")
        String code,

        @NotBlank(message = "A nova senha é obrigatória")
        @Size(min = 9, max = 18, message = "A senha deve ter entre 6 e 18 caracteres")
        String newPassword
) {}