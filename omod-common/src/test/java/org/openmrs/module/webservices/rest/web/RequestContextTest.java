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

import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.is;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;
import org.openmrs.api.APIException;
import org.openmrs.web.test.jupiter.BaseModuleWebContextSensitiveTest;
import org.openmrs.module.webservices.rest.web.response.IllegalRequestException;
import org.springframework.mock.web.MockHttpServletRequest;

public class RequestContextTest extends BaseModuleWebContextSensitiveTest {
	
	/**
	 * @see RequestContext#setLimit(Integer)
	 * @verifies not accept a value less than one
	 */
	@Test
	public void setLimit_shouldNotAcceptAValueLessThanOne() throws Exception {
		assertThrows(APIException.class, () -> {
			new RequestContext().setLimit(0);
		});
	}
	
	/**
	 * @see RequestContext#setLimit(Integer)
	 * @verifies not accept a null value
	 */
	@Test
	public void setLimit_shouldNotAcceptANullValue() throws Exception {
		assertThrows(APIException.class, () -> {
			new RequestContext().setLimit(null);
		});
	}
	
	/**
	 * @see RequestContext#getParameter(String)
	 * @verifies return null if request is null
	 */
	@Test
	public void getParameter_shouldReturnNullIfRequestIsNull() throws Exception {
		
		RequestContext requestContext = new RequestContext();
		
		assertNull(requestContext.getParameter("UNKOWN"));
	}
	
	/**
	 * @see RequestContext#getParameter(String)
	 * @verifies return null if the wanted request parameter is not present in the request
	 */
	@Test
	public void getParameter_shouldReturnNullIfTheWantedRequestParameterIsNotPresentInTheRequest() throws Exception {
		
		RequestContext requestContext = new RequestContext();
		MockHttpServletRequest request = new MockHttpServletRequest();
		requestContext.setRequest(request);
		
		assertNull(requestContext.getParameter("UNKOWN"));
	}
	
	/**
	 * @see RequestContext#getParameter(String)
	 * @verifies return the request parameter of given name if present in the request
	 */
	@Test
	public void getParameter_shouldReturnTheRequestParameterOfGivenNameIfPresentInTheRequest() throws Exception {
		
		RequestContext requestContext = new RequestContext();
		MockHttpServletRequest request = new MockHttpServletRequest();
		request.addParameter("includeAll", "true");
		requestContext.setRequest(request);
		
		assertThat(requestContext.getParameter("includeAll"), is("true"));
	}

	@Test
	public void setStartIndex_shouldNotAcceptANegativeValue() {
		RequestContext requestContext = new RequestContext();
		
		assertThrows(IllegalRequestException.class, () -> requestContext.setStartIndex(-1));
		assertThrows(IllegalRequestException.class, () -> requestContext.setStartIndex(Integer.MIN_VALUE));
		assertEquals(0, requestContext.getStartIndex());
	}
	
	@Test
	public void setStartIndex_shouldAcceptZeroAndPositiveValues() {
		RequestContext requestContext = new RequestContext();
		
		requestContext.setStartIndex(10);
		assertEquals(10, requestContext.getStartIndex());
		
		requestContext.setStartIndex(0);
		assertEquals(0, requestContext.getStartIndex());
	}
	
	@Test
	public void getStartIndex_shouldDefaultToZero() {
		assertEquals(0, new RequestContext().getStartIndex());
	}
}
