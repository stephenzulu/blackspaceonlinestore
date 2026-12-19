package com.example.blackspace.Service.Reel;

import com.example.blackspace.Model.Reel;
import com.example.blackspace.Repository.user.ReelRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

@Service
@Transactional(readOnly = true)
public class ReelServiceImpl implements ReelService {

    private final ReelRepository reelRepository;

    public ReelServiceImpl(ReelRepository reelRepository) {
        this.reelRepository = reelRepository;
    }

    @Override
    public List<Reel> getAllReels() {
        return reelRepository.findAll();
    }

    @Override
    public List<Reel> getAllReelsDesc() {
        return reelRepository.findAllByOrderByCreatedAtDesc();
    }

    @Override
    public List<Reel> getReelsByUsername(String username) {
        return reelRepository.findByUsernameOrderByCreatedAtDesc(username);
    }

    @Override
    public Optional<Reel> getReelById(Long id) {
        return reelRepository.findById(id);
    }

    @Override
    @Transactional
    public Reel saveReel(Reel reel) {
        return reelRepository.save(reel);
    }

    @Override
    @Transactional
    public void deleteReel(Long id) {
        reelRepository.deleteById(id);
    }

    @Override
    public long countByUsername(String username) {
        return reelRepository.countByUsername(username);
    }
}
