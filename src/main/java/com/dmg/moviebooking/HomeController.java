package com.dmg.moviebooking;

import io.swagger.v3.oas.annotations.Hidden;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

/**
 * Sends the root URL to the Swagger UI so that opening
 * {@code http://localhost:8080/} lands on the interactive API docs instead of a
 * blank 401/404. The API itself lives under {@code /api/**}.
 */
@Controller
@Hidden
public class HomeController {

    @GetMapping("/")
    public String home() {
        return "redirect:/swagger-ui.html";
    }
}
