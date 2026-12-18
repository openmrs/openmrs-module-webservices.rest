/**
 * This Source Code Form is subject to the terms of the Mozilla Public License,
 * v. 2.0. If a copy of the MPL was not distributed with this file, You can
 * obtain one at http://mozilla.org/MPL/2.0/. OpenMRS is also distributed under
 * the terms of the Healthcare Disclaimer located at http://openmrs.org/license.
 *
 * Copyright (C) OpenMRS Inc. OpenMRS is a registered trademark and the OpenMRS
 * graphic logo is a trademark of OpenMRS Inc.
 */
package org.openmrs.module.webservices.rest.web.v1_0.controller.openmrs2_0;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import java.util.function.Consumer;

import org.hibernate.Hibernate;
import org.hibernate.Query;
import org.hibernate.Session;
import org.hibernate.SessionFactory;
import org.junit.Test;
import org.openmrs.Location;
import org.openmrs.Person;
import org.openmrs.PersonName;
import org.openmrs.api.LocationService;
import org.openmrs.api.PersonService;
import org.openmrs.module.webservices.rest.web.v1_0.controller.RestControllerTestUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.mock.web.MockHttpServletResponse;

public class ClearDbCacheController2_0Test extends RestControllerTestUtils {
	
	private static final String CLEAR_DB_CACHE_URI = "cleardbcache";
	
	@Autowired
	private PersonService personService;
	
	@Autowired
	private LocationService locationService;
	
	@Autowired
	private SessionFactory sessionFactory;
	
	private static final Class PERSON_NAME_CLASS = PersonName.class;
	
	private static final Integer ID_2 = 2;
	
	private static final Integer ID_8 = 8;
	
	private static final String QUERY_REGION = "test";
	
	@Test
	public void clearDbCache_shouldEvictTheEntityFromTheCaches() throws Exception {
		PersonName name = personService.getPersonName(ID_2);
		inNewSession(session -> {
			//Load the person so that the names are also stored in person names collection region
			Hibernate.initialize(session.get(PersonName.class, ID_2).getPerson().getNames());
			//Let's have the name in a query cache
			Query query = session.createQuery("FROM PersonName WHERE personNameId = ?0");
			query.setInteger(0, 9351);
			query.setCacheable(true);
			query.setCacheRegion(QUERY_REGION);
			query.list();
		});
		
		assertTrue(sessionFactory.getCache().containsEntity(PERSON_NAME_CLASS, ID_2));
		assertTrue(sessionFactory.getCache().containsQuery(QUERY_REGION));
		
		final String data = "{\"resource\": \"person\", \"subResource\": \"name\", \"uuid\": \"" + name.getUuid() + "\"}";
		
		MockHttpServletResponse response = handle(newPostRequest(CLEAR_DB_CACHE_URI, data));
		
		assertEquals(HttpStatus.NO_CONTENT.value(), response.getStatus());
		assertFalse(sessionFactory.getCache().containsEntity(PERSON_NAME_CLASS, ID_2));
	}
	
	@Test
	public void clearDbCache_shouldEvictAllEntitiesOfTheSpecifiedTypeFromTheCaches() throws Exception {
		PersonName name1 = personService.getPersonName(ID_2);
		PersonName name2 = personService.getPersonName(ID_8);
		cachePersonNames();
		
		assertTrue(sessionFactory.getCache().containsEntity(PERSON_NAME_CLASS, ID_2));
		assertTrue(sessionFactory.getCache().containsEntity(PERSON_NAME_CLASS, ID_8));
		assertTrue(sessionFactory.getCache().containsQuery(QUERY_REGION));
		
		final String data = "{\"resource\": \"person\", \"subResource\": \"name\"}";
		
		MockHttpServletResponse response = handle(newPostRequest(CLEAR_DB_CACHE_URI, data));
		
		assertEquals(HttpStatus.NO_CONTENT.value(), response.getStatus());
		assertFalse(sessionFactory.getCache().containsEntity(PERSON_NAME_CLASS, ID_2));
		assertFalse(sessionFactory.getCache().containsEntity(PERSON_NAME_CLASS, ID_8));
		//All persistent collections containing the names should have been discarded
		assertNull(sessionFactory.getStatistics().getSecondLevelCacheStatistics(Person.class.getName() + ".names")
		        .getEntries().get(name1.getPerson().getPersonId()));
		assertNull(sessionFactory.getStatistics().getSecondLevelCacheStatistics(Person.class.getName() + ".names")
		        .getEntries().get(name2.getPerson().getPersonId()));
	}
	
	@Test
	public void clearDbCache_shouldEvictAllEntitiesFromTheCaches() throws Exception {
		PersonName name1 = personService.getPersonName(ID_2);
		PersonName name2 = personService.getPersonName(ID_8);
		cachePersonNames();
		inNewSession(session -> session.get(Location.class, ID_2));
		
		assertTrue(sessionFactory.getCache().containsEntity(PERSON_NAME_CLASS, ID_2));
		assertTrue(sessionFactory.getCache().containsEntity(PERSON_NAME_CLASS, ID_8));
		assertTrue(sessionFactory.getCache().containsEntity(Location.class, ID_2));
		assertTrue(sessionFactory.getCache().containsQuery(QUERY_REGION));
		
		MockHttpServletResponse response = handle(newPostRequest(CLEAR_DB_CACHE_URI, "{}"));
		
		assertEquals(HttpStatus.NO_CONTENT.value(), response.getStatus());
		assertFalse(sessionFactory.getCache().containsEntity(PERSON_NAME_CLASS, ID_2));
		assertFalse(sessionFactory.getCache().containsEntity(PERSON_NAME_CLASS, ID_8));
		assertFalse(sessionFactory.getCache().containsEntity(Location.class, ID_2));
		//All persistent collections containing the names should have been discarded
		assertNull(sessionFactory.getStatistics().getSecondLevelCacheStatistics(Person.class.getName() + ".names")
		        .getEntries().get(name1.getPerson().getPersonId()));
		assertNull(sessionFactory.getStatistics().getSecondLevelCacheStatistics(Person.class.getName() + ".names")
		        .getEntries().get(name2.getPerson().getPersonId()));
	}
	
	@Test
	public void clearDbCache_shouldNotFailIfNoEntityIsFoundMatchingTheSpecifiedUuid() throws Exception {
		final String uuid = "some-uuid";
		assertNull(personService.getPersonNameByUuid(uuid));
		final String data = "{\"resource\": \"person\", \"subResource\": \"name\", \"uuid\": \"" + uuid + "\"}";
		
		MockHttpServletResponse response = handle(newPostRequest(CLEAR_DB_CACHE_URI, data));
		
		assertEquals(HttpStatus.NO_CONTENT.value(), response.getStatus());
	}
	
	/**
	 * Caches the person names with ids 2 and 8, their persons' name collections and a query returning
	 * them
	 */
	private void cachePersonNames() {
		inNewSession(session -> {
			//Load the persons so that the names are also stored in person names collection region
			Hibernate.initialize(session.get(PersonName.class, ID_2).getPerson().getNames());
			Hibernate.initialize(session.get(PersonName.class, ID_8).getPerson().getNames());
			Query query = session.createQuery("FROM PersonName WHERE personNameId IN (?0, ?1)");
			query.setInteger(0, ID_2);
			query.setInteger(1, ID_8);
			query.setCacheable(true);
			query.setCacheRegion(QUERY_REGION);
			query.list();
		});
	}
	
	/**
	 * Runs {@code work} in a new Hibernate session, so that what it loads reaches the second-level
	 * cache. Infinispan doesn't cache what a session loads if the caches were cleared after the session
	 * began, as the base test setup does for the test's own session whenever it reloads the test data.
	 */
	private void inNewSession(Consumer<Session> work) {
		Session session = sessionFactory.openSession();
		try {
			work.accept(session);
		}
		finally {
			session.close();
		}
	}
	
}
