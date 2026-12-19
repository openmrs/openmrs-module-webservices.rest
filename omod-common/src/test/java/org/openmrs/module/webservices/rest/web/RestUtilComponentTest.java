/**
 * This Source Code Form is subject to the terms of the Mozilla Public License,
 * v. 2.0. If a copy of the MPL was not distributed with this file, You can
 * obtain one at http://mozilla.org/MPL/2.0/. OpenMRS is also distributed under
 * the terms of the Healthcare Disclaimer located at http://openmrs.org/license.
 *
 * Copyright (C) OpenMRS Inc. OpenMRS is a registered trademark and the OpenMRS
 * graphic logo is a trademark of OpenMRS Inc.
 */
package org.openmrs.module.webservices.rest.web;

import java.util.List;

import org.junit.Assert;
import org.junit.Test;
import org.openmrs.Person;
import org.openmrs.module.webservices.rest.web.response.RestError;
import org.openmrs.module.webservices.rest.web.response.RestErrorResponse;
import org.openmrs.module.webservices.rest.web.response.ValidationError;
import org.openmrs.api.ValidationException;
import org.openmrs.web.test.BaseModuleWebContextSensitiveTest;
import org.springframework.validation.BindException;
import org.springframework.validation.Errors;

public class RestUtilComponentTest extends BaseModuleWebContextSensitiveTest {


    @Test
    public void wrapValidationErrorResponse_shouldCreateTypedResponseFromErrorsObject() {

        Errors ex = new BindException(new Person(), "");
        ex.rejectValue("birthdate", "field.error.message");
        ex.reject("global.error.message");

        RestErrorResponse result = RestUtil.wrapValidationErrorResponse(
                new ValidationException("some message", ex));

        RestError errors = result.getError();

        Assert.assertEquals("webservices.rest.error.invalid.submission",
                errors.getCode());

        List<ValidationError> globalErrors = errors.getGlobalErrors();

        Assert.assertEquals(1, globalErrors.size());
        Assert.assertEquals("global.error.message",
                globalErrors.get(0).getCode());

        List<ValidationError> birthdateFieldErrors =
                errors.getFieldErrors().get("birthdate");

        Assert.assertEquals("field.error.message",
                birthdateFieldErrors.get(0).getCode());
    }



    @Test
    public void wrapValidationErrorResponse_shouldIncludeGlobalAndFieldErrorObjectsEvenIfEmpty() {

        Errors ex = new BindException(new Person(), "");

        RestErrorResponse result = RestUtil.wrapValidationErrorResponse(
                new ValidationException("some message", ex));

        RestError errors = result.getError();

        Assert.assertEquals("webservices.rest.error.invalid.submission",
                errors.getCode());

        Assert.assertEquals(0, errors.getGlobalErrors().size());

        Assert.assertNotNull(errors.getFieldErrors());
        Assert.assertTrue(errors.getFieldErrors().isEmpty());
    }

}
