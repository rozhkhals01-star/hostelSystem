package com.rbma.hostel.view;

import static com.rbma.hostel.web.Html.esc;

import com.rbma.hostel.web.Request;
import java.util.HashMap;
import java.util.Map;

/**
 * The values typed into a form plus an error, so that a form can be shown again
 * with the user's input and the wrong field highlighted (US-02 AC2, US-11 AC2).
 */
public class FormState {

    private final Map<String, String> values = new HashMap<>();
    private String error;
    private String errorField;

    public static FormState empty() {
        return new FormState();
    }

    /** Copies the given fields from the submitted form. */
    public static FormState from(Request req, String... fields) {
        FormState state = new FormState();
        for (String field : fields) {
            state.values.put(field, req.param(field));
        }
        return state;
    }

    public FormState set(String field, String value) {
        values.put(field, value);
        return this;
    }

    public FormState withError(String field, String message) {
        this.errorField = field;
        this.error = message;
        return this;
    }

    /** Escaped value, ready to put in value="...". */
    public String value(String field) {
        return esc(values.getOrDefault(field, ""));
    }

    public String raw(String field) {
        return values.getOrDefault(field, "");
    }

    /** Adds the "invalid" CSS class to the field that has the error. */
    public String cls(String field) {
        return field.equals(errorField) ? " class=\"invalid\"" : "";
    }

    public String getError() {
        return error;
    }
}
