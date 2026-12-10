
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

import org.codehaus.jackson.JsonNode;
import org.codehaus.jackson.map.ObjectMapper;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

public class RestErrorResponseTest {

    @Test
    public void shouldSerializeErrorResponse() throws Exception {
        RestError error = new RestError(
                "[exceptionmessage]",
                "org.example.TestClass:149",
                "",
                "exceptionmessage",
                "Translated message");

        RestErrorResponse response = new RestErrorResponse(error);

        ObjectMapper mapper = new ObjectMapper();

        String json = mapper.writeValueAsString(response);

        JsonNode root = mapper.readTree(json);
        JsonNode errorNode = root.get("error");

        assertNotNull(errorNode);

        assertEquals("[exceptionmessage]",
                errorNode.get("message").asText());

        assertEquals("org.example.TestClass:149",
                errorNode.get("code").asText());

        assertEquals("", errorNode.get("detail").asText());

        assertEquals("exceptionmessage",
                errorNode.get("rawMessage").asText());

        assertEquals("Translated message",
                errorNode.get("translatedMessage").asText());

        assertEquals(7, errorNode.size());

        assertEquals(0, errorNode.get("globalErrors").size());
        assertEquals(0, errorNode.get("fieldErrors").size());
    }
}
