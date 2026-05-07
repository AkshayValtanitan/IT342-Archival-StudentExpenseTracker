package edu.cit.archival.studentexpensetracker.group;

import edu.cit.archival.studentexpensetracker.auth.User;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface GroupInviteRepository extends JpaRepository<GroupInvite, Long> {
    List<GroupInvite> findByInvitedUserAndStatus(User user, GroupInvite.Status status);
    boolean existsByGroupAndInvitedUserAndStatus(Group group, User user, GroupInvite.Status status);
    Optional<GroupInvite> findByIdAndInvitedUser(Long id, User user);
}