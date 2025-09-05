package com.cineflix.service;

import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.cineflix.entity.Sala;
import com.cineflix.repository.SalaRepository;


@Service
public class SalaService {

    @Autowired
    private SalaRepository salaRepository;

    public List<Sala> getAllSalas() {
        return salaRepository.findAll();
    }

    public Sala getSalaById(int id) {
        return salaRepository.findById(id).orElse(null);
    }

    public Sala saveSala(Sala sala) {
        return salaRepository.save(sala);
    }

    public void deleteSala(int id) {
        salaRepository.deleteById(id);
    }
}
