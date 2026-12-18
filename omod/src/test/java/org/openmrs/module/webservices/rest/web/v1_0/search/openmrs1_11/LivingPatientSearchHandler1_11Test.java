/**
 * This Source Code Form is subject to the terms of the Mozilla Public License,
 * v. 2.0. If a copy of the MPL was not distributed with this file, You can
 * obtain one at http://mozilla.org/MPL/2.0/. OpenMRS is also distributed under
 * the terms of the Healthcare Disclaimer located at http://openmrs.org/license.
 *
 * Copyright (C) OpenMRS Inc. OpenMRS is a registered trademark and the OpenMRS
 * graphic logo is a trademark of OpenMRS Inc.
 */

package org.openmrs.module.webservices.rest.web.v1_0.search.openmrs1_11;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.junit.jupiter.api.Assertions;
import static org.junit.jupiter.api.Assertions.assertThrows;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.openmrs.Patient;
import org.openmrs.api.PatientService;
import org.openmrs.api.context.Context;
import org.openmrs.module.webservices.rest.SimpleObject;
import org.openmrs.module.webservices.rest.web.RequestContext;
import org.openmrs.module.webservices.rest.web.RestTestConstants1_11;
import org.openmrs.module.webservices.rest.web.response.ResourceDoesNotSupportOperationException;
import org.openmrs.module.webservices.rest.web.v1_0.controller.MainResourceControllerTest;
import org.openmrs.util.OpenmrsConstants;
import org.openmrs.util.PrivilegeConstants;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.util.UriComponentsBuilder;

public class LivingPatientSearchHandler1_11Test extends MainResourceControllerTest {
	
	private PatientService patientService;
	
	@BeforeEach
	public void init() throws Exception {
		patientService = Context.getPatientService();
		executeDataSet(RestTestConstants1_11.LIVING_PATIENT_SEARCH_DATASET);
		updateSearchIndex();
	}
	
	@Override
	public String getURI() {
		return "patient";
	}
	
	@Override
	public String getUuid() {
		return RestTestConstants1_11.PATIENT_UUID;
	}
	
	@Override
	public long getAllCount() {
		return patientService.getAllPatients().size();
	}
	
	@Test
	public void shouldNotReturnPatientsIfQParamValueIsEmpty() throws Exception {
		Assertions.assertEquals(8, getAllCount());
		MockHttpServletRequest req = request(RequestMethod.GET, getURI());
		req.addParameter("q", "");
		SimpleObject result = deserialize(handle(req));
		List<Object> patients = result.get("results");
		Assertions.assertEquals(0, patients.size());
	}
	
	@Test
	public void shouldNotReturnPatientsIfQParamIsNotSet() throws Exception {
		Assertions.assertEquals(8, getAllCount());
		MockHttpServletRequest req = request(RequestMethod.GET, getURI());
		req.addParameter("includeDead", "True");
		SimpleObject result = deserialize(handle(req));
		List<Object> patients = result.get("results");
		Assertions.assertEquals(0, patients.size());
	}
	
	@Test
	public void shouldReturnBothDeadAndLivingPatientsIfIncludeDeadIsSetToTrue() throws Exception {
		Patient patient = patientService.getPatientByUuid(getUuid());
		patient.setDead(true);
		patient.setCauseOfDeathNonCoded("unknown");
		patientService.savePatient(patient);
		Assertions.assertEquals(8, getAllCount());
		MockHttpServletRequest req = request(RequestMethod.GET, getURI());
		req.addParameter("q", "Moz");
		req.addParameter("includeDead", "True");
		SimpleObject result = deserialize(handle(req));
		List<Object> patients = result.get("results");
		Assertions.assertEquals(4, patients.size());
	}
	
	@Test
	public void shouldReturnOnlyLivingPatientsBydefaultIfIncludeDeadIsNotSet() throws Exception {
		patientService.getPatientByUuid(getUuid()).setDead(true);
		Assertions.assertEquals(8, getAllCount());
		MockHttpServletRequest req = request(RequestMethod.GET, getURI());
		req.addParameter("q", "Moz");
		SimpleObject result = deserialize(handle(req));
		List<Object> patients = result.get("results");
		Assertions.assertEquals(3, patients.size());
	}
	
	@Test
	public void shouldReturnOnlyLivingPatientsOnWrongIncludeDeadParamValue() throws Exception {
		patientService.getPatientByUuid(getUuid()).setDead(true);
		Assertions.assertEquals(8, getAllCount());
		MockHttpServletRequest req = request(RequestMethod.GET, getURI());
		req.addParameter("q", "Moz");
		req.addParameter("includeDead", "wrongx");
		SimpleObject result = deserialize(handle(req));
		List<Object> patients = result.get("results");
		Assertions.assertEquals(3, patients.size());
	}
	
	@Test
	public void shouldReturnOnlyLivingPatientsIfIncludeDeadParamIsSetToFalse() throws Exception {
		patientService.getPatientByUuid(getUuid()).setDead(true);
		Assertions.assertEquals(8, getAllCount());
		MockHttpServletRequest req = request(RequestMethod.GET, getURI());
		req.addParameter("q", "Moz");
		req.addParameter("includeDead", "False");
		SimpleObject result = deserialize(handle(req));
		List<Object> patients = result.get("results");
		Assertions.assertEquals(3, patients.size());
	}
	
	@Test
	public void shouldNotReturnPatientsIfNoPatientMatchesQParam() throws Exception {
		patientService.getPatientByUuid(getUuid()).setDead(true);
		Assertions.assertEquals(8, getAllCount());
		MockHttpServletRequest req = request(RequestMethod.GET, getURI());
		req.addParameter("q", "www");
		req.addParameter("includeDead", "True");
		SimpleObject result = deserialize(handle(req));
		List<Object> patients = result.get("results");
		Assertions.assertEquals(0, patients.size());
	}

	@Test
	public void shouldFollowNextLinkWithoutSkippingLivingPatients() throws Exception {
		List<Patient> matches = patientService.getPatients("Moz");
		Assertions.assertEquals(4, matches.size());
		matches.get(0).setDead(true);
		List<String> expected = matches.subList(1, 4).stream().map(Patient::getUuid).toList();
		Context.getAdministrationService().setGlobalProperty(OpenmrsConstants.GLOBAL_PROPERTY_PERSON_SEARCH_MAX_RESULTS, "2");

		SimpleObject first = search(false, false);
		Assertions.assertEquals(expected.subList(0, 2), patientUuids(first));
		String next = link(first, "next").orElseThrow();
		Assertions.assertEquals("2", UriComponentsBuilder.fromUriString(next).build().getQueryParams()
		        .getFirst("startIndex"));

		SimpleObject second = follow(next);
		Assertions.assertEquals(expected.subList(2, 3), patientUuids(second));
		Assertions.assertTrue(link(second, "next").isEmpty());
		Assertions.assertEquals(patientUuids(first), patientUuids(follow(link(second, "prev").orElseThrow())));
	}

	@Test
	public void shouldPageThroughAllPatientsWithoutRequestingTotalCount() throws Exception {
		List<Patient> matches = patientService.getPatients("Moz");
		Assertions.assertEquals(4, matches.size());
		matches.get(0).setDead(true);
		List<String> expected = matches.stream().map(Patient::getUuid).toList();
		Context.getAdministrationService().setGlobalProperty(OpenmrsConstants.GLOBAL_PROPERTY_PERSON_SEARCH_MAX_RESULTS, "2");

		SimpleObject first = search(true, false);
		Assertions.assertEquals(expected.subList(0, 2), patientUuids(first));
		SimpleObject second = follow(link(first, "next").orElseThrow());
		Assertions.assertEquals(expected.subList(2, 4), patientUuids(second));
		Assertions.assertFalse(first.containsKey("totalCount"));
		Assertions.assertFalse(second.containsKey("totalCount"));
		Assertions.assertTrue(link(second, "next").isEmpty());
	}

	@Test
	public void shouldReturnNoMatchesForNonPositiveLimits() throws Exception {
		Assertions.assertFalse(patientService.getPatients("Moz").isEmpty());
		for (String configuredMax : List.of("0", "-1")) {
			Context.getAdministrationService().setGlobalProperty(OpenmrsConstants.GLOBAL_PROPERTY_PERSON_SEARCH_MAX_RESULTS,
			    configuredMax);
			SimpleObject result = search(false, false);
			Assertions.assertTrue(patientUuids(result).isEmpty());
			Assertions.assertTrue(link(result, "next").isEmpty());
		}
	}

	@Test
	public void shouldCountFilteredMatchesAndKeepIncludeDeadInPaginationLinks() throws Exception {
		List<Patient> matches = patientService.getPatients("Moz");
		Assertions.assertEquals(4, matches.size());
		matches.get(0).setDead(true);
		Context.getAdministrationService().setGlobalProperty(OpenmrsConstants.GLOBAL_PROPERTY_PERSON_SEARCH_MAX_RESULTS, "2");

		SimpleObject living = search(false, true);
		Assertions.assertEquals(3, ((Number) living.get("totalCount")).intValue());

		SimpleObject first = search(true, true);
		SimpleObject second = follow(link(first, "next").orElseThrow());
		Assertions.assertEquals(matches.subList(0, 2).stream().map(Patient::getUuid).toList(), patientUuids(first));
		Assertions.assertEquals(matches.subList(2, 4).stream().map(Patient::getUuid).toList(), patientUuids(second));
		Assertions.assertEquals(4, ((Number) second.get("totalCount")).intValue());
		Assertions.assertTrue(link(second, "next").isEmpty());
	}

	@Test
	public void shouldStillRequireGetPatientsAndReleaseTheConfigurationPrivilege() {
		MockHttpServletRequest req = request(RequestMethod.GET, getURI());
		req.addParameter("q", "Moz");
		RequestContext context = new RequestContext();
		context.setRequest(req);
		Context.logout();

		assertThrows(AccessDeniedException.class, () -> new LivingPatientSearchHandler1_11().search(context));
		Assertions.assertFalse(Context.hasPrivilege(PrivilegeConstants.GET_GLOBAL_PROPERTIES));
	}

	private SimpleObject search(boolean includeDead, boolean totalCount) throws Exception {
		MockHttpServletRequest req = request(RequestMethod.GET, getURI());
		req.addParameter("q", "Moz");
		req.addParameter("limit", "40");
		if (includeDead) {
			req.addParameter("includeDead", "true");
		}
		if (totalCount) {
			req.addParameter("totalCount", "true");
		}
		return deserialize(handle(req));
	}

	private SimpleObject follow(String href) throws Exception {
		MockHttpServletRequest req = request(RequestMethod.GET, getURI());
		UriComponentsBuilder.fromUriString(href).build().getQueryParams()
		        .forEach((name, values) -> req.addParameter(name, values.toArray(new String[0])));
		return deserialize(handle(req));
	}

	private List<String> patientUuids(SimpleObject response) {
		List<Map<String, Object>> patients = response.get("results");
		return patients.stream().map(patient -> (String) patient.get("uuid")).toList();
	}

	private Optional<String> link(SimpleObject response, String rel) {
		List<Map<String, String>> links = response.get("links");
		return links == null ? Optional.empty() : links.stream().filter(link -> rel.equals(link.get("rel")))
		        .map(link -> link.get("uri")).findFirst();
	}
	
	@Override
	@Test
	public void shouldGetAll() throws Exception {
		assertThrows(ResourceDoesNotSupportOperationException.class, () -> {
			super.shouldGetAll();
		});
	}
}
