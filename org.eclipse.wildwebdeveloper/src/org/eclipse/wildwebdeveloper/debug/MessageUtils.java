/*******************************************************************************
 * Copyright (c) 2021 Red Hat Inc. and others.
 *
 * This program and the accompanying materials are made
 * available under the terms of the Eclipse Public License 2.0
 * which is available at https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 *******************************************************************************/
package org.eclipse.wildwebdeveloper.debug;

import java.text.MessageFormat;

import org.eclipse.core.runtime.ILog;
import org.eclipse.jface.dialogs.IDialogConstants;
import org.eclipse.jface.dialogs.MessageDialog;
import org.eclipse.jface.window.Window;
import org.eclipse.swt.SWT;
import org.eclipse.swt.widgets.Display;
import org.eclipse.swt.widgets.Shell;
import org.eclipse.ui.dialogs.PreferencesUtil;

public class MessageUtils {
	private static final String WEB_BROWSER_PREFERENCE_PAGE = "org.eclipse.ui.browser.preferencePage"; //$NON-NLS-1$
	
	private MessageUtils() {
		// stateless, don't instantiate
	}
	
	/**
	 * Shows an error message, suggesting to add or fix the browser location in
	 * the Web Browser preference page.
	 * 
	 * @param parentShell  the parent shell of the dialog, or <code>null</code> if none
	 * @param browserName a browser display name 
	 * @return the <code>int</code> status of opening the dialog
	 */
	public static int showBrowserLocationsConfigurationError(Shell parentShell, String browserName) {
		String title = MessageFormat.format(Messages.RuntimeExecutable_NotDefinedError_Title, browserName);
		String webBrowsersMessage = MessageFormat.format(Messages.RuntimeExecutable_NotDefinedError_Message_2, browserName);
		String message = MessageFormat.format(Messages.RuntimeExecutable_NotDefinedError_Message, browserName, webBrowsersMessage);
		ILog.get().error(title);

		int[] result = {Window.CANCEL};
		Display.getDefault().syncExec(() -> {
			int response = MessageDialog.open(MessageDialog.ERROR, parentShell, title, message, SWT.NONE,
					Messages.RuntimeExecutable_NotDefinedError_OpenWebBrowserPreferencePage,
					IDialogConstants.CANCEL_LABEL);
			if (response == 0) {
				result[0] = PreferencesUtil.createPreferenceDialogOn(parentShell, WEB_BROWSER_PREFERENCE_PAGE,
						new String[] { WEB_BROWSER_PREFERENCE_PAGE }, null).open();
			}
		});
		return result[0];
	}
}
