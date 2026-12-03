package feveid.recruitment.dto;

import jakarta.validation.constraints.NotNull;

public record RoundOpenRequest(
        @NotNull
        Boolean open
) {
}
