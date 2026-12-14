package standnote_backend.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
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
import standnote_backend.dtos.organization.OrganizationMemberResponseDto;
import standnote_backend.dtos.organization.UpdateMemberRoleRequestDto;
import standnote_backend.service.OrganizationMemberService;

import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/organizations/{organizationId}/members")
@RequiredArgsConstructor
public class OrganizationMemberController {

    private final OrganizationMemberService organizationMemberService;

    @GetMapping
    public ResponseEntity<Page<OrganizationMemberResponseDto>> listMembers(
            @PathVariable UUID organizationId,
            @PageableDefault(size = 20, sort = "createdAt", direction = Sort.Direction.ASC) Pageable pageable,
            @AuthenticationPrincipal Jwt jwt) {
        UUID currentUserId = UUID.fromString(jwt.getSubject());
        Page<OrganizationMemberResponseDto> response = organizationMemberService.listMembers(organizationId, currentUserId, pageable);
        return ResponseEntity.ok(response);
    }

    @PatchMapping("/{memberId}")
    public ResponseEntity<OrganizationMemberResponseDto> updateMemberRole(
            @PathVariable UUID organizationId,
            @PathVariable UUID memberId,
            @Valid @RequestBody UpdateMemberRoleRequestDto request,
            @AuthenticationPrincipal Jwt jwt) {
        UUID currentUserId = UUID.fromString(jwt.getSubject());
        OrganizationMemberResponseDto response = organizationMemberService.updateMemberRole(organizationId, memberId, request, currentUserId);
        return ResponseEntity.ok(response);
    }

    @DeleteMapping("/{memberId}")
    public ResponseEntity<Map<String, String>> removeMember(
            @PathVariable UUID organizationId,
            @PathVariable UUID memberId,
            @AuthenticationPrincipal Jwt jwt) {
        UUID currentUserId = UUID.fromString(jwt.getSubject());
        organizationMemberService.removeMember(organizationId, memberId, currentUserId);
        return ResponseEntity.ok(Map.of("message", "Member removed successfully"));
    }

    @PostMapping("/leave")
    public ResponseEntity<Map<String, String>> leaveOrganization(
            @PathVariable UUID organizationId,
            @AuthenticationPrincipal Jwt jwt) {
        UUID currentUserId = UUID.fromString(jwt.getSubject());
        organizationMemberService.leaveOrganization(organizationId, currentUserId);
        return ResponseEntity.ok(Map.of("message", "Successfully left the organization"));
    }
}

