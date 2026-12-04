package com.mitocode.dto;

import com.mitocode.config.MessageConfig;
import jakarta.validation.ConstraintViolation;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.springframework.validation.beanvalidation.LocalValidatorFactoryBean;
import tools.jackson.databind.json.JsonMapper;

import static org.assertj.core.api.Assertions.assertThat;

class CategoryDTOValidationTest {

    private static LocalValidatorFactoryBean validator;

    @BeforeAll
    static void setUp() {
        validator = new MessageConfig().getValidator();
        validator.afterPropertiesSet();
    }

    @AfterAll
    static void tearDown() {
        validator.close();
    }

    // Pasa por Jackson, como una peticion real: el recorte lo hace TrimmedStringDeserializer
    private static CategoryDTO dto(String name, String description) {
        String json = """
                {"nameCategory":"%s","descriptionCategory":"%s","enabledCategory":true}
                """.formatted(name, description);
        return JsonMapper.builder().build().readValue(json, CategoryDTO.class);
    }

    @Test
    void nameAndDescriptionAreTrimmed() {
        CategoryDTO dto = dto("  Novela ", " Novelas de todo tipo y autor  ");

        assertThat(dto.getNameCategory()).isEqualTo("Novela");
        assertThat(dto.getDescriptionCategory()).isEqualTo("Novelas de todo tipo y autor");
        assertThat(validator.validate(dto)).isEmpty();
    }

    @Test
    void minimumSizeIsCheckedOnTheTrimmedValue() {
        CategoryDTO dto = dto("   ab   ", "    corta          ");

        assertThat(validator.validate(dto)).extracting(ConstraintViolation::getMessage)
                .containsExactlyInAnyOrder("El nombre debe tener entre 3 y 50 caracteres",
                        "La descripción debe tener entre 15 y 150 caracteres");
    }
}
