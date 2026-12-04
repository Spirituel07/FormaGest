package com.formagest.formagest.backend.controller;

import com.formagest.formagest.backend.service.DashboardService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

@Controller
@RequiredArgsConstructor
@PreAuthorize("hasAnyRole('ADMIN','FORMATEUR')")
public class DashboardController {

    private final DashboardService dashboardService;

    @GetMapping("/")
    @PreAuthorize("isAuthenticated()")
    public String root(org.springframework.security.core.Authentication authentication) {
        boolean apprenant = authentication.getAuthorities().stream()
                .anyMatch(a -> "ROLE_APPRENANT".equals(a.getAuthority()));
        return apprenant ? "redirect:/apprenant" : "redirect:/dashboard";
    }

    @GetMapping("/dashboard")
    public String index(@RequestParam(required = false) Integer year, Model model) {
        model.addAttribute("dash", dashboardService.build(year));
        model.addAttribute("activePage", "dashboard");
        return "dashboard/index";
    }
}
