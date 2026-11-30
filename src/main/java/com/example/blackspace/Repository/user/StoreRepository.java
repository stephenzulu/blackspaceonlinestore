package com.example.blackspace.Repository.user;


import com.example.blackspace.Model.Stores.Store;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface StoreRepository extends JpaRepository<Store, Long> {
    Store findByStoreid(String storeid);

    Store findByid(Long id);

    List<Store> findByUsername(String username);

    List<Store> findByActiveTrue();

    List<Store> findAllByOrderByCreatedAtDesc();

    List<Store> findByNameContainingIgnoreCaseOrderByCreatedAtDesc(String name);

    List<Store> findByActiveTrueOrderByCreatedAtDesc();

    List<Store> findByActiveTrueAndNameContainingIgnoreCaseOrderByCreatedAtDesc(String name);

}
