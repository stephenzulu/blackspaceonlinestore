package com.example.blackspace.Service.Reel;

import com.example.blackspace.Model.Reel;

import java.util.List;
import java.util.Optional;

public interface ReelService {

    List<Reel> getAllReels();

    List<Reel> getAllReelsDesc();

    List<Reel> getReelsByUsername(String username);

    Optional<Reel> getReelById(Long id);

    Reel saveReel(Reel reel);

    void deleteReel(Long id);

    long countByUsername(String username);
}
