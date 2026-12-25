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
package org.eclipse.wildwebdeveloper.xml.internal.ui.preferences.filerules.references;

import org.eclipse.swt.SWT;
import org.eclipse.swt.layout.GridData;
import org.eclipse.swt.layout.GridLayout;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Label;
import org.eclipse.swt.widgets.Text;
import org.eclipse.wildwebdeveloper.xml.internal.ui.preferences.filerules.DocumentMatcherWidget;

/**
 * Extended DocumentMatcherWidget for XMLReferences that adds a prefix field.
 */
public class XMLReferencesMatcherWidget extends DocumentMatcherWidget {

	private final Text prefixText;

	public XMLReferencesMatcherWidget(Composite parent, int style) {
		super(parent, style);
		
		// Add prefix field after pattern field
		// Get the pattern composite (first child)
		Composite patternComposite = (Composite) getChildren()[0];
		
		// Add prefix field to the same composite
		Label prefixLabel = new Label(patternComposite, SWT.NONE);
		prefixLabel.setText("Prefix:");
		prefixLabel.setLayoutData(new GridData(SWT.RIGHT, SWT.CENTER, false, false));

		prefixText = new Text(patternComposite, SWT.BORDER | SWT.SINGLE);
		prefixText.setLayoutData(new GridData(SWT.FILL, SWT.CENTER, true, false));
	}

	public String getPrefix() {
		String value = prefixText.getText().trim();
		return value.isEmpty() ? null : value;
	}

	public void setPrefix(String prefix) {
		prefixText.setText(prefix != null ? prefix : "");
	}
}
