package com.dogood.ngo.resources;

import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.security.Principal;
import java.time.Instant;
import java.util.List;

@RestController
@RequestMapping("/api/ngos/{ngoId}/requests")
public class ResourceController {
    private final ResourceService requests;

    public ResourceController(ResourceService requests) {
        this.requests = requests;
    }

    public enum Urgency { LOW, NORMAL, HIGH }

    public record Need(@NotBlank @Size(max = 120) String item, @NotBlank @Size(max = 30) String unit,
                       @NotNull Urgency urgency, @Positive int quantity, @NotNull @Future Instant expiresAt) {}
    public record Reservation(@Positive int quantity) {}
    public record Receipt(@NotNull @PositiveOrZero Integer actualQuantity) {}

    @GetMapping
    public List<ResourceService.Request> openRequests(@PathVariable long ngoId) {
        return requests.openRequests(ngoId);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @SecurityRequirement(name = "bearerAuth")
    public ResourceService.Request create(@PathVariable long ngoId, @Valid @RequestBody Need need, Principal principal) {
        return requests.create(ngoId, Long.parseLong(principal.getName()), need);
    }

    @PutMapping("/{requestId}/close")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @SecurityRequirement(name = "bearerAuth")
    public void close(@PathVariable long ngoId, @PathVariable long requestId, Principal principal) {
        requests.close(ngoId, requestId, Long.parseLong(principal.getName()));
    }

    @PutMapping("/{requestId}/reservations/{allocationId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @SecurityRequirement(name = "bearerAuth")
    public void accept(@PathVariable long ngoId, @PathVariable long requestId, @PathVariable @Positive long allocationId,
                       @Valid @RequestBody Reservation reservation, Principal principal) {
        requests.accept(ngoId, requestId, Long.parseLong(principal.getName()), allocationId, reservation.quantity());
    }

    @PutMapping("/{requestId}/reservations/{allocationId}/receipt")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @SecurityRequirement(name = "bearerAuth")
    public void receive(@PathVariable long ngoId, @PathVariable long requestId, @PathVariable @Positive long allocationId,
                        @Valid @RequestBody Receipt receipt, Principal principal) {
        requests.receive(ngoId, requestId, Long.parseLong(principal.getName()), allocationId, receipt.actualQuantity());
    }
}
