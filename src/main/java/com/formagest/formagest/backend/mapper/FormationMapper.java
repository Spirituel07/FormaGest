package com.formagest.formagest.backend.mapper;

import com.formagest.formagest.backend.common.GestionUtils;
import com.formagest.formagest.backend.dto.response.FormationResponse;
import com.formagest.formagest.backend.model.Formation;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface FormationMapper {

    @Mapping(target = "categorieId",         source = "categorie.id")
    @Mapping(target = "categorieNom",        source = "categorie.nom")
    @Mapping(target = "categorieCouleur",    source = "categorie.couleur")
    @Mapping(target = "formateurId",         source = "formateur.id")
    @Mapping(target = "formateurNom",        expression = "java(nomFormateur(f))")
    @Mapping(target = "formateurSpecialite", source = "formateur.specialite")
    FormationResponse toResponse(Formation f);

    default String nomFormateur(Formation f) {
        if (f.getFormateur() == null || f.getFormateur().getUser() == null) {
            return null;
        }
        return GestionUtils.fullName(
                f.getFormateur().getUser().getFirstName(),
                f.getFormateur().getUser().getLastName());
    }
}
