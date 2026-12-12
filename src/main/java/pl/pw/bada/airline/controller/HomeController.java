package pl.pw.bada.airline.controller;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;


@Controller
public class HomeController {

    @GetMapping("/")
    public String home() {
        return "index";
    }

    @GetMapping("/login")
    public String login() {
        return "login";
    }

    @GetMapping("dashboard")
    public String dashboard(Authentication auth) {
        boolean isAdmin = auth.getAuthorities().stream().
                anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));
        return isAdmin ? "redirect:/admin/panel" : "redirect:/pax/panel";
    }

    @GetMapping("/admin/panel")
    public String adminPanel(){
        return "admin/panel";
    }

    @GetMapping("/pax/panel")
    public String paxPanel(){
        return "pax/panel";
    }

    @GetMapping("/error/403")
    public String accessDenied(){
        return "error/403";
    }
}
