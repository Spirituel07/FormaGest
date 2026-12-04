package com.formagest.formagest.backend.mapper;

import com.formagest.formagest.backend.dto.response.CategorieResponse;
import com.formagest.formagest.backend.model.Categorie;
import org.mapstruct.Mapper;

import java.util.List;

@Mapper(componentModel = "spring")
public interface CategorieMapper {

    CategorieResponse toResponse(Categorie categorie);

    List<CategorieResponse> toResponseList(List<Categorie> categories);
}
