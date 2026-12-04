package com.mitocode.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import tools.jackson.databind.annotation.JsonDeserialize;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class ClientDTO {

    private Integer idClient;

    @NotBlank(message = "{client.firstName.required}")
    @Size(max = 70, message = "{client.firstName.size}")
    private String firstName;

    @NotBlank(message = "{client.lastName.required}")
    @Size(max = 70, message = "{client.lastName.size}")
    private String lastName;

    @NotBlank(message = "{client.dni.required}")
    @Pattern(regexp = "\\d{8}", message = "{client.dni.format}")
    private String dni;

    // Recortado al leer el JSON: @Email y @Size validan ya el valor sin espacios alrededor
    @JsonDeserialize(using = TrimmedStringDeserializer.class)
    @NotBlank(message = "{client.email.required}")
    @Email(message = "{client.email.format}")
    @Size(max = 100, message = "{client.email.size}")
    private String email;
}
