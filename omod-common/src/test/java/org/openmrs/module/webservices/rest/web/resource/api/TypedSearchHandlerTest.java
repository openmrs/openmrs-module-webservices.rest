/**
 * This Source Code Form is subject to the terms of the Mozilla Public License,
 * v. 2.0. If a copy of the MPL was not distributed with this file, You can
 * obtain one at http://mozilla.org/MPL/2.0/. OpenMRS is also distributed under
 * the terms of the Healthcare Disclaimer located at http://openmrs.org/license.
 *
 * Copyright (C) OpenMRS Inc. OpenMRS is a registered trademark and the OpenMRS
 * graphic logo is a trademark of OpenMRS Inc.
 */
package org.openmrs.module.webservices.rest.web.resource.api;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import org.junit.Assert;
import org.junit.Test;
import org.mockito.Mockito;
import org.openmrs.module.webservices.rest.SimpleObject;
import org.openmrs.module.webservices.rest.web.RequestContext;
import org.openmrs.module.webservices.rest.web.annotation.Resource;
import org.openmrs.module.webservices.rest.web.representation.Representation;
import org.openmrs.module.webservices.rest.web.resource.impl.DelegatingCrudResource;
import org.openmrs.module.webservices.rest.web.resource.impl.DelegatingResourceDescription;
import org.openmrs.module.webservices.rest.web.resource.impl.NeedsPaging;
import org.openmrs.module.webservices.rest.web.response.InvalidSearchException;
import org.openmrs.module.webservices.rest.web.response.ResponseException;
import org.springframework.mock.web.MockHttpServletRequest;

import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.hamcrest.Matchers.empty;
import static org.hamcrest.Matchers.is;
import static org.junit.Assert.assertThat;

/**
 * Tests {@link TypedSearchHandler} and {@link TypedSearchConfig}.
 */
public class TypedSearchHandlerTest {
	
	public static class TestItem {
	}
	
	@Resource(name = "v1/testitem", supportedClass = TestItem.class, supportedOpenmrsVersions = { "2.2.* - 9.*" })
	public static class TestResource extends DelegatingCrudResource<TestItem> {
		
		@Override
		public TestItem getByUniqueId(String uniqueId) {
			return null;
		}
		
		@Override
		public void delete(TestItem delegate, String reason, RequestContext context) throws ResponseException {
		}
		
		@Override
		public TestItem newDelegate() {
			return null;
		}
		
		@Override
		public TestItem save(TestItem delegate) {
			return null;
		}
		
		@Override
		public void purge(TestItem delegate, RequestContext context) throws ResponseException {
		}
		
		@Override
		public DelegatingResourceDescription getRepresentationDescription(Representation rep) {
			return null;
		}
	}
	
	static class TestParams {
		
		public static String NOT_A_PARAMETER;
		
		public String requiredParam;
		
		@OptionalParameter
		public String optionalParam;
		
		@OptionalParameter
		public String[] multiParam;
	}
	
	private static class TestSearchHandler extends TypedSearchHandler<TestItem, TestResource, TestParams> {
		
		private List<TestItem> resultsToReturn = Collections.emptyList();
		private RuntimeException exceptionToThrow;
		private TestParams capturedParams;
		
		TestSearchHandler() {
			super(new TypedSearchConfig<>("testSearch", TestResource.class, TestParams.class, "Test search description"));
		}
		
		@Override
		public List<TestItem> search(TestParams params) throws ResponseException {
			this.capturedParams = params;
			if (exceptionToThrow != null) {
				throw exceptionToThrow;
			}
			return resultsToReturn;
		}
	}
	
	@Test
	public void searchConfig_shouldPopulateMetadataAndIgnoreStaticFields() {
		TestSearchHandler handler = new TestSearchHandler();
		TypedSearchConfig<TestResource, TestParams> config = handler.getSearchConfig();
		
		assertThat(config.getId(), is("testSearch"));
		assertThat(config.getSupportedResource(), is("v1/testitem"));
		assertThat(config.getSupportedOpenmrsVersions(), contains("2.2.* - 9.*"));
		SearchQuery searchQuery = config.getSearchQueries().iterator().next();
		assertThat(searchQuery.getRequiredParameters(), contains(new SearchParameter("requiredParam")));
		assertThat(searchQuery.getOptionalParameters(),
		    containsInAnyOrder(new SearchParameter("optionalParam"), new SearchParameter("multiParam")));
	}
	
	private RequestContext mockContext(MockHttpServletRequest request) {
		RequestContext context = Mockito.mock(RequestContext.class);
		Mockito.when(context.getRequest()).thenReturn(request);
		Mockito.when(context.getLimit()).thenReturn(50);
		return context;
	}
	
	@Test
	public void search_shouldBindParametersAndIgnoreStaticAndUnknownFields() throws Exception {
		TestSearchHandler handler = new TestSearchHandler();
		handler.resultsToReturn = Arrays.asList(new TestItem(), new TestItem());
		
		MockHttpServletRequest request = new MockHttpServletRequest();
		request.addParameter("requiredParam", "val1");
		request.addParameter("optionalParam", "val2");
		request.addParameter("multiParam", new String[] { "a", "b" });
		request.addParameter("unknownExtra", "ignored");
		
		PageableResult result = handler.search(mockContext(request));
		assertThat(handler.capturedParams.requiredParam, is("val1"));
		assertThat(handler.capturedParams.optionalParam, is("val2"));
		assertThat(Arrays.asList(handler.capturedParams.multiParam), contains("a", "b"));
		assertThat(((NeedsPaging<?>) result).getPageOfResults().size(), is(2));
	}
	
	@Test(expected = InvalidSearchException.class)
	public void search_shouldThrowInvalidSearchExceptionWhenRequiredParamMissing() throws Exception {
		TestSearchHandler handler = new TestSearchHandler();
		
		MockHttpServletRequest request = new MockHttpServletRequest();
		request.addParameter("optionalParam", "val2");
		
		handler.search(mockContext(request));
	}
	
	@Test
	public void search_shouldNotWrapIllegalArgumentExceptionThrownBySubclassSearch() throws Exception {
		TestSearchHandler handler = new TestSearchHandler();
		handler.exceptionToThrow = new IllegalArgumentException("subclass error");
		
		MockHttpServletRequest request = new MockHttpServletRequest();
		request.addParameter("requiredParam", "val1");
		
		try {
			handler.search(mockContext(request));
			Assert.fail("Expected IllegalArgumentException to propagate");
		} catch (IllegalArgumentException e) {
			assertThat(e.getMessage(), is("subclass error"));
		}
	}
	
	@Test
	public void search_shouldPreserveTotalCountZeroWhenResultsEmpty() throws Exception {
		TestSearchHandler handler = new TestSearchHandler();
		handler.resultsToReturn = Collections.emptyList();
		
		MockHttpServletRequest request = new MockHttpServletRequest();
		request.addParameter("requiredParam", "val1");
		
		RequestContext context = mockContext(request);
		Mockito.when(context.getParameter("totalCount")).thenReturn("true");
		
		PageableResult result = handler.search(context);
		SimpleObject obj = result.toSimpleObject(null);
		assertThat(obj.<List<Object>> get("results"), is(empty()));
		assertThat(obj.<Long> get("totalCount"), is(0L));
	}
	
	@Test
	public void search_shouldReturnEmptyPageWhenStartIndexExceedsEmptyResults() throws Exception {
		TestSearchHandler handler = new TestSearchHandler();
		handler.resultsToReturn = Collections.emptyList();
		
		MockHttpServletRequest request = new MockHttpServletRequest();
		request.addParameter("requiredParam", "val1");
		
		RequestContext context = mockContext(request);
		Mockito.when(context.getStartIndex()).thenReturn(10);
		Mockito.when(context.getParameter("totalCount")).thenReturn("true");
		
		PageableResult result = handler.search(context);
		SimpleObject obj = result.toSimpleObject(null);
		assertThat(obj.<List<Object>> get("results"), is(empty()));
		assertThat(obj.<Long> get("totalCount"), is(0L));
	}
}
