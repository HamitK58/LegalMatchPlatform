package com.hamitk.legalmatchplatform.repository;

import com.hamitk.legalmatchplatform.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface UserRepository extends JpaRepository<User, Long> {
    // Sadece bu satırı yazarak, email'e göre kullanıcı arayan devasa bir SQL sorgusunu Spring'e yazdırmış oluyoruz.
    Optional<User> findByEmail(String email);
}