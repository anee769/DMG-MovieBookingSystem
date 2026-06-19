package com.dmg.moviebooking.show;

import com.dmg.moviebooking.show.dto.ShowDtos.ShowRequest;
import com.dmg.moviebooking.show.dto.ShowDtos.ShowResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin/shows")
@Tag(name = "Admin: Shows")
public class ShowAdminController {

    private final ShowService showService;

    public ShowAdminController(ShowService showService) {
        this.showService = showService;
    }

    @PostMapping
    public ResponseEntity<ShowResponse> createShow(@Valid @RequestBody ShowRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED).body(showService.createShow(req));
    }
}
