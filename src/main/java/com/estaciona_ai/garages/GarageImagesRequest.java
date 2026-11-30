package com.estaciona_ai.garages;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;

import java.util.List;

@Schema(description = "Lista de URLs para adicionar à galeria da garagem")
public record GarageImagesRequest(
        @Schema(description = "URLs das fotos da garagem")
        @NotEmpty(message = "A lista de imagens não pode estar vazia.")
        List<@NotBlank @Size(max = 1000) String> images
) {
}