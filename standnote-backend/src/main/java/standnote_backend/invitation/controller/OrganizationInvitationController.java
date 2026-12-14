package standnote_backend.invitation.controller;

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
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import standnote_backend.invitation.dto.CreateInvitationRequestDto;
import standnote_backend.invitation.dto.InvitationActionResponseDto;
import standnote_backend.invitation.dto.InvitationPreviewResponseDto;
import standnote_backend.invitation.dto.InvitationTokenRequestDto;
import standnote_backend.invitation.dto.OrganizationInvitationResponseDto;
import standnote_backend.invitation.enums.InvitationStatus;
import standnote_backend.invitation.service.OrganizationInvitationService;

import java.util.Map;
import java.util.UUID;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1")
public class OrganizationInvitationController {

    private final OrganizationInvitationService invitationService;

    @PostMapping("/organizations/{organizationId}/invitations")
    public ResponseEntity<Map<String, Object>> createInvitation(
            @PathVariable UUID organizationId,
            @Valid @RequestBody CreateInvitationRequestDto request,
            @AuthenticationPrincipal Jwt jwt) {
        UUID currentUserId = UUID.fromString(jwt.getSubject());
        OrganizationInvitationResponseDto data = invitationService.createInvitation(organizationId, currentUserId, request);
        return ResponseEntity.status(HttpStatus.CREATED).body(Map.of(
                "success", true,
                "message", "Invitation created. The email is queued for delivery.",
                "data", data
        ));
    }

    @GetMapping("/organizations/{organizationId}/invitations")
    public ResponseEntity<Page<OrganizationInvitationResponseDto>> listInvitations(
            @PathVariable UUID organizationId,
            @RequestParam(required = false) InvitationStatus status,
            @PageableDefault(size = 20, sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable,
            @AuthenticationPrincipal Jwt jwt) {
        UUID currentUserId = UUID.fromString(jwt.getSubject());
        return ResponseEntity.ok(invitationService.listInvitations(organizationId, currentUserId, status, pageable));
    }

    @PostMapping("/organizations/{organizationId}/invitations/{invitationId}/resend")
    public ResponseEntity<OrganizationInvitationResponseDto> resendInvitation(
            @PathVariable UUID organizationId,
            @PathVariable UUID invitationId,
            @AuthenticationPrincipal Jwt jwt) {
        UUID currentUserId = UUID.fromString(jwt.getSubject());
        return ResponseEntity.ok(invitationService.resendInvitation(organizationId, invitationId, currentUserId));
    }

    @PostMapping("/organizations/{organizationId}/invitations/{invitationId}/revoke")
    public ResponseEntity<OrganizationInvitationResponseDto> revokeInvitation(
            @PathVariable UUID organizationId,
            @PathVariable UUID invitationId,
            @AuthenticationPrincipal Jwt jwt) {
        UUID currentUserId = UUID.fromString(jwt.getSubject());
        return ResponseEntity.ok(invitationService.revokeInvitation(organizationId, invitationId, currentUserId));
    }

    @PostMapping("/invitations/preview")
    public ResponseEntity<InvitationPreviewResponseDto> previewInvitation(
            @Valid @RequestBody InvitationTokenRequestDto request) {
        return ResponseEntity.ok(invitationService.previewInvitation(request.getToken()));
    }

    @PostMapping("/invitations/accept")
    public ResponseEntity<Map<String, Object>> acceptInvitation(
            @Valid @RequestBody InvitationTokenRequestDto request,
            @AuthenticationPrincipal Jwt jwt) {
        UUID currentUserId = UUID.fromString(jwt.getSubject());
        InvitationActionResponseDto data = invitationService.acceptInvitation(request.getToken(), currentUserId);
        return ResponseEntity.ok(Map.of(
                "success", true,
                "message", "You have successfully joined the organization.",
                "data", data
        ));
    }

    @PostMapping("/invitations/decline")
    public ResponseEntity<Map<String, Object>> declineInvitation(
            @Valid @RequestBody InvitationTokenRequestDto request,
            @AuthenticationPrincipal Jwt jwt) {
        UUID currentUserId = UUID.fromString(jwt.getSubject());
        InvitationActionResponseDto data = invitationService.declineInvitation(request.getToken(), currentUserId);
        return ResponseEntity.ok(Map.of(
                "success", true,
                "message", "Invitation declined.",
                "data", data
        ));
    }
}
