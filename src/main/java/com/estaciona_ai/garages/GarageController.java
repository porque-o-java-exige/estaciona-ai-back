package com.estaciona_ai.garages;

import com.estaciona_ai.security.SecurityUtils;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/garages")
@RequiredArgsConstructor
@CrossOrigin(origins = "*")
@Tag(name = "Garagens", description = "Busca por localização e gerenciamento de vagas de estacionamento")
public class GarageController {

    private final GarageService garageService;
    private final SecurityUtils securityUtils;

    @Operation(summary = "Criar Garagem", description = "Cadastra uma nova garagem atribuída ao proprietário logado.")
    @SecurityRequirement(name = "bearerAuth")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "201", description = "Garagem cadastrada com sucesso"),
            @ApiResponse(responseCode = "400", description = "Dados da vaga inválidos"),
            @ApiResponse(responseCode = "401", description = "Não autorizado")
    })
    @PostMapping
    public ResponseEntity<GarageResponse> createGarage(@Valid @RequestBody GarageRequest garageReq) {
        UUID ownerId = securityUtils.getAuthenticatedUserId();
        GarageResponse createdGarage = garageService.createGarage(garageReq, ownerId);

        URI location = ServletUriComponentsBuilder
                .fromCurrentRequest()
                .path("/{id}")
                .buildAndExpand(createdGarage.garageId())
                .toUri();

        return ResponseEntity.created(location).body(createdGarage);
    }

    @Operation(summary = "Listar Garagens Disponíveis", description = "Retorna todas as garagens ativas na plataforma. Endpoint público.")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Lista retornada com sucesso")
    })
    @GetMapping
    public ResponseEntity<List<GarageResponse>> getAllAvailableGarages() {
        return ResponseEntity.ok(garageService.getAllAvailableGarages());
    }

    @Operation(summary = "Listar Garagens do Proprietário", description = "Retorna todas as garagens pertencentes ao usuário logado.")
    @SecurityRequirement(name = "bearerAuth")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Lista de garagens retornada"),
            @ApiResponse(responseCode = "401", description = "Não autorizado")
    })
    @GetMapping("/owner")
    public ResponseEntity<List<GarageResponse>> getGaragesByOwner() {
        UUID ownerId = securityUtils.getAuthenticatedUserId();
        List<GarageResponse> garages = garageService.getGaragesByOwner(ownerId);
        return ResponseEntity.ok(garages);
    }

    @Operation(summary = "Buscar Garagem por ID", description = "Obtém informações detalhadas de uma garagem específica pelo ID. Endpoint público.")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Garagem encontrada"),
            @ApiResponse(responseCode = "404", description = "Garagem não encontrada")
    })
    @GetMapping("/{id}")
    public ResponseEntity<GarageResponse> getGarageById(
            @Parameter(description = "ID da Garagem", example = "a1111111-1111-1111-1111-111111111111") @PathVariable UUID id) {
        GarageResponse garageRes = garageService.getGarageById(id);
        return ResponseEntity.ok(garageRes);
    }

    @Operation(summary = "Buscar Garagens Próximas (Geolocalização)", description = "Busca paginada de garagens disponíveis em um raio de distância em Km a partir das coordenadas geográficas. Endpoint público.")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Página de garagens retornada")
    })
    @GetMapping("/nearby")
    public ResponseEntity<Page<GarageNearbyResponse>> getNearbyGarages(
            @Parameter(description = "Latitude inicial", example = "-23.6481") @RequestParam double lat,
            @Parameter(description = "Longitude inicial", example = "-46.7216") @RequestParam double lng,
            @Parameter(description = "Raio máximo de busca em Km", example = "10.0") @RequestParam(defaultValue = "10.0") double radius,
            @PageableDefault(size = 10, page = 0) Pageable pageable
    ) {
        return ResponseEntity.ok(garageService.findNearbyGarages(lat, lng, radius, pageable));
    }

    @Operation(summary = "Atualizar Garagem", description = "Atualiza os dados de uma vaga de garagem do proprietário.")
    @SecurityRequirement(name = "bearerAuth")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Garagem atualizada com sucesso"),
            @ApiResponse(responseCode = "400", description = "Dados da vaga inválidos"),
            @ApiResponse(responseCode = "401", description = "Não autorizado"),
            @ApiResponse(responseCode = "404", description = "Garagem não encontrada")
    })
    @PutMapping("/{id}")
    public ResponseEntity<GarageResponse> updateGarageById(
            @Parameter(description = "ID da Garagem", example = "a1111111-1111-1111-1111-111111111111") @PathVariable UUID id,
            @Valid @RequestBody GarageRequest garageReq
    ) {
        UUID ownerId = securityUtils.getAuthenticatedUserId();
        GarageResponse garageRes = garageService.updateGarageById(id, garageReq, ownerId);
        return ResponseEntity.ok(garageRes);
    }

    @Operation(summary = "Excluir Garagem", description = "Remove o cadastro de uma garagem pertencente ao proprietário.")
    @SecurityRequirement(name = "bearerAuth")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "204", description = "Garagem excluída com sucesso"),
            @ApiResponse(responseCode = "401", description = "Não autorizado"),
            @ApiResponse(responseCode = "404", description = "Garagem não encontrada")
    })
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteGarageById(
            @Parameter(description = "ID da Garagem", example = "a1111111-1111-1111-1111-111111111111") @PathVariable UUID id) {
        UUID ownerId = securityUtils.getAuthenticatedUserId();
        garageService.deleteGarageById(id, ownerId);
        return ResponseEntity.noContent().build();
    }

    @Operation(
            summary = "Upload da Foto de Capa da Garagem",
            description = "Envia um arquivo de imagem para o Azure Blob Storage e define exclusivamente como foto de capa (coverImageUrl)."
    )
    @SecurityRequirement(name = "bearerAuth")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Foto de capa atualizada com sucesso"),
            @ApiResponse(responseCode = "400", description = "Arquivo inválido"),
            @ApiResponse(responseCode = "401", description = "Não autorizado"),
            @ApiResponse(responseCode = "404", description = "Garagem não encontrada")
    })
    @PatchMapping(value = "/{id}/cover-image/upload", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<GarageResponse> uploadGarageCoverImage(
            @Parameter(description = "ID da Garagem") @PathVariable UUID id,
            @RequestPart("file") MultipartFile file
    ) {
        UUID ownerId = securityUtils.getAuthenticatedUserId();
        return ResponseEntity.ok(garageService.uploadGarageCoverImage(id, file, ownerId));
    }

    @Operation(
            summary = "Atualizar URL da Foto de Capa",
            description = "Define ou troca apenas a URL da foto de capa (coverImageUrl) da garagem."
    )
    @SecurityRequirement(name = "bearerAuth")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "URL da foto de capa atualizada com sucesso"),
            @ApiResponse(responseCode = "400", description = "URL inválida"),
            @ApiResponse(responseCode = "401", description = "Não autorizado"),
            @ApiResponse(responseCode = "404", description = "Garagem não encontrada")
    })
    @PatchMapping("/{id}/cover-image")
    public ResponseEntity<GarageResponse> updateGarageCoverImageUrl(
            @Parameter(description = "ID da Garagem") @PathVariable UUID id,
            @Valid @RequestBody GarageCoverImageRequest request
    ) {
        UUID ownerId = securityUtils.getAuthenticatedUserId();
        return ResponseEntity.ok(garageService.updateGarageCoverImageUrl(id, request, ownerId));
    }

    @Operation(
            summary = "Upload de Fotos da Galeria",
            description = "Envia uma ou mais fotos para o Azure Blob Storage e adiciona à lista de imagens (images) sem alterar a foto de capa."
    )
    @SecurityRequirement(name = "bearerAuth")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Fotos enviadas e adicionadas à galeria"),
            @ApiResponse(responseCode = "400", description = "Arquivos inválidos"),
            @ApiResponse(responseCode = "401", description = "Não autorizado"),
            @ApiResponse(responseCode = "404", description = "Garagem não encontrada")
    })
    @PostMapping(value = "/{id}/images/upload", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<GarageResponse> uploadGarageImages(
            @Parameter(description = "ID da Garagem") @PathVariable UUID id,
            @RequestPart("files") List<MultipartFile> files
    ) {
        UUID ownerId = securityUtils.getAuthenticatedUserId();
        return ResponseEntity.ok(garageService.uploadGarageImages(id, files, ownerId));
    }

    @Operation(
            summary = "Adicionar URLs na Galeria",
            description = "Adiciona uma lista de URLs na galeria (images) da garagem sem alterar a foto de capa."
    )
    @SecurityRequirement(name = "bearerAuth")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "URLs adicionadas à galeria com sucesso"),
            @ApiResponse(responseCode = "400", description = "Lista de URLs inválida"),
            @ApiResponse(responseCode = "401", description = "Não autorizado"),
            @ApiResponse(responseCode = "404", description = "Garagem não encontrada")
    })
    @PostMapping("/{id}/images")
    public ResponseEntity<GarageResponse> addGarageImageUrls(
            @Parameter(description = "ID da Garagem") @PathVariable UUID id,
            @Valid @RequestBody GarageImagesRequest request
    ) {
        UUID ownerId = securityUtils.getAuthenticatedUserId();
        return ResponseEntity.ok(garageService.addGarageImageUrls(id, request, ownerId));
    }

    @Operation(
            summary = "Remover Foto da Galeria",
            description = "Remove uma foto específica da lista de imagens (images) da garagem."
    )
    @SecurityRequirement(name = "bearerAuth")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Foto removida com sucesso"),
            @ApiResponse(responseCode = "401", description = "Não autorizado"),
            @ApiResponse(responseCode = "404", description = "Garagem ou imagem não encontrada")
    })
    @DeleteMapping("/{id}/images")
    public ResponseEntity<GarageResponse> removeGarageImage(
            @Parameter(description = "ID da Garagem") @PathVariable UUID id,
            @Parameter(description = "URL da imagem a ser removida") @RequestParam String imageUrl
    ) {
        UUID ownerId = securityUtils.getAuthenticatedUserId();
        return ResponseEntity.ok(garageService.removeGarageImage(id, imageUrl, ownerId));
    }
}