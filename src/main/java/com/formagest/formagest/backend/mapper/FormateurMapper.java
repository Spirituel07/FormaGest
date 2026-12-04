package com.formagest.formagest.backend.mapper;

import com.formagest.formagest.backend.dto.response.FormateurResponse;
import com.formagest.formagest.backend.model.Formateur;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface FormateurMapper {

    /** nbFormations et prochaineSession sont renseignés ensuite par le service (FormateurResponse#withStats). */
    @Mapping(target = "userId",           source = "user.id")
    @Mapping(target = "firstName",        source = "user.firstName")
    @Mapping(target = "lastName",         source = "user.lastName")
    @Mapping(target = "email",            source = "user.email")
    @Mapping(target = "nbFormations",     ignore = true)
    @Mapping(target = "prochaineSession", ignore = true)
    FormateurResponse toResponse(Formateur formateur);
}
