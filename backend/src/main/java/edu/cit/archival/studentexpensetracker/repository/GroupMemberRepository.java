package edu.cit.archival.studentexpensetracker.repository;

import edu.cit.archival.studentexpensetracker.entity.Group;
import edu.cit.archival.studentexpensetracker.entity.GroupMember;
import edu.cit.archival.studentexpensetracker.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface GroupMemberRepository extends JpaRepository<GroupMember, Long> {
    boolean existsByGroupAndUser(Group group, User user);

    Optional<GroupMember> findByGroupAndUser(Group group, User user);
}