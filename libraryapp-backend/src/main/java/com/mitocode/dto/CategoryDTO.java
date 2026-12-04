package com.mitocode.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import tools.jackson.databind.annotation.JsonDeserialize;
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

    // Nombre y descripcion tienen longitud minima: se recortan al leer el JSON, antes de validar,
    // para que "  ab  " no pase @Size(min = 3) y se guarde como "ab"
    @JsonDeserialize(using = TrimmedStringDeserializer.class)
    @NotNull
    @Size(min = 3, max = 50, message = "{name.size}")
    private String nameCategory;

    @JsonDeserialize(using = TrimmedStringDeserializer.class)
    @NotNull
    @Size(min = 15, max = 150, message = "{description.size}")
    private String descriptionCategory;

    @NotNull
    private Boolean enabledCategory;
}
