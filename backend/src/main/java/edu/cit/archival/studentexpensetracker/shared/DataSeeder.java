package edu.cit.archival.studentexpensetracker.shared;

import edu.cit.archival.studentexpensetracker.category.Category;
import edu.cit.archival.studentexpensetracker.category.CategoryRepository;

import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;

@Configuration
public class DataSeeder {

    @Bean
    public CommandLineRunner seedCategories(CategoryRepository categoryRepository) {
        return args -> {
            if (categoryRepository.count() == 0) {
                List<String> defaults = List.of(
                        "Food & Dining", "Transport", "School",
                        "Entertainment", "Health", "Housing",
                        "Clothing", "Utilities", "Other");
                defaults.forEach(name -> categoryRepository.save(new Category(name, false, null)));
                System.out.println("Default categories seeded.");
            }
        };
    }
}