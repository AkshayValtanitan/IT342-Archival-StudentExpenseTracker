package edu.cit.archival.studentexpensetracker.repository;

import edu.cit.archival.studentexpensetracker.entity.Category;
import edu.cit.archival.studentexpensetracker.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface CategoryRepository extends JpaRepository<Category, Long> {
    List<Category> findByUserIsNullOrUser(User user);
}