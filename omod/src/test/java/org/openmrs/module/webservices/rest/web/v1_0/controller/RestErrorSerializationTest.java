
/**
 * This Source Code Form is subject to the terms of the Mozilla Public License,
 * v. 2.0. If a copy of the MPL was not distributed with this file, You can
 * obtain one at http://mozilla.org/MPL/2.0/. OpenMRS is also distributed under
 * the terms of the Healthcare Disclaimer located at http://openmrs.org/license.
 *
 * Copyright (C) OpenMRS Inc. OpenMRS is a registered trademark and the OpenMRS
 * graphic logo is a trademark of OpenMRS Inc.
 */
package org.openmrs.module.webservices.rest.web.v1_0.controller;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import java.io.StringWriter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.xml.transform.stream.StreamResult;

import org.codehaus.jackson.JsonNode;
import org.codehaus.jackson.map.ObjectMapper;
import org.junit.Test;
import org.openmrs.Person;
import org.openmrs.api.ValidationException;
import org.openmrs.module.webservices.rest.web.DynamicBeanConfiguration;
import org.openmrs.module.webservices.rest.web.response.ConversionException;
import org.openmrs.module.webservices.rest.web.response.RestError;
import org.openmrs.module.webservices.rest.web.response.RestErrorResponse;
import org.openmrs.module.webservices.rest.web.response.ValidationError;
import org.springframework.beans.factory.InitializingBean;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.MediaType;
import org.springframework.http.converter.HttpMessageConverter;
import org.springframework.mock.http.MockHttpOutputMessage;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.oxm.xstream.XStreamMarshaller;
import org.springframework.validation.BindException;
import org.springframework.validation.Errors;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.ModelAndView;
import org.springframework.web.servlet.handler.AbstractHandlerExceptionResolver;

public class RestErrorSerializationTest extends RestControllerTestUtils {

    @Autowired
    @Qualifier("xStreamMarshaller")
    private XStreamMarshaller marshaller;

    @Test
    public void shouldSerializeNormalErrorUsingConfiguredJsonConverter() throws Exception {

        RestError error = new RestError(
                "Example error",
                "example.code",
                "",
                "Raw message",
                "Translated message");

        JsonNode result = serialize(new RestErrorResponse(error));
        JsonNode errorNode = result.get("error");

        assertEquals("Example error", errorNode.get("message").asText());
        assertEquals("example.code", errorNode.get("code").asText());
        assertEquals("", errorNode.get("detail").asText());
        assertEquals("Raw message", errorNode.get("rawMessage").asText());
        assertEquals("Translated message", errorNode.get("translatedMessage").asText());

        assertTrue(errorNode.get("globalErrors").isArray());
        assertEquals(0, errorNode.get("globalErrors").size());

        assertTrue(errorNode.get("fieldErrors").isObject());
        assertEquals(0, errorNode.get("fieldErrors").size());
    }

    @Test
    public void shouldSerializeValidationErrorsUsingConfiguredJsonConverter() throws Exception {

        ValidationError globalError = new ValidationError(
                "global.code", "Global error");

        ValidationError fieldError = new ValidationError(
                "field.code", "Invalid birthdate");

        RestError error = new RestError(
                "Invalid submission",
                "webservices.rest.error.invalid.submission",
                "",
                "",
                "Invalid submission",
                Collections.singletonList(globalError),
                Collections.singletonMap(
                        "birthdate",
                        Collections.singletonList(fieldError)));

        JsonNode result = serialize(new RestErrorResponse(error));
        JsonNode errorNode = result.get("error");

        assertEquals("webservices.rest.error.invalid.submission",
                errorNode.get("code").asText());

        assertEquals("", errorNode.get("rawMessage").asText());

        JsonNode globalErrors = errorNode.get("globalErrors");

        assertEquals(1, globalErrors.size());
        assertEquals("global.code", globalErrors.get(0).get("code").asText());
        assertEquals("Global error", globalErrors.get(0).get("message").asText());

        JsonNode fieldErrors = errorNode.get("fieldErrors").get("birthdate");

        assertEquals(1, fieldErrors.size());
        assertEquals("field.code", fieldErrors.get(0).get("code").asText());
        assertEquals("Invalid birthdate", fieldErrors.get(0).get("message").asText());
    }

    @Test
    public void shouldSerializeNormalErrorUsingXmlMarshaller() throws Exception {

        RestError error = new RestError(
                "Example error",
                "example.code",
                "",
                "Raw message",
                "Translated message");

        StringWriter writer = new StringWriter();

        marshaller.marshal(
                new RestErrorResponse(error),
                new StreamResult(writer));

        String xml = writer.toString();

        assertEquals("Example error",
                evaluateXPath(xml, "/object/error/message"));

        assertEquals("example.code",
                evaluateXPath(xml, "/object/error/code"));
    }

    @Test
    public void shouldSerializeValidationErrorsUsingXmlMarshaller() throws Exception {

        ValidationError globalError =
                new ValidationError("global.code", "Global error");

        ValidationError fieldError =
                new ValidationError("field.code", "Invalid birthdate");

        RestError error = new RestError(
                "Invalid submission",
                "webservices.rest.error.invalid.submission",
                "",
                "",
                "Invalid submission",
                new ArrayList<>(Collections.singletonList(globalError)),
                new LinkedHashMap<>(Collections.singletonMap(
                        "birthdate",
                        new ArrayList<>(Collections.singletonList(fieldError)))));

        StringWriter writer = new StringWriter();

        marshaller.marshal(
                new RestErrorResponse(error),
                new StreamResult(writer));

        String xml = writer.toString();

        assertEquals("webservices.rest.error.invalid.submission",
                evaluateXPath(xml, "/object/error/code"));

        assertEquals("global.code",
                evaluateXPath(xml, "/object/error/globalErrors/object/code"));

        assertEquals("field.code",
                evaluateXPath(xml,
                        "/object/error/fieldErrors/birthdate/object/code"));
    }

    @Test
    public void shouldResolveConversionExceptionAsJsonResponse() throws Exception {

        MockHttpServletResponse response = resolveException(
                new ConversionException("Invalid conversion"));

        assertEquals(HttpServletResponse.SC_BAD_REQUEST,
                response.getStatus());

        JsonNode error = new ObjectMapper()
                .readTree(response.getContentAsString())
                .get("error");

        assertNotNull(error);
        assertEquals(7, error.size());

        assertEquals("[Invalid conversion]",
                error.get("message").asText());

        assertEquals("Invalid conversion",
                error.get("rawMessage").asText());
    }

    @Test
    public void shouldResolveValidationExceptionAsJsonResponse() throws Exception {

        Errors errors = new BindException(new Person(), "");

        errors.reject("global.error.message");
        errors.rejectValue("birthdate", "field.error.message");

        MockHttpServletResponse response = resolveException(
                new ValidationException("Internal validation message", errors));

        assertEquals(HttpServletResponse.SC_BAD_REQUEST,
                response.getStatus());

        JsonNode error = new ObjectMapper()
                .readTree(response.getContentAsString())
                .get("error");

        assertNotNull(error);
        assertEquals(7, error.size());

        assertEquals("webservices.rest.error.invalid.submission",
                error.get("code").asText());

        assertEquals("", error.get("rawMessage").asText());

        assertEquals("",
                error.get("detail").asText());

        assertEquals("global.error.message",
                error.get("globalErrors").get(0).get("code").asText());

        assertEquals("field.error.message",
                error.get("fieldErrors")
                        .get("birthdate").get(0).get("code").asText());

        assertTrue(!response.getContentAsString()
                .contains("Internal validation message"));
    }

    @SuppressWarnings("unchecked")
    private JsonNode serialize(RestErrorResponse response) throws Exception {

        HttpMessageConverter<Object> converter =
                (HttpMessageConverter<Object>) new DynamicBeanConfiguration()
                        .getMappingJacksonHttpMessageConverter();

        assertTrue(converter.canWrite(
                RestErrorResponse.class, MediaType.APPLICATION_JSON));

        MockHttpOutputMessage output = new MockHttpOutputMessage();

        converter.write(response, MediaType.APPLICATION_JSON, output);

        return new ObjectMapper().readTree(output.getBodyAsString());
    }

    private MockHttpServletResponse resolveException(Exception exception)
            throws Exception {

        AbstractHandlerExceptionResolver resolver =
                new DynamicBeanConfiguration().getHandlerExceptionResolver();

        if (resolver instanceof InitializingBean) {
            ((InitializingBean) resolver).afterPropertiesSet();
        }

        BaseRestController controller = new BaseRestController();

        HandlerMethod handler = new HandlerMethod(
                controller,
                BaseRestController.class.getMethod(
                        "handleException",
                        Exception.class,
                        HttpServletRequest.class,
                        HttpServletResponse.class));

        MockHttpServletRequest request = new MockHttpServletRequest();

        request.addHeader("Accept", MediaType.APPLICATION_JSON_VALUE);

        MockHttpServletResponse response = new MockHttpServletResponse();

        ModelAndView result = resolver.resolveException(
                request, response, handler, exception);

        assertNotNull(result);

        return response;
    }
}
