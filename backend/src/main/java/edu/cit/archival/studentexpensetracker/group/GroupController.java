package edu.cit.archival.studentexpensetracker.group;

import edu.cit.archival.studentexpensetracker.auth.User;
import edu.cit.archival.studentexpensetracker.group.AddMemberRequest;
import edu.cit.archival.studentexpensetracker.group.GroupInvite;
import edu.cit.archival.studentexpensetracker.group.GroupInviteRepository;
import edu.cit.archival.studentexpensetracker.auth.UserRepository;
import edu.cit.archival.studentexpensetracker.shared.ApiResponse;
import jakarta.servlet.http.HttpSession;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/groups")
public class GroupController {

    private final GroupRepository groupRepository;
    private final GroupMemberRepository groupMemberRepository;
    private final UserRepository userRepository;
    private final GroupInviteRepository groupInviteRepository;

    public GroupController(GroupRepository groupRepository,
                    GroupMemberRepository groupMemberRepository,
                    GroupInviteRepository groupInviteRepository,
                    UserRepository userRepository) {
    this.groupRepository = groupRepository;
    this.groupMemberRepository = groupMemberRepository;
    this.groupInviteRepository = groupInviteRepository;
    this.userRepository = userRepository;
}

    @PostMapping
    public ResponseEntity<ApiResponse> createGroup(@RequestBody GroupRequest request,
            HttpSession session) {
        User user = getSessionUser(session);
        if (user == null)
            return unauthorized();

        if (request.getName() == null || request.getName().trim().isEmpty()) {
            return ResponseEntity.badRequest()
                    .body(new ApiResponse(false, "Group name is required"));
        }

        Group group = new Group();
        group.setName(request.getName().trim());
        group.setCreatedBy(user);
        groupRepository.save(group);

        // Add creator as first member
        GroupMember member = new GroupMember(group, user);
        groupMemberRepository.save(member);

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(new ApiResponse(true, "Group created", Map.of("id", group.getId())));
    }

    @GetMapping
    public ResponseEntity<ApiResponse> getGroups(HttpSession session) {
        User user = getSessionUser(session);
        if (user == null)
            return unauthorized();

        List<Group> groups = groupRepository.findGroupsByMember(user);
        List<Map<String, Object>> data = groups.stream()
                .map(g -> Map.<String, Object>of(
                        "id", g.getId(),
                        "name", g.getName(),
                        "createdBy", g.getCreatedBy().getName(),
                        "memberCount", g.getMembers().size(),
                        "createdAt", g.getCreatedAt().toString()))
                .collect(Collectors.toList());

        return ResponseEntity.ok(new ApiResponse(true, "Success", data));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse> getGroup(@PathVariable Long id, HttpSession session) {
        User user = getSessionUser(session);
        if (user == null)
            return unauthorized();

        Group group = groupRepository.findById(id).orElse(null);
        if (group == null)
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(new ApiResponse(false, "Group not found"));

        if (!groupMemberRepository.existsByGroupAndUser(group, user)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body(new ApiResponse(false, "You are not a member of this group"));
        }

        List<Map<String, Object>> members = group.getMembers().stream()
                .map(m -> Map.<String, Object>of(
                        "id", m.getUser().getId(),
                        "name", m.getUser().getName(),
                        "email", m.getUser().getEmail()))
                .collect(Collectors.toList());

        Map<String, Object> data = Map.of(
                "id", group.getId(),
                "name", group.getName(),
                "createdBy", group.getCreatedBy().getName(),
                "createdAt", group.getCreatedAt().toString(),
                "members", members);

        return ResponseEntity.ok(new ApiResponse(true, "Success", data));
    }

    @PostMapping("/invites/{inviteId}/respond")
    public ResponseEntity<ApiResponse> respondToInvite(@PathVariable Long inviteId,
                                                        @RequestParam String action,
                                                        HttpSession session) {
        User user = getSessionUser(session);
        if (user == null) return unauthorized();

        GroupInvite invite = groupInviteRepository
                .findByIdAndInvitedUser(inviteId, user).orElse(null);
        if (invite == null) return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .body(new ApiResponse(false, "Invite not found"));

        if (invite.getStatus() != GroupInvite.Status.PENDING) {
            return ResponseEntity.badRequest()
                    .body(new ApiResponse(false, "Invite already responded to"));
        }

        if ("accept".equalsIgnoreCase(action)) {
            invite.setStatus(GroupInvite.Status.ACCEPTED);
            groupInviteRepository.save(invite);
            groupMemberRepository.save(new GroupMember(invite.getGroup(), user));
            return ResponseEntity.ok(new ApiResponse(true, "Invite accepted"));
        } else if ("decline".equalsIgnoreCase(action)) {
            invite.setStatus(GroupInvite.Status.DECLINED);
            groupInviteRepository.save(invite);
            return ResponseEntity.ok(new ApiResponse(true, "Invite declined"));
        }

        return ResponseEntity.badRequest()
                .body(new ApiResponse(false, "Invalid action. Use 'accept' or 'decline'"));
    }

    @GetMapping("/invites")
    public ResponseEntity<ApiResponse> getMyInvites(HttpSession session) {
        User user = getSessionUser(session);
        if (user == null) return unauthorized();

        List<GroupInvite> invites = groupInviteRepository
                .findByInvitedUserAndStatus(user, GroupInvite.Status.PENDING);

        List<Map<String, Object>> data = invites.stream()
                .map(i -> Map.<String, Object>of(
                        "id", i.getId(),
                        "groupId", i.getGroup().getId(),
                        "groupName", i.getGroup().getName(),
                        "invitedBy", i.getInvitedBy().getName(),
                        "createdAt", i.getCreatedAt().toString()))
                .collect(Collectors.toList());

        return ResponseEntity.ok(new ApiResponse(true, "Success", data));
    }

    @PutMapping("/{id}")
    public ResponseEntity<ApiResponse> updateGroup(@PathVariable Long id,
            @RequestBody GroupRequest request,
            HttpSession session) {
        User user = getSessionUser(session);
        if (user == null)
            return unauthorized();

        Group group = groupRepository.findById(id).orElse(null);
        if (group == null)
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(new ApiResponse(false, "Group not found"));

        if (!group.getCreatedBy().getId().equals(user.getId())) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body(new ApiResponse(false, "Only the group creator can edit this group"));
        }

        group.setName(request.getName().trim());
        groupRepository.save(group);
        return ResponseEntity.ok(new ApiResponse(true, "Group updated"));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<ApiResponse> deleteGroup(@PathVariable Long id, HttpSession session) {
        User user = getSessionUser(session);
        if (user == null)
            return unauthorized();

        Group group = groupRepository.findById(id).orElse(null);
        if (group == null)
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(new ApiResponse(false, "Group not found"));

        if (!group.getCreatedBy().getId().equals(user.getId())) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body(new ApiResponse(false, "Only the group creator can delete this group"));
        }

        groupRepository.delete(group);
        return ResponseEntity.ok(new ApiResponse(true, "Group deleted"));
    }

    @PostMapping("/{id}/invite")
    public ResponseEntity<ApiResponse> inviteMember(@PathVariable Long id,
                                                    @RequestBody AddMemberRequest request,
                                                    HttpSession session) {
        User user = getSessionUser(session);
        if (user == null) return unauthorized();

        Group group = groupRepository.findById(id).orElse(null);
        if (group == null) return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .body(new ApiResponse(false, "Group not found"));

        if (!groupMemberRepository.existsByGroupAndUser(group, user)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body(new ApiResponse(false, "You are not a member of this group"));
        }

        User invitedUser = userRepository.findByEmail(request.getEmail()).orElse(null);
        if (invitedUser == null) return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .body(new ApiResponse(false, "No user found with that email"));

        if (groupMemberRepository.existsByGroupAndUser(group, invitedUser)) {
            return ResponseEntity.status(HttpStatus.CONFLICT)
                    .body(new ApiResponse(false, "User is already a member of this group"));
        }

        if (groupInviteRepository.existsByGroupAndInvitedUserAndStatus(
                group, invitedUser, GroupInvite.Status.PENDING)) {
            return ResponseEntity.status(HttpStatus.CONFLICT)
                    .body(new ApiResponse(false, "Invite already sent to this user"));
        }

        groupInviteRepository.save(new GroupInvite(group, user, invitedUser));
        return ResponseEntity.ok(new ApiResponse(true, "Invite sent successfully"));
    }

    @DeleteMapping("/{id}/members/{userId}")
    public ResponseEntity<ApiResponse> removeMember(@PathVariable Long id,
                                                    @PathVariable Long userId,
                                                    HttpSession session) {
        User user = getSessionUser(session);
        if (user == null) return unauthorized();

        Group group = groupRepository.findById(id).orElse(null);
        if (group == null) return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .body(new ApiResponse(false, "Group not found"));

        if (!group.getCreatedBy().getId().equals(user.getId())) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body(new ApiResponse(false, "Only the group creator can remove members"));
        }

        User memberToRemove = userRepository.findById(userId).orElse(null);
        if (memberToRemove == null) return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .body(new ApiResponse(false, "User not found"));

        GroupMember gm = groupMemberRepository.findByGroupAndUser(group, memberToRemove)
                .orElse(null);
        if (gm == null) return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .body(new ApiResponse(false, "User is not a member of this group"));

        groupMemberRepository.delete(gm);
        return ResponseEntity.ok(new ApiResponse(true, "Member removed"));
    }

    @DeleteMapping("/{id}/leave")
    public ResponseEntity<ApiResponse> leaveGroup(@PathVariable Long id, HttpSession session) {
        User user = getSessionUser(session);
        if (user == null) return unauthorized();

        Group group = groupRepository.findById(id).orElse(null);
        if (group == null) return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .body(new ApiResponse(false, "Group not found"));

        if (group.getCreatedBy().getId().equals(user.getId())) {
            return ResponseEntity.badRequest()
                    .body(new ApiResponse(false, "Group creator cannot leave. Delete the group instead."));
        }

        GroupMember gm = groupMemberRepository.findByGroupAndUser(group, user).orElse(null);
        if (gm == null) return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .body(new ApiResponse(false, "You are not a member of this group"));

        groupMemberRepository.delete(gm);
        return ResponseEntity.ok(new ApiResponse(true, "You have left the group"));
    }

    private User getSessionUser(HttpSession session) {
        String email = (String) session.getAttribute("email");
        if (email == null)
            return null;
        return userRepository.findByEmail(email).orElse(null);
    }

    private ResponseEntity<ApiResponse> unauthorized() {
        return ResponseEntity.status(401).body(new ApiResponse(false, "Not logged in"));
    }
}