package edu.cit.archival.studentexpensetracker.category;

import edu.cit.archival.studentexpensetracker.auth.User;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface CategoryRepository extends JpaRepository<Category, Long> {
    List<Category> findByUserIsNullOrUser(User user);
}