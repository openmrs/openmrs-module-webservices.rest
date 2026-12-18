/**
 * This Source Code Form is subject to the terms of the Mozilla Public License,
 * v. 2.0. If a copy of the MPL was not distributed with this file, You can
 * obtain one at http://mozilla.org/MPL/2.0/. OpenMRS is also distributed under
 * the terms of the Healthcare Disclaimer located at http://openmrs.org/license.
 *
 * Copyright (C) OpenMRS Inc. OpenMRS is a registered trademark and the OpenMRS
 * graphic logo is a trademark of OpenMRS Inc.
 */
package org.openmrs.module.webservices.rest.web.v1_0.controller.openmrs2_2;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertThrows;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.ExpectedException;
import org.openmrs.User;
import org.openmrs.api.UserService;
import org.openmrs.api.context.Context;
import org.openmrs.api.context.UserContext;
import org.openmrs.api.context.UsernamePasswordCredentials;
import org.openmrs.api.db.LoginCredential;
import org.openmrs.api.db.UserDAO;
import org.openmrs.module.webservices.rest.web.v1_0.controller.RestControllerTestUtils;
import org.openmrs.notification.MessageException;
import org.openmrs.util.OpenmrsConstants;
import org.openmrs.util.PrivilegeConstants;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.util.ReflectionTestUtils;

public class PasswordResetController2_2Test extends RestControllerTestUtils {
	
	private static final String RESET_PASSWORD_URI = "passwordreset";
	
	@Autowired
	@Qualifier("userService")
	private UserService userService;
	
	@Autowired
	private UserDAO dao;
	
	@Autowired
	private PasswordResetController2_2 controller;
	
	@Rule
	public ExpectedException expectedException = ExpectedException.none();
	
	@Before
	public void before() {
		Context.getAdministrationService().setGlobalProperty(OpenmrsConstants.GP_HOST_URL,
		    "http://localhost:8080/openmrs/admin/users/changePassword.form/{activationKey}");
	}
	
	@Test
	public void requestPasswordReset_shouldCreateUserActivationKeyGivenUsername() throws Exception {
		User user = userService.getUserByUuid("c98a1558-e131-11de-babe-001e378eb67e");
		assertNull(dao.getLoginCredential(user).getActivationKey());
		expectedException.expect(MessageException.class);
		handle(newPostRequest(RESET_PASSWORD_URI, "{\"usernameOrEmail\":\"" + user.getUsername() + "\"}"));
		assertNotNull(dao.getLoginCredential(user).getActivationKey());
	}
	
	@Test
	public void requestPasswordReset_shouldCreateUserActivationKeyGivenEmail() throws Exception {
		User user = userService.getUserByUuid("c98a1558-e131-11de-babe-001e378eb67e");
		user.setEmail("fanyuih@gmail.com");
		userService.saveUser(user);
		assertNull(dao.getLoginCredential(user).getActivationKey());
		expectedException.expect(MessageException.class);
		handle(newPostRequest(RESET_PASSWORD_URI, "{\"usernameOrEmail\":\"" + user.getEmail() + "\"}"));
		assertNotNull(dao.getLoginCredential(user).getActivationKey());
	}

	@Test
	public void requestPasswordReset_shouldCreateUserActivationKeyGivenEmailForAnyUser() throws Exception {
		User user = setUpUser("butch"); // Login user without privileges.
		user.setEmail("butch@gmail.com");
		assertNull(dao.getLoginCredential(user).getActivationKey());
		assertNotNull(user.getEmail());

		assertEquals(Context.getAuthenticatedUser().getUuid(), user.getUuid()); // Assert logged-in user is butch

		expectedException.expect(MessageException.class);
		handle(newPostRequest(RESET_PASSWORD_URI, "{\"usernameOrEmail\":\"" + user.getEmail() + "\"}"));
		assertNotNull(dao.getLoginCredential(user).getActivationKey());
	}

	@Test
	public void requestPasswordReset_shouldCreateUserActivationKeyGivenUsernameForAnyUser() throws Exception {
		User user = setUpUser("butch"); // Login user without privileges.
		assertNull(dao.getLoginCredential(user).getActivationKey());
		assertNotNull(user.getUsername());

		assertEquals(Context.getAuthenticatedUser().getUuid(), user.getUuid()); // Assert logged-in user is butch

		expectedException.expect(MessageException.class);
		handle(newPostRequest(RESET_PASSWORD_URI, "{\"usernameOrEmail\":\"" + user.getUsername() + "\"}"));
		assertNotNull(dao.getLoginCredential(user).getActivationKey());
	}

	@Test
	public void requestPasswordReset_shouldCreateUserActivationKeyGivenEmailForAnyUnAuthenticatedUser() throws Exception {
		User user = userService.getUserByUuid("c98a1558-e131-11de-babe-001e378eb67e");
		user.setEmail("butch@gmail.com");
		assertNull(dao.getLoginCredential(user).getActivationKey());
		assertNotNull(user.getEmail());

		Context.logout();
		assertNull(Context.getAuthenticatedUser()); // Assert no user is logged in.

		expectedException.expect(MessageException.class);
		handle(newPostRequest(RESET_PASSWORD_URI, "{\"usernameOrEmail\":\"" + user.getEmail() + "\"}"));
		assertNotNull(dao.getLoginCredential(user).getActivationKey());
	}
	
	@Test
	public void requestPasswordReset_shouldNotGrantPrivilegesToTheCallersUserContext() throws Exception {
		User user = userService.getUserByUuid("c98a1558-e131-11de-babe-001e378eb67e");
		Context.logout();
		UserContext callersContext = Context.getUserContext();
		
		// records, while the reset issues the key, whether the caller's context holds the privilege
		List<Boolean> callerHeldPrivilege = new ArrayList<>();
		UserService recordingService = (UserService) Proxy.newProxyInstance(UserService.class.getClassLoader(),
		    new Class<?>[] { UserService.class }, (proxy, method, args) -> {
			    if (method.getName().equals("setUserActivationKey")) {
				    callerHeldPrivilege.add(callersContext.hasPrivilege(PrivilegeConstants.EDIT_USER_PASSWORDS));
			    }
			    try {
				    return method.invoke(userService, args);
			    }
			    catch (InvocationTargetException e) {
				    throw e.getCause();
			    }
		    });
		ReflectionTestUtils.setField(controller, "userService", recordingService);
		try {
			assertThrows(MessageException.class,
			    () -> handle(newPostRequest(RESET_PASSWORD_URI, "{\"usernameOrEmail\":\"" + user.getUsername() + "\"}")));
		}
		finally {
			ReflectionTestUtils.setField(controller, "userService", userService);
		}
		
		assertEquals(1, callerHeldPrivilege.size());
		assertFalse(callerHeldPrivilege.get(0));
		assertSame(callersContext, Context.getUserContext());
	}
	
	@Test
	public void requestPasswordReset_shouldEmailUsersWithoutADefaultLocaleInTheCallersLocale() throws Exception {
		User user = userService.getUserByUuid("c98a1558-e131-11de-babe-001e378eb67e");
		// with no default locale of its own, the email is written in the context's locale
		assertNull(user.getUserProperty(OpenmrsConstants.USER_PROPERTY_DEFAULT_LOCALE, null));
		Context.logout();
		Context.setLocale(Locale.FRENCH);
		
		List<Locale> emailLocales = new ArrayList<>();
		UserService recordingService = (UserService) Proxy.newProxyInstance(UserService.class.getClassLoader(),
		    new Class<?>[] { UserService.class }, (proxy, method, args) -> {
			    if (method.getName().equals("setUserActivationKey")) {
				    emailLocales.add(Context.getLocale());
			    }
			    try {
				    return method.invoke(userService, args);
			    }
			    catch (InvocationTargetException e) {
				    throw e.getCause();
			    }
		    });
		ReflectionTestUtils.setField(controller, "userService", recordingService);
		try {
			assertThrows(MessageException.class,
			    () -> handle(newPostRequest(RESET_PASSWORD_URI, "{\"usernameOrEmail\":\"" + user.getUsername() + "\"}")));
		}
		finally {
			ReflectionTestUtils.setField(controller, "userService", userService);
		}
		
		assertEquals(1, emailLocales.size());
		assertEquals(Locale.FRENCH, emailLocales.get(0));
	}
	
	@Test
	public void resetPassword_shouldResetUserPasswordIfActivationKeyIsCorrect() throws Exception {
		User user = userService.getUserByUuid("c98a1558-e131-11de-babe-001e378eb67e");
		String key = "h4ph0fpNzQCIPSw8plJI";
		int validTime = 10 * 60 * 1000; //equivalent to 10 minutes for token to be valid
		Long tokenTime = System.currentTimeMillis() + validTime;
		LoginCredential credentials = dao.getLoginCredential(user);
		credentials
		        .setActivationKey("b071c88d6d877922e35af2e6a90dd57d37ac61143a03bb986c5f353566f3972a86ce9b2604c31a22dfa467922dcfd54fa7d18b0a7c7648d94ca3d97a88ea2fd0:"
		                + tokenTime);
		dao.updateLoginCredential(credentials);
		String newPassword = "newPasswordString123";
		MockHttpServletResponse response = handle(newPostRequest(RESET_PASSWORD_URI + "/" + key, "{\"newPassword\":\""
		        + newPassword + "\"}"));
		assertEquals(200, response.getStatus());
		Context.authenticate(user.getUsername(), newPassword);
		
	}

	private User setUpUser(String userName) throws Exception {
		User user = userService.getUserByUsername(userName);
		final String newPassword = "SomeOtherPassword123";

		userService.changePassword(user, newPassword);

		// Logout Admin User with Privileges
		Context.logout();

		Context.authenticate(new UsernamePasswordCredentials(userName, newPassword));
		return Context.getAuthenticatedUser();
	}
}
