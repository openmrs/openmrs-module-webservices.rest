/**
 * This Source Code Form is subject to the terms of the Mozilla Public License,
 * v. 2.0. If a copy of the MPL was not distributed with this file, You can
 * obtain one at http://mozilla.org/MPL/2.0/. OpenMRS is also distributed under
 * the terms of the Healthcare Disclaimer located at http://openmrs.org/license.
 *
 * Copyright (C) OpenMRS Inc. OpenMRS is a registered trademark and the OpenMRS
 * graphic logo is a trademark of OpenMRS Inc.
 */
package org.openmrs.module.webservices.rest.web.v1_0.search.openmrs2_0;

import java.util.List;
import java.util.Map;

import org.junit.Assert;
import org.junit.Test;
import org.openmrs.Encounter;
import org.openmrs.Visit;
import org.openmrs.api.context.Context;
import org.openmrs.module.webservices.rest.SimpleObject;
import org.openmrs.module.webservices.rest.web.RestTestConstants1_8;
import org.openmrs.module.webservices.rest.web.RestTestConstants1_9;
import org.openmrs.module.webservices.rest.web.response.InvalidSearchException;
import org.openmrs.module.webservices.rest.web.v1_0.controller.RestControllerTestUtils;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.web.bind.annotation.RequestMethod;

public class EncounterSearchHandler2_0Test extends RestControllerTestUtils {

    protected String getURI() {
        return "encounter";
    }

    /**
     * @verifies returns encounters and totalCount filtered by patient uuid only
     * @see EncounterSearchHandler2_0#search(RequestContext)
     * @throws Exception
     */
    @Test
    public void search_shouldReturnEncountersWithTotalCountFilteredByPatient() throws Exception {
        MockHttpServletRequest req = request(RequestMethod.GET, getURI());
        req.addParameter("patient", RestTestConstants1_9.PATIENT_WITH_OBS_UUID);
        req.addParameter("totalCount", String.valueOf(Boolean.TRUE));

        SimpleObject result = deserialize(handle(req));
        List<Encounter> encounters = result.get("results");
        Assert.assertEquals(3, encounters.size());
        int totalCount = result.get("totalCount");
        Assert.assertNotNull(totalCount);
        Assert.assertEquals(3, totalCount);
        Assert.assertEquals(encounters.size(), totalCount);
    }

    /**
     * @verifies returns encounters and totalCount filtered by patient uuid and encounterType uuid
     * @see EncounterSearchHandler2_0#search(RequestContext)
     * @throws Exception
     */
    @Test
    public void search_shouldReturnEncountersWithTotalCountFilteredByPatientAndEncounterType() throws Exception {
        MockHttpServletRequest req = request(RequestMethod.GET, getURI());
        req.addParameter("patient", RestTestConstants1_9.PATIENT_WITH_OBS_UUID);
        req.addParameter("encounterType", RestTestConstants1_8.ENCOUNTER_TYPE_UUID);
        req.addParameter("totalCount", String.valueOf(Boolean.TRUE));

        SimpleObject result = deserialize(handle(req));
        List<Encounter> encounters = result.get("results");
        Assert.assertEquals(2, encounters.size());
        int totalCount = result.get("totalCount");
        Assert.assertNotNull(totalCount);
        Assert.assertEquals(2, totalCount);
        Assert.assertEquals(encounters.size(), totalCount);
    }

    /**
     * @verifies returns encounters and totalCount filtered by patient uuid and limit
     * i.e. (limit 1, results size should not be the same as totalCount)
     *
     * @see EncounterSearchHandler2_0#search(RequestContext)
     * @throws Exception
     */
    @Test
    public void search_shouldReturnEncountersWithTotalCountFilteredByPatientLimitedToOne() throws Exception {
        MockHttpServletRequest req = request(RequestMethod.GET, getURI());
        req.addParameter("patient", RestTestConstants1_9.PATIENT_WITH_OBS_UUID);
        req.addParameter("limit", String.valueOf(1));
        req.addParameter("totalCount", String.valueOf(Boolean.TRUE));

        SimpleObject result = deserialize(handle(req));
        List<Encounter> encounters = result.get("results");
        Assert.assertEquals(1, encounters.size());
        int totalCount = result.get("totalCount");
        Assert.assertNotNull(totalCount);
        Assert.assertEquals(3, totalCount);
        Assert.assertNotEquals(encounters.size(), totalCount);
    }

    /**
     * @verifies returns encounters and totalCount filtered by patient uuid and limit
     * i.e. (limit 1, results size should not be the same as totalCount). Same as
     * previous test, but invokes the default SearchHandler explicitly via the URI. 
     *
     * @see EncounterSearchHandler2_0#search(RequestContext)
     * @throws Exception
     */
    @Test
    public void defaultSearchHandler_shouldReturnEncountersWithTotalCountFilteredByPatientLimitedToOne() throws Exception {
        String searchHandlerURI = getURI() + "/search/default";
        MockHttpServletRequest req = request(RequestMethod.GET, searchHandlerURI);
        req.addParameter("patient", RestTestConstants1_9.PATIENT_WITH_OBS_UUID);
        req.addParameter("limit", String.valueOf(1));
        req.addParameter("totalCount", String.valueOf(Boolean.TRUE));

        SimpleObject result = deserialize(handle(req));
        List<Encounter> encounters = result.get("results");
        Assert.assertEquals(1, encounters.size());
        int totalCount = result.get("totalCount");
        Assert.assertNotNull(totalCount);
        Assert.assertEquals(3, totalCount);
        Assert.assertNotEquals(encounters.size(), totalCount);
    }

    @Test
    public void search_shouldReturnEmptyResultsWithZeroTotalCountWhenNoEncountersMatch() throws Exception {
        MockHttpServletRequest req = request(RequestMethod.GET, getURI());
        req.addParameter("patient", RestTestConstants1_9.PATIENT_WITH_OBS_UUID);
        req.addParameter("fromdate", "2099-01-01");
        req.addParameter("totalCount", String.valueOf(Boolean.TRUE));

        SimpleObject result = deserialize(handle(req));
        List<Encounter> encounters = result.get("results");
        Assert.assertEquals(0, encounters.size());
        int totalCount = result.get("totalCount");
        Assert.assertEquals(0, totalCount);
    }

    @Test
    public void search_shouldReturnEncountersInReverseOrderWhenOrderIsDesc() throws Exception {
        MockHttpServletRequest ascReq = request(RequestMethod.GET, getURI());
        ascReq.addParameter("patient", RestTestConstants1_9.PATIENT_WITH_OBS_UUID);
        List<Map<String, Object>> ascResults = deserialize(handle(ascReq)).get("results");

        MockHttpServletRequest descReq = request(RequestMethod.GET, getURI());
        descReq.addParameter("patient", RestTestConstants1_9.PATIENT_WITH_OBS_UUID);
        descReq.addParameter("order", "desc");
        List<Map<String, Object>> descResults = deserialize(handle(descReq)).get("results");

        Assert.assertEquals(3, ascResults.size());
        Assert.assertEquals(3, descResults.size());
        Assert.assertEquals(ascResults.get(0).get("uuid"), descResults.get(2).get("uuid"));
        Assert.assertEquals(ascResults.get(2).get("uuid"), descResults.get(0).get("uuid"));
    }

    @Test
    public void search_shouldFilterEncountersByFromDateAndToDate() throws Exception {
        MockHttpServletRequest req = request(RequestMethod.GET, getURI());
        req.addParameter("patient", RestTestConstants1_9.PATIENT_WITH_OBS_UUID);
        req.addParameter("fromdate", "2008-08-01");
        req.addParameter("todate", "2008-08-18");

        SimpleObject result = deserialize(handle(req));
        List<Encounter> encounters = result.get("results");
        Assert.assertEquals(2, encounters.size());
    }

    @Test
    public void search_shouldFilterEncountersByVisit() throws Exception {
        Visit templateVisit = Context.getVisitService().getVisitByUuid(RestTestConstants1_9.VISIT_UUID);
        List<Encounter> patientEncounters = Context.getEncounterService()
                .getEncountersByPatient(Context.getPatientService().getPatientByUuid(RestTestConstants1_9.PATIENT_WITH_OBS_UUID));
        Encounter targetEncounter = patientEncounters.get(0);

        Visit visit = new Visit();
        visit.setPatient(targetEncounter.getPatient());
        visit.setVisitType(templateVisit.getVisitType());
        visit.setStartDatetime(targetEncounter.getEncounterDatetime());
        Context.getVisitService().saveVisit(visit);

        targetEncounter.setVisit(visit);
        Context.getEncounterService().saveEncounter(targetEncounter);

        MockHttpServletRequest req = request(RequestMethod.GET, getURI());
        req.addParameter("patient", RestTestConstants1_9.PATIENT_WITH_OBS_UUID);
        req.addParameter("visit", visit.getUuid());

        SimpleObject result = deserialize(handle(req));
        List<Map<String, Object>> encounters = result.get("results");
        Assert.assertEquals(1, encounters.size());
        Assert.assertEquals(targetEncounter.getUuid(), encounters.get(0).get("uuid"));

        MockHttpServletRequest multiReq = request(RequestMethod.GET, getURI());
        multiReq.addParameter("patient", RestTestConstants1_9.PATIENT_WITH_OBS_UUID);
        multiReq.addParameter("visit", visit.getUuid(), "non-existent-visit-uuid");
        List<Map<String, Object>> multiEncounters = deserialize(handle(multiReq)).get("results");
        Assert.assertEquals(1, multiEncounters.size());

        MockHttpServletRequest unknownReq = request(RequestMethod.GET, getURI());
        unknownReq.addParameter("patient", RestTestConstants1_9.PATIENT_WITH_OBS_UUID);
        unknownReq.addParameter("visit", "non-existent-visit-uuid");
        List<Map<String, Object>> unknownEncounters = deserialize(handle(unknownReq)).get("results");
        Assert.assertEquals(0, unknownEncounters.size());
    }

    @Test
    public void search_shouldReturnEmptyResultsForUnknownPatient() throws Exception {
        MockHttpServletRequest req = request(RequestMethod.GET, getURI());
        req.addParameter("patient", "non-existent-patient-uuid");
        req.addParameter("totalCount", String.valueOf(Boolean.TRUE));

        SimpleObject result = deserialize(handle(req));
        List<Encounter> encounters = result.get("results");
        Assert.assertEquals(0, encounters.size());
        int totalCount = result.get("totalCount");
        Assert.assertEquals(0, totalCount);
    }

    @Test
    public void search_shouldReturnEmptyPageForUnknownPatientWithPositiveStartIndex() throws Exception {
        MockHttpServletRequest req = request(RequestMethod.GET, getURI());
        req.addParameter("patient", "non-existent-patient-uuid");
        req.addParameter("startIndex", "10");
        req.addParameter("totalCount", String.valueOf(Boolean.TRUE));

        SimpleObject result = deserialize(handle(req));
        List<Encounter> encounters = result.get("results");
        Assert.assertEquals(0, encounters.size());
        int totalCount = result.get("totalCount");
        Assert.assertEquals(0, totalCount);
    }

    @Test(expected = InvalidSearchException.class)
    public void defaultSearchHandler_shouldThrowInvalidSearchExceptionWhenPatientIsMissing() throws Exception {
        MockHttpServletRequest req = request(RequestMethod.GET, getURI() + "/search/default");
        req.addParameter("encounterType", RestTestConstants1_8.ENCOUNTER_TYPE_UUID);
        handle(req);
    }
}
