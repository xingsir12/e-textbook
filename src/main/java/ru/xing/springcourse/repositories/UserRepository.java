package ru.xing.springcourse.repositories;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import ru.xing.springcourse.models.Role;
import ru.xing.springcourse.models.User;

import java.util.List;
import java.util.Optional;

@Repository
public interface UserRepository extends JpaRepository<User, Integer> {
    Optional<User> findByUsername(String username);
    Optional<User> findByEmail(String email);
    boolean existsByUsername(String username);
    boolean existsByEmail(String email);

    // Новые методы
    List<User> findByRole(Role role);

    List<User> findByRoleAndUsernameContainingIgnoreCaseOrRoleAndFullNameContainingIgnoreCase(
            Role role1, String username, Role role2, String fullName
    );
}
