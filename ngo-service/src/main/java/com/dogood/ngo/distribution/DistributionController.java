package com.dogood.ngo.distribution;

import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.security.Principal;
import java.util.List;

@RestController
@RequestMapping("/api/ngos/{ngoId}/records")
public class DistributionController {
    private final DistributionService service;

    public DistributionController(DistributionService service) {
        this.service = service;
    }

    public record Report(@NotBlank @Size(max = 1000) String description,
                         @Positive Long requestId, @Positive Integer quantity,
                         @Pattern(regexp = "[A-Za-z0-9_-]{1,100}") String paymentId, @Positive Long amountPaise) {
        boolean isValid() {
            if (requestId != null) {
                return quantity != null && paymentId == null && amountPaise == null;
            }
            return quantity == null && paymentId != null && amountPaise != null;
        }
    }

    @GetMapping
    public List<DistributionService.Record> records(@PathVariable long ngoId) {
        return service.records(ngoId);
    }

    @PutMapping("/{referenceId}")
    @SecurityRequirement(name = "bearerAuth")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void record(@PathVariable long ngoId,
                       @PathVariable @Pattern(regexp = "[A-Za-z0-9_-]{1,80}") String referenceId,
                       @Valid @RequestBody Report report, Principal principal) {
        service.record(ngoId, Long.parseLong(principal.getName()), referenceId, report);
    }
}
