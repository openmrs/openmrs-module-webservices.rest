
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

import com.thoughtworks.xstream.annotations.XStreamAlias;
import com.thoughtworks.xstream.annotations.XStreamConverter;

import org.openmrs.module.webservices.rest.util.RestErrorResponseConverter;

/**
 * Wraps REST error details in the standard error response structure.
 */
@XStreamAlias("object")
@XStreamConverter(RestErrorResponseConverter.class)
public class RestErrorResponse {

    private final RestError error;

    public RestErrorResponse(RestError error) {
        this.error = error;
    }

    public RestError getError() {
        return error;
    }
}
