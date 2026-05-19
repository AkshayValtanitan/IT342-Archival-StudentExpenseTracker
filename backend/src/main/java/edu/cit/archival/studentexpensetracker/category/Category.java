package edu.cit.archival.studentexpensetracker.category;

import edu.cit.archival.studentexpensetracker.auth.User;
import jakarta.persistence.*;

@Entity
@Table(name = "categories")
public class Category {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String name;

    @Column(nullable = false)
    private boolean custom = false;

    @ManyToOne
    @JoinColumn(name = "user_id")
    private User user; // null for predefined categories

    public Category() {
    }

    public Category(String name, boolean custom, User user) {
        this.name = name;
        this.custom = custom;
        this.user = user;
    }

    public Long getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public boolean isCustom() {
        return custom;
    }

    public void setCustom(boolean custom) {
        this.custom = custom;
    }

    public User getUser() {
        return user;
    }

    public void setUser(User user) {
        this.user = user;
    }
}