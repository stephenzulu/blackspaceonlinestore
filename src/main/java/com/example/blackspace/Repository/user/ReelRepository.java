package com.example.blackspace.Repository.user;

import com.example.blackspace.Model.Reel;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ReelRepository extends JpaRepository<Reel, Long> {

    List<Reel> findByUsername(String username);

    List<Reel> findByUsernameOrderByCreatedAtDesc(String username);

    List<Reel> findAllByOrderByCreatedAtDesc();

    long countByUsername(String username);
}
