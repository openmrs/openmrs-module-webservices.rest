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

import java.sql.Statement;
import java.util.List;
import java.util.Map;

import jakarta.servlet.http.HttpServletResponse;

import org.apache.commons.beanutils.PropertyUtils;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.openmrs.User;
import org.openmrs.api.APIAuthenticationException;
import org.openmrs.api.UserService;
import org.openmrs.api.context.Context;
import org.openmrs.api.context.UserContext;
import org.openmrs.module.webservices.rest.SimpleObject;
import org.openmrs.module.webservices.rest.test.Util;
import org.openmrs.module.webservices.rest.web.RestConstants;
import org.openmrs.module.webservices.rest.web.RestTestConstants1_8;
import org.openmrs.module.webservices.rest.web.v1_0.controller.MainResourceControllerTest;
import org.openmrs.module.webservices.rest.web.v1_0.wrapper.openmrs1_8.UserAndPassword1_8;
import org.openmrs.util.PrivilegeConstants;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.context.request.WebRequest;

public class UserController2_0Test extends MainResourceControllerTest {
	
	private static final String USER_WITHOUT_PRIVILEGES_UUID = "06d05314-e132-11de-babe-001e37123456";
	
	private static final String LOCATION_UUID = "8d6c993e-c2cc-11de-8d13-0010c6dffd0f";
	
	private UserService service;
	
	@BeforeEach
	public void init() {
		service = Context.getUserService();
	}
	
	/**
	 * @see UserController#createUser(SimpleObject,WebRequest)
	 * @throws Exception
	 * @verifies create a new user
	 */
	@Test
	public void createUser_shouldCreateANewUser() throws Exception {
		
		long originalCount = getAllCount();
		
		SimpleObject user = new SimpleObject();
		user.add("username", "testuser");
		user.add("password", "Secret123");
		user.add("person", "da7f524f-27ce-4bb2-86d6-6d1d05312bd5");
		
		String json = new ObjectMapper().writeValueAsString(user);
		
		MockHttpServletRequest req = request(RequestMethod.POST, getURI());
		req.setContent(json.getBytes());
		
		SimpleObject newUser = deserialize(handle(req));
		
		Util.log("Created User", newUser);
		Assertions.assertNotNull(PropertyUtils.getProperty(newUser, "uuid"));
		Assertions.assertEquals(originalCount + 1, getAllCount());
	}
	
	/**
	 * @see UserController#createUser(SimpleObject,WebRequest)
	 * @throws Exception
	 * @verifies create a new user
	 */
	@Test
	public void createUser_shouldCreateANewUserWithRoles() throws Exception {
		
		long originalCount = getAllCount();
		
		SimpleObject user = new SimpleObject();
		user.add("username", "testuser");
		user.add("password", "Secret123");
		user.add("person", "da7f524f-27ce-4bb2-86d6-6d1d05312bd5");
		user.add("roles", new String[] { "3480cb6d-c291-46c8-8d3a-96dc33d199fb" });
		
		String json = new ObjectMapper().writeValueAsString(user);
		
		MockHttpServletRequest req = request(RequestMethod.POST, getURI());
		req.setContent(json.getBytes());
		
		SimpleObject newUser = deserialize(handle(req));
		
		Util.log("Created another user with a role this time.", newUser);
		Assertions.assertNotNull(PropertyUtils.getProperty(newUser, "uuid"));
		Assertions.assertEquals(originalCount + 1, getAllCount());
		
		User createdUser = service.getUserByUuid(getUuid());
		Assertions.assertNotNull(createdUser);
		Assertions.assertTrue(createdUser.hasRole("Provider"));
	}
	
	/**
	 * @see UserController#getUser(UserAndPassword1_8,WebRequest)
	 * @throws Exception
	 * @verifies get a default representation of a UserAndPassword
	 */
	@Test
	public void getUser_shouldGetADefaultRepresentationOfAUser() throws Exception {
		
		final String userName = "butch";
		
		MockHttpServletRequest req = request(RequestMethod.GET, getURI() + "/" + getUuid());
		SimpleObject result = deserialize(handle(req));
		
		Assertions.assertNotNull(result);
		Util.log("User retrieved (default)", result);
		
		Assertions.assertEquals(getUuid(), PropertyUtils.getProperty(result, "uuid"));
		Assertions.assertNotNull(PropertyUtils.getProperty(result, "username"));
		
		Assertions.assertEquals(userName, PropertyUtils.getProperty(result, "username"));
		Assertions.assertNull(PropertyUtils.getProperty(result, "auditInfo"));
	}
	
	/**
	 * @see PatientController#getPatient(String,WebRequest)
	 * @throws Exception
	 * @verifies get a full representation of a patient
	 */
	@Test
	public void getUser_shouldGetAFullRepresentationOfAPatient() throws Exception {
		
		MockHttpServletRequest req = request(RequestMethod.GET, getURI() + "/" + getUuid());
		req.addParameter(RestConstants.REQUEST_PROPERTY_FOR_REPRESENTATION, RestConstants.REPRESENTATION_FULL);
		
		SimpleObject result = deserialize(handle(req));
		Util.log("User retrieved (full)", result);
		
		Assertions.assertNotNull(result);
		Assertions.assertEquals(getUuid(), PropertyUtils.getProperty(result, "uuid"));
		
		Assertions.assertNull(PropertyUtils.getProperty(result, "secretQuestion"));
	}
	
	/**
	 * @see UserController#updateUser(UserAndPassword1_8,SimpleObject,WebRequest)
	 * @throws Exception
	 * @verifies change a property on a patient
	 */
	@Test
	public void updateUser_shouldChangeAPropertyOnAUser() throws Exception {
		
		User user = service.getUserByUuid(getUuid());
		Assertions.assertNotNull(user);
		Assertions.assertFalse("5-6".equals(user.getSystemId()));
		Util.log("Old User SystemId: ", user.getSystemId());
		
		String json = "{\"systemId\":\"5-6\",\"password\":\"Admin@123\"}";
		MockHttpServletRequest req = request(RequestMethod.POST, getURI() + "/" + getUuid());
		req.setContent(json.getBytes());
		handle(req);
		
		User editedUser = service.getUserByUuid(getUuid());
		Assertions.assertNotNull(editedUser);
		Assertions.assertEquals("5-6", editedUser.getSystemId());
		Util.log("Edited User SystemId: ", editedUser.getSystemId());
	}

	@Test
	public void updateUser_shouldNotRefreshAuthenticatedUser() throws Exception {
		// given
		final UserContext spyUserContext = Mockito.spy(Context.getUserContext());
		this.contextMockHelper.setUserContext(spyUserContext);

		final String json = "{}";
		final MockHttpServletRequest req = request(RequestMethod.POST, getURI() + "/" + getUuid());
		req.setContent(json.getBytes());

		// when
		handle(req);

		// then
		Mockito.verify(spyUserContext, Mockito.never()).refreshAuthenticatedUser();
	}

	@Test
	public void updateUser_shouldRefreshAuthenticatedUser() throws Exception {
		// given
		final UserContext spyUserContext = Mockito.spy(Context.getUserContext());
		this.contextMockHelper.setUserContext(spyUserContext);

		final String currentAuthenticatedUserUuid = Context.getAuthenticatedUser().getUuid();

		final String json = "{}";
		final MockHttpServletRequest req = request(RequestMethod.POST, getURI() + "/" + currentAuthenticatedUserUuid);
		req.setContent(json.getBytes());

		// when
		handle(req);

		// then
		Mockito.verify(spyUserContext, Mockito.times(1)).refreshAuthenticatedUser();
	}

	@Test
	public void updateUser_shouldLetAUserWithoutEditUsersSaveTheirOwnUserProperties() throws Exception {
		authenticateAsUserWithoutPrivileges();
		Assertions.assertFalse(Context.hasPrivilege(PrivilegeConstants.EDIT_USERS));
		
		String json = "{\"userProperties\":{\"defaultLocale\":\"fr\",\"defaultLocation\":\"8d6c993e-c2cc-11de-8d13-0010c6dffd0f\"}}";
		MockHttpServletRequest req = request(RequestMethod.POST, getURI() + "/" + USER_WITHOUT_PRIVILEGES_UUID);
		req.setContent(json.getBytes());
		SimpleObject result = deserialize(handle(req));
		
		Assertions.assertEquals(USER_WITHOUT_PRIVILEGES_UUID, PropertyUtils.getProperty(result, "uuid"));
		User user = Context.getAuthenticatedUser();
		Assertions.assertEquals("fr", user.getUserProperty("defaultLocale"));
		Assertions.assertEquals("8d6c993e-c2cc-11de-8d13-0010c6dffd0f", user.getUserProperty("defaultLocation"));
	}
	
	@Test
	public void updateUser_shouldKeepTheOwnUserPropertiesThatAUserWithoutEditUsersDoesNotPost() throws Exception {
		authenticateAsUserWithoutPrivileges();
		Context.getUserService().saveUserProperty("defaultLocation", LOCATION_UUID);
		Context.getUserService().saveUserProperty("defaultLocale", "fr");
		
		// what the patient search sends when it could not read the user first
		postOwnUserProperties("{\"patientsVisited\":\"da7f524f-27ce-4bb2-86d6-6d1d05312bd5\"}");
		
		User user = Context.getAuthenticatedUser();
		Assertions.assertEquals("da7f524f-27ce-4bb2-86d6-6d1d05312bd5", user.getUserProperty("patientsVisited"));
		Assertions.assertEquals("fr", user.getUserProperty("defaultLocale"));
		Assertions.assertEquals(LOCATION_UUID, user.getUserProperty("defaultLocation"));
	}
	
	@Test
	public void updateUser_shouldRemoveAnOwnUserPropertyPostedEmptyOrNullByAUserWithoutEditUsers() throws Exception {
		authenticateAsUserWithoutPrivileges();
		Context.getUserService().saveUserProperty("defaultLocation", LOCATION_UUID);
		Context.getUserService().saveUserProperty("patientsVisited", "da7f524f-27ce-4bb2-86d6-6d1d05312bd5");
		Context.getUserService().saveUserProperty("defaultLocale", "fr");
		
		postOwnUserProperties("{\"defaultLocation\":\"\",\"patientsVisited\":null}");
		
		Map<String, String> stored = Context.getAuthenticatedUser().getUserProperties();
		Assertions.assertFalse(stored.containsKey("defaultLocation"));
		Assertions.assertFalse(stored.containsKey("patientsVisited"));
		Assertions.assertEquals("fr", stored.get("defaultLocale"));
	}
	
	@Test
	public void updateUser_shouldOnlyApplyPreferencesToTheOwnUserPropertiesOfAUserWithoutEditUsers() throws Exception {
		authenticateAsUserWithoutPrivileges();
		Context.getUserService().saveUserProperty("lastLoginTimestamp", "1762387200000");
		Context.getUserService().saveUserProperty("forcePassword", "true");
		Context.getUserService().saveUserProperty("authentication.secondaryType", "totp");
		Context.getUserService().saveUserProperty("locationUuid", LOCATION_UUID);
		
		// changes two of them, adds one, and leaves the other two out
		postOwnUserProperties("{\"defaultLocale\":\"fr\",\"lastLoginTimestamp\":\"4102444800000\","
		        + "\"forcePassword\":\"false\",\"loginAttempts\":\"0\"}");
		
		Map<String, String> stored = Context.getAuthenticatedUser().getUserProperties();
		Assertions.assertEquals("fr", stored.get("defaultLocale"));
		Assertions.assertEquals("1762387200000", stored.get("lastLoginTimestamp"));
		Assertions.assertEquals("true", stored.get("forcePassword"));
		Assertions.assertEquals("totp", stored.get("authentication.secondaryType"));
		Assertions.assertEquals(LOCATION_UUID, stored.get("locationUuid"));
		Assertions.assertFalse(stored.containsKey("loginAttempts"));
	}
	
	@Test
	public void updateUser_shouldKeepEveryOtherOwnUserPropertyWhenAUserWithoutEditUsersPostsNone() throws Exception {
		authenticateAsUserWithoutPrivileges();
		Context.getUserService().saveUserProperty("authentication.secondaryType", "totp");
		Context.getUserService().saveUserProperty("defaultLocale", "fr");
		
		postOwnUserProperties("{}");
		
		Map<String, String> stored = Context.getAuthenticatedUser().getUserProperties();
		Assertions.assertEquals("totp", stored.get("authentication.secondaryType"));
		Assertions.assertEquals("fr", stored.get("defaultLocale"));
	}
	
	@Test
	public void updateUser_shouldNotUndoChangesMadeToTheUserSinceTheyLoggedIn() throws Exception {
		authenticateAsUserWithoutPrivileges();
		// the authenticated user is now only the copy that was loaded at login, as in a later request
		Context.flushSession();
		Context.clearSession();
		// an administrator renames and retires the user, and another login of theirs is recorded
		executeUpdate("update users set username = 'renamed_user', retired = true, retired_by = 1,"
		        + " date_retired = '2026-11-06 00:00:00', retire_reason = 'left' where user_id = 601");
		executeUpdate("delete from user_property where user_id = 601 and property = 'lastLoginTimestamp'");
		executeUpdate("insert into user_property (user_id, property, property_value)"
		        + " values (601, 'lastLoginTimestamp', '1762387200000')");
		
		postOwnUserProperties("{\"defaultLocale\":\"fr\"}");
		
		Context.flushSession();
		Context.clearSession();
		Context.logout();
		authenticate();
		User stored = service.getUserByUuid(USER_WITHOUT_PRIVILEGES_UUID);
		Assertions.assertEquals("fr", stored.getUserProperty("defaultLocale"));
		Assertions.assertEquals("renamed_user", stored.getUsername());
		Assertions.assertTrue(stored.getRetired());
		Assertions.assertEquals("1762387200000", stored.getUserProperty("lastLoginTimestamp"));
	}
	
	@Test
	public void updateUser_shouldRequireEditUsersToChangeAnotherFieldOfTheirOwnUser() throws Exception {
		authenticateAsUserWithoutPrivileges();
		
		String json = "{\"userProperties\":{\"defaultLocale\":\"fr\"},\"username\":\"renamed\"}";
		MockHttpServletRequest req = request(RequestMethod.POST, getURI() + "/" + USER_WITHOUT_PRIVILEGES_UUID);
		req.setContent(json.getBytes());
		
		assertEditUsersRequired(req);
	}
	
	@Test
	public void updateUser_shouldRequireEditUsersToChangeTheUserPropertiesOfAnotherUser() throws Exception {
		authenticateAsUserWithoutPrivileges();
		
		String json = "{\"userProperties\":{\"defaultLocale\":\"fr\"}}";
		MockHttpServletRequest req = request(RequestMethod.POST, getURI() + "/" + getUuid());
		req.setContent(json.getBytes());
		
		assertEditUsersRequired(req);
	}
	
	@Test
	public void updateUser_shouldLetAUserWithEditUsersChangeTheUserPropertiesOfAnotherUser() throws Exception {
		Assertions.assertTrue(Context.hasPrivilege(PrivilegeConstants.EDIT_USERS));
		
		String json = "{\"userProperties\":{\"defaultLocale\":\"fr\"}}";
		MockHttpServletRequest req = request(RequestMethod.POST, getURI() + "/" + getUuid());
		req.setContent(json.getBytes());
		handle(req);
		
		Assertions.assertEquals("fr", service.getUserByUuid(getUuid()).getUserProperty("defaultLocale"));
	}
	
	private void postOwnUserProperties(String userProperties) throws Exception {
		MockHttpServletRequest req = request(RequestMethod.POST, getURI() + "/" + USER_WITHOUT_PRIVILEGES_UUID);
		req.setContent(("{\"userProperties\":" + userProperties + "}").getBytes());
		handle(req);
	}
	
	private void executeUpdate(String sql) throws Exception {
		try (Statement statement = getConnection().createStatement()) {
			statement.executeUpdate(sql);
		}
	}
	
	/**
	 * Signs in as a user who holds no role, so neither Get Users nor Edit Users.
	 */
	private void authenticateAsUserWithoutPrivileges() throws Exception {
		executeDataSet("sessionControllerTestDataset.xml");
		Context.logout();
		Context.authenticate("test_user", "test");
	}
	
	/**
	 * Get Users is added as a proxy privilege, like a role that can look users up but not edit them,
	 * so that the update is refused for lack of Edit Users.
	 */
	private void assertEditUsersRequired(MockHttpServletRequest req) {
		try {
			Context.addProxyPrivilege(PrivilegeConstants.GET_USERS);
			Assertions.assertThrows(APIAuthenticationException.class, () -> handle(req));
		}
		finally {
			Context.removeProxyPrivilege(PrivilegeConstants.GET_USERS);
		}
	}
	
	/**
	 * @see UserController#retireUser(User,String,WebRequest)
	 * @throws Exception
	 * @verifies void a patient
	 */
	@Test
	public void retireUser_shouldRetireAUser() throws Exception {
		
		User user = service.getUserByUuid(getUuid());
		Assertions.assertFalse(user.isRetired());
		
		MockHttpServletRequest req = request(RequestMethod.DELETE, getURI() + "/" + user.getUuid());
		req.addParameter("!purge", "");
		req.addParameter("reason", "unit test");
		handle(req);
		
		User retiredUser = service.getUserByUuid(getUuid());
		Assertions.assertTrue(retiredUser.isRetired());
		Assertions.assertEquals("unit test", retiredUser.getRetireReason());
	}
	
	/**
	 * @see UserController#findUsers(String,WebRequest,HttpServletResponse)
	 * @throws Exception
	 * @verifies return no results if there are no matching users
	 */
	@Test
	public void findUsers_shouldReturnNoResultsIfThereAreNoMatchingUsers() throws Exception {
		
		MockHttpServletRequest req = request(RequestMethod.GET, getURI());
		req.addParameter("q", "foo-bar-baz");
		
		SimpleObject result = deserialize(handle(req));
		Assertions.assertNotNull(result);
		
		List<User> hits = (List<User>) result.get("results");
		Assertions.assertEquals(0, hits.size());
	}
	
	/**
	 * @see UserController#findUsers(String,WebRequest,HttpServletResponse)
	 * @throws Exception
	 * @verifies find matching users
	 */
	@Test
	public void findUsers_shouldFindMatchingUsers() throws Exception {
		
		MockHttpServletRequest req = request(RequestMethod.GET, getURI());
		req.addParameter("q", "but");
		
		SimpleObject result = deserialize(handle(req));
		Assertions.assertNotNull(result);
		
		List<Object> hits = (List<Object>) result.get("results");
		Assertions.assertEquals(1, hits.size());
		
		Util.log("Found " + hits.size() + " user(s)", result);
		Assertions.assertEquals(service.getUserByUuid(getUuid()).getUuid(), PropertyUtils.getProperty(hits.get(0), "uuid"));
	}
	
	@Test
	public void shouldFindUserByUsername() throws Exception {
		SimpleObject response = deserialize(handle(newGetRequest(getURI(), new Parameter("username", "butch"))));
		List<Object> results = Util.getResultsList(response);
		
		Assertions.assertEquals(1, results.size());
		Object next = results.iterator().next();
		
		Util.log("Found " + results.size() + " user(s) by username", response);
		Assertions.assertEquals(getUuid(), PropertyUtils.getProperty(next, "uuid"));
	}
	
	@Test
	public void getUser_shouldListAllUsers() throws Exception {
		
		MockHttpServletRequest req = request(RequestMethod.GET, getURI());
		SimpleObject result = deserialize(handle(req));
		
		Util.log("Users fetched: ", result);
		Assertions.assertNotNull(result);
		
		Util.log("Total users fetched: ", getAllCount());
		Assertions.assertEquals(getAllCount(), Util.getResultsSize(result));
	}
	
	/**
	 * @see MainResourceControllerTest#getURI()
	 */
	@Override
	public String getURI() {
		return "user";
	}
	
	/**
	 * @see MainResourceControllerTest#getUuid()
	 */
	@Override
	public String getUuid() {
		return RestTestConstants1_8.USER_UUID;
	}
	
	/**
	 * @see MainResourceControllerTest#getAllCount()
	 */
	@Override
	public long getAllCount() {
		return service.getAllUsers().size();
	}
}
