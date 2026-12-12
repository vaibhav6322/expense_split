package com.example.expensesplit.controller;

import com.example.expensesplit.dto.request.AddGroupMemberRequest;
import com.example.expensesplit.dto.request.CreateGroupRequest;
import com.example.expensesplit.dto.response.GroupDetailsResponse;
import com.example.expensesplit.dto.response.GroupMemberResponse;
import com.example.expensesplit.dto.response.GroupResponse;
import com.example.expensesplit.security.CurrentUserId;
import com.example.expensesplit.service.GroupService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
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
            @CurrentUserId UUID userId,
            @Valid @RequestBody CreateGroupRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(groupService.createGroup(userId, request));
    }

    @GetMapping
    public List<GroupResponse> listGroups(@CurrentUserId UUID userId) {
        return groupService.listGroups(userId);
    }

    @GetMapping("/{groupId}")
    public GroupDetailsResponse getGroup(
            @CurrentUserId UUID userId,
            @PathVariable UUID groupId
    ) {
        return groupService.getGroup(userId, groupId);
    }

    @PostMapping("/{groupId}/members")
    public GroupMemberResponse addMember(
            @CurrentUserId UUID actorId,
            @PathVariable UUID groupId,
            @Valid @RequestBody AddGroupMemberRequest request
    ) {
        return groupService.addMember(actorId, groupId, request);
    }

    @DeleteMapping("/{groupId}/members/me")
    public ResponseEntity<Void> leaveGroup(
            @CurrentUserId UUID userId,
            @PathVariable UUID groupId
    ) {
        groupService.leaveGroup(userId, groupId);
        return ResponseEntity.noContent().build();
    }

    @DeleteMapping("/{groupId}/members/{userId}")
    public ResponseEntity<Void> removeMember(
            @CurrentUserId UUID actorId,
            @PathVariable UUID groupId,
            @PathVariable UUID userId
    ) {
        groupService.removeMember(actorId, groupId, userId);
        return ResponseEntity.noContent().build();
    }
}
