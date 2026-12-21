package com.dogood.ngo.verification;

import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.security.Principal;
import java.util.List;

@RestController
public class NgoController {
    private final NgoService service;

    public NgoController(NgoService service) {
        this.service = service;
    }

    @PostMapping("/api/ngos")
    @ResponseStatus(HttpStatus.CREATED)
    @SecurityRequirement(name = "bearerAuth")
    public Ngo.Application submit(@Valid @RequestBody NgoSubmission request, Principal principal) {
        return service.submit(request, Long.parseLong(principal.getName()));
    }

    @GetMapping("/api/admin/ngos")
    @SecurityRequirement(name = "bearerAuth")
    public List<Ngo.Application> applications(@RequestParam(defaultValue = "PENDING") VerificationStatus status) {
        return service.applications(status);
    }

    public record Review(@NotNull VerificationStatus status) {}

    @PatchMapping("/api/admin/ngos/{ngoId}/verification")
    @SecurityRequirement(name = "bearerAuth")
    public Ngo.Application review(@PathVariable long ngoId, @Valid @RequestBody Review review, Principal principal) {
        return service.review(ngoId, review.status(), Long.parseLong(principal.getName()));
    }

    @GetMapping("/api/ngos")
    public List<Ngo.Profile> directory() {
        return service.directory();
    }

    @GetMapping("/api/ngos/{ngoId}")
    public Ngo.Profile profile(@PathVariable long ngoId) {
        return service.verified(ngoId).profile();
    }
}
