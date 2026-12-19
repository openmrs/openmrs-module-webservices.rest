
/**
 * This Source Code Form is subject to the terms of the Mozilla Public License,
 * v. 2.0. If a copy of the MPL was not distributed with this file, You can
 * obtain one at http://mozilla.org/MPL/2.0/. OpenMRS is also distributed under
 * the terms of the Healthcare Disclaimer located at http://openmrs.org/license.
 *
 * Copyright (C) OpenMRS Inc. OpenMRS is a registered trademark and the OpenMRS
 * graphic logo is a trademark of OpenMRS Inc.
 */
package org.openmrs.module.webservices.rest.web.response;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Represents the details of an error returned by the REST API.
 */
public class RestError {

    private final String message;

    private final String code;

    private final String detail;

    private final String rawMessage;

    private final String translatedMessage;

    private final List<ValidationError> globalErrors;

    private final Map<String, List<ValidationError>> fieldErrors;

    public RestError(String message, String code, String detail,
            String rawMessage, String translatedMessage) {
       this(message, code, detail, rawMessage, translatedMessage,
               new ArrayList<>(), new LinkedHashMap<>());
    }

    public RestError(String message, String code, String detail, String rawMessage,
            String translatedMessage, List<ValidationError> globalErrors,
            Map<String, List<ValidationError>> fieldErrors) {
        this.message = message;
        this.code = code;
        this.detail = detail;
        this.rawMessage = rawMessage;
        this.translatedMessage = translatedMessage;
        this.globalErrors = globalErrors;
        this.fieldErrors = fieldErrors;
    }

    public String getMessage() {
        return message;
    }

    public String getCode() {
        return code;
    }

    public String getDetail() {
        return detail;
    }

    public String getRawMessage() {
        return rawMessage;
    }

    public String getTranslatedMessage() {
        return translatedMessage;
    }

    public List<ValidationError> getGlobalErrors() {
        return globalErrors;
    }

    public Map<String, List<ValidationError>> getFieldErrors() {
        return fieldErrors;
    }
}
