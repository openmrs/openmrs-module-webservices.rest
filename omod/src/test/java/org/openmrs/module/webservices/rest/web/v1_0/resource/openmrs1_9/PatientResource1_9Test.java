/**
 * This Source Code Form is subject to the terms of the Mozilla Public License,
 * v. 2.0. If a copy of the MPL was not distributed with this file, You can
 * obtain one at http://mozilla.org/MPL/2.0/. OpenMRS is also distributed under
 * the terms of the Healthcare Disclaimer located at http://openmrs.org/license.
 *
 * Copyright (C) OpenMRS Inc. OpenMRS is a registered trademark and the OpenMRS
 * graphic logo is a trademark of OpenMRS Inc.
 */
package org.openmrs.module.webservices.rest.web.v1_0.resource.openmrs1_9;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.openmrs.Patient;
import org.openmrs.api.PatientService;
import org.openmrs.api.context.Context;
import org.openmrs.module.webservices.rest.web.RequestContext;
import org.openmrs.module.webservices.rest.web.RestTestConstants1_11;
import org.openmrs.module.webservices.rest.web.RestTestConstants1_8;
import org.openmrs.module.webservices.rest.web.resource.impl.AlreadyPaged;
import org.openmrs.module.webservices.rest.web.resource.impl.BaseDelegatingResourceTest;
import org.openmrs.util.OpenmrsConstants;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.web.util.UriComponentsBuilder;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class PatientResource1_9Test extends BaseDelegatingResourceTest<PatientResource1_9, Patient> {
	
	@Override
	public Patient newObject() {
		return Context.getService(PatientService.class).getPatientByUuid(getUuidProperty());
	}
	
	@Override
	public void validateDefaultRepresentation() throws Exception {
		super.validateDefaultRepresentation();
		assertPropPresent("identifiers");
		assertPropPresent("person");
		assertPropEquals("voided", getObject().getVoided());
	}
	
	@Override
	public void validateFullRepresentation() throws Exception {
		super.validateFullRepresentation();
		assertPropPresent("identifiers");
		assertPropPresent("person");
		assertPropEquals("voided", getObject().getVoided());
		assertPropPresent("auditInfo");
	}
	
	@Override
	public String getDisplayProperty() {
		return "101-6 - Horatio Test Hornblower";
	}
	
	@Override
	public String getUuidProperty() {
		return RestTestConstants1_8.PATIENT_UUID;
	}
	
	@Test
	public void doSearch_shouldReturnSuccessivePagesAtTheConfiguredMaximum() throws Exception {
		executeDataSet(RestTestConstants1_11.LIVING_PATIENT_SEARCH_DATASET);
		updateSearchIndex();
		List<String> expected = Context.getPatientService().getPatients("Moz").stream().map(Patient::getUuid).toList();
		assertEquals(4, expected.size());
		Context.getAdministrationService().setGlobalProperty(OpenmrsConstants.GLOBAL_PROPERTY_PERSON_SEARCH_MAX_RESULTS, "2");

		RequestContext context = searchContext();
		TestablePatientResource resource = new TestablePatientResource();
		AlreadyPaged<Patient> first = resource.doSearch(context);
		assertEquals(expected.subList(0, 2), first.getPageOfResults().stream().map(Patient::getUuid).toList());
		assertTrue(first.hasMoreResults());

		String nextStart = UriComponentsBuilder.fromUriString(context.getNextLink().getUri()).build().getQueryParams()
		        .getFirst("startIndex");
		assertEquals("2", nextStart);
		context.setStartIndex(Integer.parseInt(nextStart));
		AlreadyPaged<Patient> second = resource.doSearch(context);
		assertEquals(expected.subList(2, 4), second.getPageOfResults().stream().map(Patient::getUuid).toList());
		assertFalse(second.hasMoreResults());
	}

	@Test
	public void doSearch_shouldReturnNoMatchesForNonPositiveLimits() {
		for (String configuredMax : List.of("0", "-1")) {
			Context.getAdministrationService().setGlobalProperty(OpenmrsConstants.GLOBAL_PROPERTY_PERSON_SEARCH_MAX_RESULTS,
			    configuredMax);
			AlreadyPaged<Patient> page = new TestablePatientResource().doSearch(searchContext());
			assertTrue(page.getPageOfResults().isEmpty());
			assertFalse(page.hasMoreResults());
		}
	}

	private RequestContext searchContext() {
		MockHttpServletRequest request = new MockHttpServletRequest();
		request.setRequestURI("/ws/rest/v1/patient");
		request.setParameter("q", "Moz");
		request.setParameter("limit", "40");

		RequestContext context = new RequestContext();
		context.setRequest(request);
		context.setStartIndex(0);
		context.setLimit(40);

		return context;
	}

	private static class TestablePatientResource extends PatientResource1_9 {

		@Override
		public AlreadyPaged<Patient> doSearch(RequestContext context) {
			return super.doSearch(context);
		}
	}
}
