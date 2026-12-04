package com.formagest.formagest.backend.serviceimpl;

import com.formagest.formagest.backend.dto.response.CategorieResponse;
import com.formagest.formagest.backend.mapper.CategorieMapper;
import com.formagest.formagest.backend.repository.CategorieRepository;
import com.formagest.formagest.backend.service.CategorieService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class CategorieServiceImpl implements CategorieService {

    private final CategorieRepository categorieRepository;
    private final CategorieMapper mapper;

    @Override
    public List<CategorieResponse> findAll() {
        return mapper.toResponseList(categorieRepository.findAllByOrderByNomAsc());
    }
}
