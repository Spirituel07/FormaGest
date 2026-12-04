package com.formagest.formagest.backend.mapper;

import com.formagest.formagest.backend.dto.response.EntrepriseResponse;
import com.formagest.formagest.backend.model.Entreprise;
import org.mapstruct.Mapper;

import java.util.List;

@Mapper(componentModel = "spring")
public interface EntrepriseMapper {

    EntrepriseResponse toResponse(Entreprise entreprise);

    List<EntrepriseResponse> toResponseList(List<Entreprise> entreprises);
}
