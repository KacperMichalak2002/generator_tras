package com.wsyska.kmichalak.routegenerator.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record RenameRouteRequest(@NotBlank @Size(max = 120) String name) {
}
