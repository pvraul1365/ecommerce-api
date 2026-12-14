package net.javaguides.ecommerce.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CategoryRequest {

    @NotBlank
    @Size(max = 100)
    private String name;

    /** Optional: generated from the name when blank. */
    @Size(max = 100)
    @Pattern(regexp = "^$|^[a-z0-9]+(-[a-z0-9]+)*$", message = "must be lowercase words separated by hyphens")
    private String slug;

    private String description;
}
