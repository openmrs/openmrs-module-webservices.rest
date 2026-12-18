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

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import org.apache.commons.lang3.StringUtils;
import org.openmrs.Patient;
import org.openmrs.api.PatientService;
import org.openmrs.api.context.Context;
import org.openmrs.module.webservices.rest.web.RequestContext;
import org.openmrs.module.webservices.rest.web.RestConstants;
import org.openmrs.module.webservices.rest.web.RestUtil;
import org.openmrs.module.webservices.rest.web.resource.api.PageableResult;
import org.openmrs.module.webservices.rest.web.resource.api.SearchConfig;
import org.openmrs.module.webservices.rest.web.resource.api.SearchHandler;
import org.openmrs.module.webservices.rest.web.resource.api.SearchQuery;
import org.openmrs.module.webservices.rest.web.resource.impl.AlreadyPaged;
import org.openmrs.module.webservices.rest.web.resource.impl.EmptySearchResult;
import org.openmrs.module.webservices.rest.web.response.ResponseException;
import org.openmrs.util.OpenmrsConstants;
import org.springframework.stereotype.Component;

@Component
public class LivingPatientSearchHandler1_11 implements SearchHandler {
	
	private final SearchConfig searchConfig = new SearchConfig("default", RestConstants.VERSION_1 + "/patient",
			Collections.singletonList("1.11.* - 9.*"),
			Collections.singletonList(
					new SearchQuery.Builder("Allows you to find all patients including the dead or only living patients")
							.withRequiredParameters("q").withOptionalParameters("includeDead").build()));
	
	@Override
	public SearchConfig getSearchConfig() {
		return searchConfig;
	}
	
	@Override
	public PageableResult search(RequestContext context) throws ResponseException {
		String searchPhrase = context.getParameter("q");
		if (StringUtils.isBlank(searchPhrase)) {
			return new EmptySearchResult();
		}

		int maxResults = RestUtil.getPatientSearchMaxResults();
		PatientService patientService = Context.getPatientService();
		if (maxResults <= 0) {
			// A zero-length request keeps the patient-service privilege check and skips the search.
			patientService.getPatients(searchPhrase, 0, 0);
			return new EmptySearchResult();
		}
		if (context.getLimit() > maxResults) {
			context.setLimit(maxResults);
		}
		int pageSize = context.getLimit();
		int startIndex = context.getStartIndex();
		boolean includeDead = Boolean.parseBoolean(context.getParameter("includeDead"));
		boolean totalCountRequested = Boolean.parseBoolean(context.getParameter("totalCount"));

		// Exact totals need all matches. Larger batches reduce repeated offset scans in Core.
		int preferredBatchSize = totalCountRequested ? OpenmrsConstants.GLOBAL_PROPERTY_PERSON_SEARCH_MAX_RESULTS_DEFAULT_VALUE
		        : RestConstants.MAX_RESULTS_DEFAULT;
		int batchSize = Math.min(maxResults, Math.max(pageSize, preferredBatchSize));

		// The REST offset counts visible patients. When filtering out the dead, scan from the
		// beginning with a separate offset into the unfiltered Core results.
		int offset = includeDead && !totalCountRequested ? startIndex : 0;
		long matched = offset;
		List<Patient> page = new ArrayList<>();
		boolean hasMore = false;
		while (true) {
			List<Patient> batch = patientService.getPatients(searchPhrase, offset, batchSize);
			if (offset == 0 && batch.isEmpty()) {
				return new EmptySearchResult();
			}
			for (Patient patient : batch) {
				if (!includeDead && patient.isDead()) {
					continue;
				}
				if (matched++ < startIndex) {
					continue;
				}
				if (page.size() < pageSize) {
					page.add(patient);
				} else {
					hasMore = true;
					if (!totalCountRequested) {
						return new AlreadyPaged<>(context, page, true);
					}
				}
			}
			if (batch.size() < batchSize || offset > Integer.MAX_VALUE - batch.size()) {
				break;
			}
			offset += batch.size();
		}
		return new AlreadyPaged<>(context, page, hasMore, totalCountRequested ? matched : null);
	}
}
