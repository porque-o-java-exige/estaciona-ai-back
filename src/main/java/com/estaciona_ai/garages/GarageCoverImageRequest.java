package com.estaciona_ai.garages;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

@Schema(description = "URL da nova imagem de capa da garagem")
public record GarageCoverImageRequest(
        @Schema(description = "URL da foto de capa", example = "https://estacionaaistorage.blob.core.windows.net/estaciona-ai-images/garages/cover.jpg")
        @NotBlank(message = "A URL da imagem de capa é obrigatória.")
        @Size(max = 1000)
        String coverImageUrl
) {
}