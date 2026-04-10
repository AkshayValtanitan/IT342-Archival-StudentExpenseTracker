package edu.cit.archival.studentexpensetracker.repository;

import edu.cit.archival.studentexpensetracker.entity.Expense;
import edu.cit.archival.studentexpensetracker.entity.Group;
import edu.cit.archival.studentexpensetracker.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;

public interface ExpenseRepository extends JpaRepository<Expense, Long> {
    // Personal expenses for a user
    List<Expense> findByUserAndTypeOrderByDateDesc(User user, Expense.Type type);

    // Group expenses for a specific group
    List<Expense> findByGroupOrderByDateDesc(Group group);

    // All expenses visible to a user (personal + all groups they belong to)
    @Query("SELECT e FROM Expense e WHERE e.user = :user OR " +
            "(e.type = 'GROUP' AND e.group IN " +
            "(SELECT m.group FROM GroupMember m WHERE m.user = :user))" +
            " ORDER BY e.date DESC")
    List<Expense> findAllVisibleToUser(@Param("user") User user);
}