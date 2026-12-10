/**
 * This Source Code Form is subject to the terms of the Mozilla Public License,
 * v. 2.0. If a copy of the MPL was not distributed with this file, You can
 * obtain one at http://mozilla.org/MPL/2.0/. OpenMRS is also distributed under
 * the terms of the Healthcare Disclaimer located at http://openmrs.org/license.
 *
 * Copyright (C) OpenMRS Inc. OpenMRS is a registered trademark and the OpenMRS
 * graphic logo is a trademark of OpenMRS Inc.
 */
package org.openmrs.module.webservices.rest.web.v1_0.resource.openmrs2_0;

import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;

import org.openmrs.User;
import org.openmrs.api.context.Context;
import org.openmrs.module.webservices.rest.SimpleObject;
import org.openmrs.module.webservices.rest.web.ConversionUtil;
import org.openmrs.module.webservices.rest.web.RequestContext;
import org.openmrs.module.webservices.rest.web.RestConstants;
import org.openmrs.module.webservices.rest.web.annotation.Resource;
import org.openmrs.module.webservices.rest.web.representation.Representation;
import org.openmrs.module.webservices.rest.web.resource.impl.DelegatingResourceDescription;
import org.openmrs.module.webservices.rest.web.response.ResponseException;
import org.openmrs.module.webservices.rest.web.v1_0.resource.openmrs1_8.UserResource1_8;
import org.openmrs.module.webservices.rest.web.v1_0.wrapper.openmrs1_8.UserAndPassword1_8;
import org.openmrs.util.OpenmrsConstants;
import org.openmrs.util.PrivilegeConstants;

/**
 * {@link Resource} for User, supporting standard CRUD operations
 */
@Resource(name = RestConstants.VERSION_1 + "/user", supportedClass = UserAndPassword1_8.class, supportedOpenmrsVersions = {
        "2.0.* - 2.1.*" })
public class UserResource2_0 extends UserResource1_8 {
	
	private static final String USER_PROPERTIES = "userProperties";
	
	/**
	 * The user properties a user may change for themselves without Edit Users: the preferences the
	 * frontend keeps there.
	 */
	public static final Set<String> SELF_SERVICE_USER_PROPERTIES = Collections
	        .unmodifiableSet(new LinkedHashSet<String>(Arrays.asList(OpenmrsConstants.USER_PROPERTY_DEFAULT_LOCALE,
	            OpenmrsConstants.USER_PROPERTY_DEFAULT_LOCATION, "order_favorites_drugs", "starredPatientLists",
	            "patientsVisited")));
	
	/**
	 * @see org.openmrs.module.webservices.rest.web.resource.impl.DelegatingCrudResource#getRepresentationDescription(Representation)
	 */
	@Override
	public DelegatingResourceDescription getRepresentationDescription(Representation rep) {
		DelegatingResourceDescription description = super.getRepresentationDescription(rep);
		if (description != null) {
			description.removeProperty("secretQuestion");
		}
		return description;
	}
	
	/**
	 * @see org.openmrs.module.webservices.rest.web.resource.impl.DelegatingCrudResource#save(Object)
	 */
	@Override
	public UserAndPassword1_8 save(UserAndPassword1_8 user) {
		final User savedUser = createOrUpdateUser(user);
		refreshAuthenticatedUserIfNeeded(savedUser);
		return new UserAndPassword1_8(savedUser);
	}

	/**
	 * Lets an authenticated user save their own preferences (default locale, default location,
	 * favourites, ...) without the Edit Users privilege, through
	 * {@link org.openmrs.api.UserService#saveUserProperties(Map)}. This is what the user menu,
	 * location picker and similar settings in the frontend send. A request that changes anything
	 * else, or another user, goes through the usual update and still requires Edit Users.
	 * <p>
	 * Only the keys in {@link #SELF_SERVICE_USER_PROPERTIES} are applied, onto the properties as
	 * they are stored now: a posted value replaces the stored one, a null or empty value removes it,
	 * and a key that is not posted keeps its value. Every other stored property is kept as it is,
	 * whatever the request holds for it, since user properties also carry state that core and other
	 * modules own (login attempts, last login, forced password change, second factor, ...).
	 * 
	 * @see org.openmrs.module.webservices.rest.web.resource.impl.DelegatingCrudResource#update(String,
	 *      SimpleObject, RequestContext)
	 */
	@Override
	public Object update(String uuid, SimpleObject propertiesToUpdate, RequestContext context) throws ResponseException {
		if (!isOwnUserPropertiesUpdate(uuid, propertiesToUpdate)) {
			return super.update(uuid, propertiesToUpdate, context);
		}
		
		Map<?, ?> requested = (Map<?, ?>) propertiesToUpdate.get(USER_PROPERTIES);
		try {
			// a user may read their own record
			Context.addProxyPrivilege(PrivilegeConstants.GET_USERS);
			
			// the authenticated user is the copy loaded at login: reload it, so that what is saved is
			// the record as it is stored now, with anything an administrator or another session of
			// this user has changed since
			Context.refreshAuthenticatedUser();
			Map<String, String> userProperties = new LinkedHashMap<String, String>(Context.getAuthenticatedUser()
			        .getUserProperties());
			for (String key : SELF_SERVICE_USER_PROPERTIES) {
				if (!requested.containsKey(key)) {
					continue;
				}
				Object value = requested.get(key);
				if (value == null || value.toString().isEmpty()) {
					userProperties.remove(key);
				} else {
					userProperties.put(key, value.toString());
				}
			}
			
			User savedUser = Context.getUserService().saveUserProperties(userProperties);
			// reloading applies a changed default locale or location to the current session
			Context.refreshAuthenticatedUser();
			return ConversionUtil.convertToRepresentation(new UserAndPassword1_8(savedUser), context.getRepresentation());
		}
		finally {
			Context.removeProxyPrivilege(PrivilegeConstants.GET_USERS);
		}
	}
	
	/**
	 * @return true if the request only holds the user properties of the authenticated user, and
	 *         that user does not hold Edit Users (users who do keep the usual update)
	 */
	private boolean isOwnUserPropertiesUpdate(String uuid, SimpleObject propertiesToUpdate) {
		User authenticatedUser = Context.getAuthenticatedUser();
		return authenticatedUser != null && uuid != null && uuid.equals(authenticatedUser.getUuid())
		        && propertiesToUpdate != null && propertiesToUpdate.size() == 1
		        && propertiesToUpdate.get(USER_PROPERTIES) instanceof Map
		        && !Context.hasPrivilege(PrivilegeConstants.EDIT_USERS);
	}
	
	private User createOrUpdateUser(UserAndPassword1_8 user) {
		final User openmrsUser;

		if (user.getUser().getUserId() == null) {
			openmrsUser = Context.getUserService().createUser(user.getUser(), user.getPassword());
		} else {
			openmrsUser = Context.getUserService().saveUser(user.getUser());
			if (user.getPassword() != null) {
				Context.getUserService().changePassword(user.getUser(), user.getPassword());
			}
		}

		return openmrsUser;
	}

	private void refreshAuthenticatedUserIfNeeded(User savedUser) {
		final User authenticatedUser = Context.getAuthenticatedUser();
		if (authenticatedUser != null && authenticatedUser.getId().equals(savedUser.getId())) {
			Context.refreshAuthenticatedUser();
		}
	}
}
