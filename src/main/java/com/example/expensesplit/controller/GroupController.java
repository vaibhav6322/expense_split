package com.example.expensesplit.controller;

import com.example.expensesplit.dto.request.AddGroupMemberRequest;
import com.example.expensesplit.dto.request.CreateGroupRequest;
import com.example.expensesplit.dto.response.GroupDetailsResponse;
import com.example.expensesplit.dto.response.GroupMemberResponse;
import com.example.expensesplit.dto.response.GroupResponse;
import com.example.expensesplit.service.GroupService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/groups")
public class GroupController {

    private final GroupService groupService;

    public GroupController(GroupService groupService) {
        this.groupService = groupService;
    }

    @PostMapping
    public ResponseEntity<GroupDetailsResponse> createGroup(
            @AuthenticationPrincipal Jwt jwt,
            @Valid @RequestBody CreateGroupRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(groupService.createGroup(userId(jwt), request));
    }

    @GetMapping
    public List<GroupResponse> listGroups(@AuthenticationPrincipal Jwt jwt) {
        return groupService.listGroups(userId(jwt));
    }

    @GetMapping("/{groupId}")
    public GroupDetailsResponse getGroup(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable UUID groupId
    ) {
        return groupService.getGroup(userId(jwt), groupId);
    }

    @PostMapping("/{groupId}/members")
    public GroupMemberResponse addMember(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable UUID groupId,
            @Valid @RequestBody AddGroupMemberRequest request
    ) {
        return groupService.addMember(userId(jwt), groupId, request);
    }

    @DeleteMapping("/{groupId}/members/me")
    public ResponseEntity<Void> leaveGroup(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable UUID groupId
    ) {
        groupService.leaveGroup(userId(jwt), groupId);
        return ResponseEntity.noContent().build();
    }

    @DeleteMapping("/{groupId}/members/{userId}")
    public ResponseEntity<Void> removeMember(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable UUID groupId,
            @PathVariable UUID userId
    ) {
        groupService.removeMember(userId(jwt), groupId, userId);
        return ResponseEntity.noContent().build();
    }

    private static UUID userId(Jwt jwt) {
        return UUID.fromString(jwt.getSubject());
    }
}
