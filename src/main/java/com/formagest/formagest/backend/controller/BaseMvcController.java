package com.formagest.formagest.backend.controller;

import org.springframework.beans.propertyeditors.StringTrimmerEditor;
import org.springframework.web.bind.WebDataBinder;
import org.springframework.web.bind.annotation.InitBinder;

/**
 * Socle des contrôleurs MVC de gestion : les champs texte vides des formulaires deviennent null
 * (indispensable pour les mots de passe facultatifs à la modification) et sont débarrassés
 * de leurs espaces.
 */
public abstract class BaseMvcController {

    @InitBinder
    public void initBinder(WebDataBinder binder) {
        binder.registerCustomEditor(String.class, new StringTrimmerEditor(true));
    }
}
