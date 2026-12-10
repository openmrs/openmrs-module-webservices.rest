
/**
 * This Source Code Form is subject to the terms of the Mozilla Public License,
 * v. 2.0. If a copy of the MPL was not distributed with this file, You can
 * obtain one at http://mozilla.org/MPL/2.0/. OpenMRS is also distributed under
 * the terms of the Healthcare Disclaimer located at http://openmrs.org/license.
 *
 * Copyright (C) OpenMRS Inc. OpenMRS is a registered trademark and the OpenMRS
 * graphic logo is a trademark of OpenMRS Inc.
 */
package org.openmrs.module.webservices.rest.util;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import org.openmrs.module.webservices.rest.SimpleObject;
import org.openmrs.module.webservices.rest.web.response.RestError;
import org.openmrs.module.webservices.rest.web.response.RestErrorResponse;
import org.openmrs.module.webservices.rest.web.response.ValidationError;

import com.thoughtworks.xstream.converters.MarshallingContext;
import com.thoughtworks.xstream.io.HierarchicalStreamWriter;
import com.thoughtworks.xstream.mapper.Mapper;

/**
 * Serializes typed REST error responses using the existing XML representation.
 */
public class RestErrorResponseConverter extends SimpleObjectConverter {

    public RestErrorResponseConverter(Mapper mapper) {
        super(mapper);
    }

    @Override
    public boolean canConvert(Class clazz) {
        return RestErrorResponse.class.isAssignableFrom(clazz);
    }

    @Override
    public void marshal(Object value, HierarchicalStreamWriter writer,
            MarshallingContext context) {

        RestErrorResponse response = (RestErrorResponse) value;
        RestError error = response.getError();

        SimpleObject errorObject = new SimpleObject();

        errorObject.put("message", error.getMessage());
        errorObject.put("code", error.getCode());
        errorObject.put("detail", error.getDetail());
        errorObject.put("rawMessage", error.getRawMessage());
        errorObject.put("translatedMessage", error.getTranslatedMessage());

        List<SimpleObject> globalErrors = new ArrayList<>();

        for (ValidationError globalError : error.getGlobalErrors()) {
            globalErrors.add(toSimpleObject(globalError));
        }

        SimpleObject fieldErrors = new SimpleObject();

        for (Map.Entry<String, List<ValidationError>> entry :
                error.getFieldErrors().entrySet()) {

            List<SimpleObject> errors = new ArrayList<>();

            for (ValidationError fieldError : entry.getValue()) {
                errors.add(toSimpleObject(fieldError));
            }

            fieldErrors.put(entry.getKey(), errors);
        }

        errorObject.put("globalErrors", globalErrors);
        errorObject.put("fieldErrors", fieldErrors);

        SimpleObject result = new SimpleObject();
        result.put("error", errorObject);

        new SimpleObjectConverter(mapper()).marshal(result, writer, context);
    }

    private SimpleObject toSimpleObject(ValidationError error) {
        SimpleObject result = new SimpleObject();
        result.put("code", error.getCode());
        result.put("message", error.getMessage());
        return result;
    }
}
