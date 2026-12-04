package com.mitocode.dto;

import com.mitocode.config.MessageConfig;
import jakarta.validation.ConstraintViolation;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.validation.beanvalidation.LocalValidatorFactoryBean;
import tools.jackson.databind.json.JsonMapper;

import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

class ClientDTOValidationTest {

    private static LocalValidatorFactoryBean validator;

    @BeforeAll
    static void setUp() {
        // Mismo validador que la app: resuelve los mensajes desde messages.properties
        validator = new MessageConfig().getValidator();
        validator.afterPropertiesSet();
    }

    @AfterAll
    static void tearDown() {
        validator.close();
    }

    private static ClientDTO valid() {
        return new ClientDTO(null, "Ana", "Perez", "12345678", "ana@mail.com");
    }

    @Test
    void validClientHasNoViolations() {
        assertThat(validator.validate(valid())).isEmpty();
    }

    @ParameterizedTest
    @ValueSource(strings = {"1234567", "123456789", "1234567A", "12345678 ", " 12345678", "abcdefgh"})
    void dniMustBeExactlyEightDigits(String dni) {
        ClientDTO dto = valid();
        dto.setDni(dni);

        Set<ConstraintViolation<ClientDTO>> violations = validator.validate(dto);

        assertThat(violations).extracting(ConstraintViolation::getMessage)
                .containsExactly("El DNI debe tener exactamente 8 dígitos numéricos");
    }

    @Test
    void emailIsTrimmedWhenReadFromJsonBeforeValidation() {
        // Pasa por Jackson, como una peticion real: el recorte lo hace TrimmedStringDeserializer
        String json = """
                {"firstName":"Ana","lastName":"Perez","dni":"12345678","email":"  ana@mail.com "}
                """;
        ClientDTO dto = JsonMapper.builder().build().readValue(json, ClientDTO.class);

        assertThat(dto.getEmail()).isEqualTo("ana@mail.com");
        assertThat(validator.validate(dto)).isEmpty();
    }

    @Test
    void requiredFieldsUseMessageKeys() {
        Set<ConstraintViolation<ClientDTO>> violations = validator.validate(new ClientDTO());

        assertThat(violations).extracting(ConstraintViolation::getMessage)
                .contains("El nombre es obligatorio", "El apellido es obligatorio",
                        "El DNI es obligatorio", "El email es obligatorio");
    }

    @Test
    void invalidEmailIsRejected() {
        ClientDTO dto = valid();
        dto.setEmail("no-es-un-email");

        assertThat(validator.validate(dto)).extracting(ConstraintViolation::getMessage)
                .containsExactly("El email no tiene un formato válido");
    }
}
