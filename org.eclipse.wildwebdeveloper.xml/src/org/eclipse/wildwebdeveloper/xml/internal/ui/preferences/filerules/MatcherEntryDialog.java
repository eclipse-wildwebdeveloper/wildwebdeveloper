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

import org.eclipse.jface.dialogs.IDialogConstants;
import org.eclipse.jface.dialogs.TitleAreaDialog;
import org.eclipse.swt.SWT;
import org.eclipse.swt.layout.GridData;
import org.eclipse.swt.layout.GridLayout;
import org.eclipse.swt.widgets.Combo;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Control;
import org.eclipse.swt.widgets.Label;
import org.eclipse.swt.widgets.Shell;
import org.eclipse.swt.widgets.Text;

/**
 * Dialog for adding or editing a matcher entry (type + value).
 */
public class MatcherEntryDialog extends TitleAreaDialog {

	private final MatcherEntry initialEntry;
	private MatcherEntry result;

	private Combo typeCombo;
	private Text valueText;

	public MatcherEntryDialog(Shell parentShell, MatcherEntry entry) {
		super(parentShell);
		this.initialEntry = entry;
		setShellStyle(getShellStyle() | SWT.RESIZE);
	}

	@Override
	public void create() {
		super.create();
		String title = initialEntry == null ? "Add Matcher" : "Edit Matcher";
		setTitle(title);
		setMessage("Specify the matcher type and value (glob pattern)");
		getShell().setText(title);
		
		// Set focus to value field for new entries
		if (initialEntry == null && valueText != null) {
			valueText.setFocus();
		}
		
		validate();
	}

	@Override
	protected Control createDialogArea(Composite parent) {
		Composite area = (Composite) super.createDialogArea(parent);
		Composite container = new Composite(area, SWT.NONE);
		container.setLayoutData(new GridData(SWT.FILL, SWT.FILL, true, true));
		container.setLayout(new GridLayout(2, false));

		// Type combo
		Label typeLabel = new Label(container, SWT.NONE);
		typeLabel.setText("Type:");
		typeLabel.setLayoutData(new GridData(SWT.RIGHT, SWT.CENTER, false, false));

		typeCombo = new Combo(container, SWT.READ_ONLY | SWT.BORDER);
		typeCombo.setLayoutData(new GridData(SWT.FILL, SWT.CENTER, true, false));
		for (MatcherType type : MatcherType.values()) {
			typeCombo.add(type.getLabel());
		}
		typeCombo.addModifyListener(e -> validate());

		// Value text
		Label valueLabel = new Label(container, SWT.NONE);
		valueLabel.setText("Value:");
		valueLabel.setLayoutData(new GridData(SWT.RIGHT, SWT.CENTER, false, false));

		valueText = new Text(container, SWT.BORDER | SWT.SINGLE);
		valueText.setLayoutData(new GridData(SWT.FILL, SWT.CENTER, true, false));
		valueText.addModifyListener(e -> validate());

		// Load initial values
		if (initialEntry != null) {
			if (initialEntry.getType() != null) {
				typeCombo.select(initialEntry.getType().ordinal());
			}
			if (initialEntry.getValue() != null) {
				valueText.setText(initialEntry.getValue());
			}
		} else {
			// For new entries, select first type by default
			if (typeCombo.getItemCount() > 0) {
				typeCombo.select(0);
			}
		}

		return area;
	}

	private void validate() {
		String error = null;
		if (typeCombo != null && typeCombo.getSelectionIndex() == -1) {
			error = "Type is required";
		} else if (valueText != null && valueText.getText().trim().isEmpty()) {
			error = "Value is required";
		}
		setErrorMessage(error);
		if (getButton(IDialogConstants.OK_ID) != null) {
			getButton(IDialogConstants.OK_ID).setEnabled(error == null);
		}
	}

	@Override
	protected void okPressed() {
		result = new MatcherEntry();
		result.setType(MatcherType.values()[typeCombo.getSelectionIndex()]);
		result.setValue(valueText.getText().trim());
		super.okPressed();
	}

	public MatcherEntry getResult() {
		return result;
	}
}
