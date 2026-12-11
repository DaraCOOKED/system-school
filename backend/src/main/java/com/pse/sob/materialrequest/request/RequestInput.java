package com.pse.sob.materialrequest.request;

import java.util.List;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record RequestInput(
        @NotBlank @Size(max = 100) String position,
        @NotBlank @Size(max = 100) String department,
        @Size(max = 100) String otherDepartment,
        String otherRemarks,
        @NotEmpty @Size(max = 20) List<@NotNull @Valid Item> items) {
    public record Item(@NotNull Long materialId, @NotNull Integer quantity) {}
}
