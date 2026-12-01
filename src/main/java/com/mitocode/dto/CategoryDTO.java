package com.mitocode.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import jakarta.validation.constraints.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class CategoryDTO {

    private Integer idCategory;

    @NotNull
    @Size(min = 3, max = 50, message = "{name.size}")
    private String nameCategory;

    @NotNull
    @Size(min = 15, max = 150, message = "{description.size}")
    private String descriptionCategory;

    @NotNull
    private Boolean enabledCategory;
}
