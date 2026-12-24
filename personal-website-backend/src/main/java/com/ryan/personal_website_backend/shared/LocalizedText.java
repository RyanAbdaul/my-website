package com.ryan.personal_website_backend.shared;

import tools.jackson.core.JsonGenerator;
import tools.jackson.databind.SerializationContext;
import tools.jackson.databind.ser.std.StdSerializer;

/** Writes a text in the visitor's language. */
class LocalizedText extends StdSerializer<String> {

    LocalizedText() {
        super(String.class);
    }

    @Override
    public void serialize(String text, JsonGenerator json, SerializationContext context) {
        json.writeString(Translations.forVisitor(text));
    }
}
