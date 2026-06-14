package com.movie.system.service;

import org.springframework.stereotype.Service;
import lombok.RequiredArgsConstructor;
import com.movie.system.repository.HallRepository;
import com.movie.system.dto.request.HallRequest;
import com.movie.system.dto.response.HallDTO;
import com.movie.system.entity.Hall;

import java.util.List;

@Service
@RequiredArgsConstructor
public class HallService {

    private final HallRepository hallRepository;

    public List<HallDTO> listAll() {
        return hallRepository.findAll().stream()
                .map(Hall::toDTO)
                .toList();
    }

    public HallDTO getById(long id) {
        return hallRepository.findById(id).map(Hall::toDTO).orElse(null);
    }

    public HallDTO create(HallRequest request) {
        Hall hall = new Hall();
        hall.setName(request.getName());
        hall.setRows(request.getRows());
        hall.setCols(request.getCols());
        hall.setSeatMap(request.getSeatMap());
        hall.setStatus(request.getStatus() != null ? request.getStatus() : "ENABLED");
        hallRepository.save(hall);
        return hall.toDTO();
    }

    public HallDTO update(long id, HallRequest request) {
        Hall hall = hallRepository.findById(id).orElse(null);
        if (hall == null)
            return null;

        hall.setName(request.getName());
        hall.setRows(request.getRows());
        hall.setCols(request.getCols());
        hall.setSeatMap(request.getSeatMap());
        hall.setStatus(request.getStatus() != null ? request.getStatus() : "ENABLED");
        hallRepository.save(hall);
        return hall.toDTO();
    }

    public boolean delete(long id) {
        if (!hallRepository.existsById(id))
            return false;
        hallRepository.deleteById(id);
        return true;
    }
}
