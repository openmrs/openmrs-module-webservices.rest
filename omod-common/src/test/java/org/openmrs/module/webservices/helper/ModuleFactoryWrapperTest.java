/**
 * This Source Code Form is subject to the terms of the Mozilla Public License,
 * v. 2.0. If a copy of the MPL was not distributed with this file, You can
 * obtain one at http://mozilla.org/MPL/2.0/. OpenMRS is also distributed under
 * the terms of the Healthcare Disclaimer located at http://openmrs.org/license.
 *
 * Copyright (C) OpenMRS Inc. OpenMRS is a registered trademark and the OpenMRS
 * graphic logo is a trademark of OpenMRS Inc.
 */
package org.openmrs.module.webservices.helper;

import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.Properties;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.openmrs.api.context.Context;
import org.openmrs.module.webservices.rest.web.response.ForbiddenException;

public class ModuleFactoryWrapperTest {
	
	private Properties originalProperties;
	
	@BeforeEach
	public void saveRuntimeProperties() {
		originalProperties = Context.getRuntimeProperties();
	}
	
	@AfterEach
	public void restoreRuntimeProperties() {
		Context.setRuntimeProperties(originalProperties);
	}
	
	@Test
	public void checkWebAdminEnabled_shouldRefuseWhenNeitherPropertyIsSet() {
		setRuntimeProperties();
		assertThrows(ForbiddenException.class, () -> new ModuleFactoryWrapper().checkWebAdminEnabled());
	}
	
	@Test
	public void checkWebAdminEnabled_shouldAllowWhenWebAdminIsTrue() {
		setRuntimeProperties("module.allow_web_admin", "true");
		new ModuleFactoryWrapper().checkWebAdminEnabled();
	}
	
	@Test
	public void checkWebAdminEnabled_shouldRefuseWhenUploadIsFalseEvenIfWebAdminIsTrue() {
		setRuntimeProperties("module.allow_web_admin", "true", "module.allow_upload", "false");
		assertThrows(ForbiddenException.class, () -> new ModuleFactoryWrapper().checkWebAdminEnabled());
	}
	
	@Test
	public void checkWebAdminEnabled_shouldAllowWhenOnlyUploadIsTrue() {
		setRuntimeProperties("module.allow_upload", "true");
		new ModuleFactoryWrapper().checkWebAdminEnabled();
	}
	
	@Test
	public void checkWebAdminEnabled_shouldRefuseValuesOtherThanLowerCaseTrue() {
		setRuntimeProperties("module.allow_web_admin", "TRUE");
		assertThrows(ForbiddenException.class, () -> new ModuleFactoryWrapper().checkWebAdminEnabled());
	}
	
	private void setRuntimeProperties(String... namesAndValues) {
		Properties properties = new Properties();
		for (int i = 0; i < namesAndValues.length; i += 2) {
			properties.setProperty(namesAndValues[i], namesAndValues[i + 1]);
		}
		Context.setRuntimeProperties(properties);
	}
}
