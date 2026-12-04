package com.mitocode.dto;

import tools.jackson.core.JsonParser;
import tools.jackson.databind.DeserializationContext;
import tools.jackson.databind.ValueDeserializer;

/**
 * Quita los espacios alrededor de un String al leer el JSON, antes de la validacion (@Email, @Size...).
 * Se aplica por campo con @JsonDeserialize: funciona tanto si Jackson usa el setter como el constructor.
 * Un null en el JSON sigue siendo null (Jackson no llama al deserializador para null).
 */
public class TrimmedStringDeserializer extends ValueDeserializer<String> {

    @Override
    public String deserialize(JsonParser p, DeserializationContext ctxt) {
        String value = ctxt.readValue(p, String.class);
        return value == null ? null : value.trim();
    }
}
