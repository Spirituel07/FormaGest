package com.formagest.formagest.backend.controller;

import com.formagest.formagest.backend.dto.request.LoginRequest;
import com.formagest.formagest.backend.exception.ForbiddenException;
import com.formagest.formagest.backend.service.AuthService;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;

    // GET /auth/login → affiche le formulaire
    @GetMapping("/login")
    public String showLogin(Model model) {
        model.addAttribute("loginRequest", new LoginRequest());
        return "auth/login";
    }

    // POST /auth/login → traite la soumission du formulaire Thymeleaf
    @PostMapping("/login")
    public String processLogin(
            @Valid @ModelAttribute("loginRequest") LoginRequest request,
            BindingResult result,
            HttpServletResponse response,
            Model model) {

        if (result.hasErrors()) {
            return "auth/login";
        }
        try {
            var auth = authService.login(request, response);
            return auth.role() == com.formagest.formagest.backend.model.enums.Role.APPRENANT
                    ? "redirect:/apprenant" : "redirect:/dashboard";
        } catch (ForbiddenException e) {
            model.addAttribute("errorMessage", e.getMessage());
            return "auth/login";
        } catch (Exception e) {
            model.addAttribute("errorMessage", "Email ou mot de passe incorrect.");
            return "auth/login";
        }
    }

    // GET /auth/logout → déconnexion
    @GetMapping("/logout")
    public String logout(HttpServletResponse response, RedirectAttributes attrs) {
        authService.logout(response);
        attrs.addFlashAttribute("logoutSuccess", true);
        return "redirect:/auth/login";
    }
}
