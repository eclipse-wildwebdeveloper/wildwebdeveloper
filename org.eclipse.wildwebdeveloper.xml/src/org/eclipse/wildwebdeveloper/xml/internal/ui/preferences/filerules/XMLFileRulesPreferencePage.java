/*******************************************************************************
 * Copyright (c) 2026 Red Hat Inc. and others.
 *
 * This program and the accompanying materials are made
 * available under the terms of the Eclipse Public License 2.0
 * which is available at https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 *
 * Contributors:
 *  Angelo ZERR (Red Hat Inc.) - initial implementation
 *******************************************************************************/
package org.eclipse.wildwebdeveloper.xml.internal.ui.preferences.filerules;

import org.eclipse.jface.preference.PreferencePage;
import org.eclipse.swt.SWT;
import org.eclipse.swt.layout.GridData;
import org.eclipse.swt.layout.GridLayout;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Control;
import org.eclipse.swt.widgets.Label;
import org.eclipse.swt.widgets.Link;
import org.eclipse.ui.IWorkbench;
import org.eclipse.ui.IWorkbenchPreferencePage;
import org.eclipse.ui.dialogs.PreferencesUtil;

/**
 * Parent preference page for file-specific rules (Colors, References, etc.).
 * This page serves as a container for sub-pages that configure rules based on file patterns.
 */
public class XMLFileRulesPreferencePage extends PreferencePage implements IWorkbenchPreferencePage {

	public XMLFileRulesPreferencePage() {
		super();
		noDefaultAndApplyButton();
	}

	@Override
	public void init(IWorkbench workbench) {
		// Nothing to initialize
	}

	@Override
	protected Control createContents(Composite parent) {
		Composite composite = new Composite(parent, SWT.NONE);
		composite.setLayout(new GridLayout(1, false));
		composite.setLayoutData(new GridData(SWT.FILL, SWT.FILL, true, true));

		Label description = new Label(composite, SWT.WRAP);
		description.setText("Configure file-specific rules for XML documents.\n\n" +
				"Define patterns that match specific XML files and configure behaviors:");
		description.setLayoutData(new GridData(SWT.FILL, SWT.TOP, true, false));

		// Colors link
		Link colorsLink = new Link(composite, SWT.NONE);
		colorsLink.setText("• <a>Colors</a> - Extract color values from XML files for color picker support");
		colorsLink.setLayoutData(new GridData(SWT.FILL, SWT.TOP, true, false));
		colorsLink.addSelectionListener(org.eclipse.swt.events.SelectionListener.widgetSelectedAdapter(e -> {
			PreferencesUtil.createPreferenceDialogOn(getShell(),
					org.eclipse.wildwebdeveloper.xml.internal.ui.preferences.filerules.colors.XMLColorsPreferencePage.PAGE_ID,
					null, null).open();
		}));

		// References link
		Link referencesLink = new Link(composite, SWT.NONE);
		referencesLink.setText("• <a>References</a> - Define reference relationships for navigation and rename refactoring");
		referencesLink.setLayoutData(new GridData(SWT.FILL, SWT.TOP, true, false));
		referencesLink.addSelectionListener(org.eclipse.swt.events.SelectionListener.widgetSelectedAdapter(e -> {
			PreferencesUtil.createPreferenceDialogOn(getShell(),
					org.eclipse.wildwebdeveloper.xml.internal.ui.preferences.filerules.references.XMLReferencesPreferencePage.PAGE_ID,
					null, null).open();
		}));

		return composite;
	}
}
