package net.fz.creditservice.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import net.fz.creditservice.entities.CreditStatus;

public record DecisionRequest(
        @NotNull(message = "La decision est obligatoire (ACCEPTED ou REFUSED) . ")
        CreditStatus decision,

        @NotBlank(message = "Le motif est obligatoire")
        @Size(max = 500, message = "Le motif ne doit pas depasser 500 caracteres . ")
        String reason) {
}
