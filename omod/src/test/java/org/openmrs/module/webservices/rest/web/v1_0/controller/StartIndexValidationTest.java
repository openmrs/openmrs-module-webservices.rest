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

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.hamcrest.Matchers;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.openmrs.web.test.jupiter.BaseModuleWebContextSensitiveTest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

/**
 * Checks the HTTP response for the startIndex parameter. MockMvc is used so that the controller's
 * exception handlers are applied.
 */
public class StartIndexValidationTest extends BaseModuleWebContextSensitiveTest {
	
	private static final String URI = "/rest/v1/encountertype";
	
	@Autowired
	private MainResourceController controller;
	
	private MockMvc mockMvc;
	
	@BeforeEach
	public void setUpMockMvc() {
		mockMvc = MockMvcBuilders.standaloneSetup(controller).build();
	}
	
	@Test
	public void shouldReturnBadRequestForANegativeStartIndex() throws Exception {
		mockMvc.perform(get(URI).param("startIndex", "-1").param("limit", "10").accept(MediaType.APPLICATION_JSON))
		        .andExpect(status().isBadRequest())
		        .andExpect(content().string(Matchers.containsString("startIndex must not be negative")));
	}
	
	@Test
	public void shouldDefaultToZeroWhenStartIndexIsOmitted() throws Exception {
		mockMvc.perform(get(URI).accept(MediaType.APPLICATION_JSON)).andExpect(status().isOk());
	}
	
	@Test
	public void shouldAcceptAStartIndexOfZero() throws Exception {
		mockMvc.perform(get(URI).param("startIndex", "0").accept(MediaType.APPLICATION_JSON)).andExpect(status().isOk());
	}
	
	@Test
	public void shouldAcceptAPositiveStartIndex() throws Exception {
		mockMvc.perform(get(URI).param("startIndex", "1").accept(MediaType.APPLICATION_JSON)).andExpect(status().isOk());
	}
}
