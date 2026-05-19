package edu.cit.archival.studentexpensetracker.group;

import edu.cit.archival.studentexpensetracker.auth.User;
import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "group_invites")
public class GroupInvite {

    public enum Status { PENDING, ACCEPTED, DECLINED }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne
    @JoinColumn(name = "group_id", nullable = false)
    private Group group;

    @ManyToOne
    @JoinColumn(name = "invited_by", nullable = false)
    private User invitedBy;

    @ManyToOne
    @JoinColumn(name = "invited_user", nullable = false)
    private User invitedUser;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Status status = Status.PENDING;

    @Column(nullable = false)
    private LocalDateTime createdAt = LocalDateTime.now();

    public GroupInvite() {}

    public GroupInvite(Group group, User invitedBy, User invitedUser) {
        this.group = group;
        this.invitedBy = invitedBy;
        this.invitedUser = invitedUser;
    }

    public Long getId() { return id; }
    public Group getGroup() { return group; }
    public User getInvitedBy() { return invitedBy; }
    public User getInvitedUser() { return invitedUser; }
    public Status getStatus() { return status; }
    public void setStatus(Status status) { this.status = status; }
    public LocalDateTime getCreatedAt() { return createdAt; }
}