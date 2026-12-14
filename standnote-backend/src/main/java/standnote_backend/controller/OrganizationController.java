package standnote_backend.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import standnote_backend.dtos.organization.CreateOrganizationRequestDto;
import standnote_backend.dtos.organization.OrganizationDetailsResponseDto;
import standnote_backend.dtos.organization.OrganizationResponseDto;
import standnote_backend.dtos.organization.UpdateOrganizationRequestDto;
import standnote_backend.dtos.organization.UserOrganizationResponseDto;
import standnote_backend.service.OrganizationService;

import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/organizations")
@RequiredArgsConstructor
public class OrganizationController {

    private final OrganizationService organizationService;

    @PostMapping
    public ResponseEntity<OrganizationResponseDto> createOrganization(
            @Valid @RequestBody CreateOrganizationRequestDto request,
            @AuthenticationPrincipal Jwt jwt) {
        UUID userId = UUID.fromString(jwt.getSubject());
        OrganizationResponseDto response = organizationService.createOrganization(request, userId);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping
    public ResponseEntity<Page<UserOrganizationResponseDto>> listMyOrganizations(
            @PageableDefault(size = 20, sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable,
            @AuthenticationPrincipal Jwt jwt) {
        UUID userId = UUID.fromString(jwt.getSubject());
        Page<UserOrganizationResponseDto> response = organizationService.listMyOrganizations(userId, pageable);
        return ResponseEntity.ok(response);
    }

    @GetMapping("/{organizationId}")
    public ResponseEntity<OrganizationDetailsResponseDto> getOrganizationDetails(
            @PathVariable UUID organizationId,
            @AuthenticationPrincipal Jwt jwt) {
        UUID userId = UUID.fromString(jwt.getSubject());
        OrganizationDetailsResponseDto response = organizationService.getOrganizationDetails(organizationId, userId);
        return ResponseEntity.ok(response);
    }

    @PatchMapping("/{organizationId}")
    public ResponseEntity<OrganizationResponseDto> updateOrganization(
            @PathVariable UUID organizationId,
            @Valid @RequestBody UpdateOrganizationRequestDto request,
            @AuthenticationPrincipal Jwt jwt) {
        UUID userId = UUID.fromString(jwt.getSubject());
        OrganizationResponseDto response = organizationService.updateOrganization(organizationId, request, userId);
        return ResponseEntity.ok(response);
    }

    @DeleteMapping("/{organizationId}")
    public ResponseEntity<Map<String, String>> deleteOrganization(
            @PathVariable UUID organizationId,
            @AuthenticationPrincipal Jwt jwt) {
        UUID userId = UUID.fromString(jwt.getSubject());
        organizationService.deleteOrganization(organizationId, userId);
        return ResponseEntity.ok(Map.of("message", "Organization deleted successfully"));
    }
}

