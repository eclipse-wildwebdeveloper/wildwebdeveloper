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

import org.eclipse.jface.dialogs.IDialogConstants;
import org.eclipse.jface.dialogs.TitleAreaDialog;
import org.eclipse.swt.SWT;
import org.eclipse.swt.layout.GridData;
import org.eclipse.swt.layout.GridLayout;
import org.eclipse.swt.widgets.Button;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Control;
import org.eclipse.swt.widgets.Label;
import org.eclipse.swt.widgets.Shell;
import org.eclipse.swt.widgets.Text;
import org.eclipse.wildwebdeveloper.xml.internal.ui.Messages;
import org.eclipse.wildwebdeveloper.xml.internal.ui.preferences.filerules.references.XMLReferencesEntry.XMLReferenceExpression;

/**
 * Dialog to add or edit a single xml.references expression ({from, to, prefix,
 * multiple}).
 */
public class XMLReferenceExpressionDialog extends TitleAreaDialog {

	private final XMLReferenceExpression initialExpression;
	private XMLReferenceExpression result;

	private Text fromText;
	private Text toText;
	private Text prefixText;
	private Button multipleCheck;

	public XMLReferenceExpressionDialog(Shell parentShell, XMLReferenceExpression expression) {
		super(parentShell);
		this.initialExpression = expression;
		setShellStyle(getShellStyle() | SWT.RESIZE);
	}

	@Override
	public void create() {
		super.create();
		String title = initialExpression == null //
				? Messages.XMLReferencesEntryDialog_edit_expression_title_add //
				: Messages.XMLReferencesEntryDialog_edit_expression_title;
		setTitle(title);
		getShell().setText(title);
		validate();
	}

	@Override
	protected Control createDialogArea(Composite parent) {
		Composite area = (Composite) super.createDialogArea(parent);
		Composite container = new Composite(area, SWT.NONE);
		container.setLayoutData(new GridData(SWT.FILL, SWT.FILL, true, true));
		container.setLayout(new GridLayout(2, false));

		createLabel(container, Messages.XMLReferencesEntryDialog_edit_expression_from);
		fromText = createText(container);
		fromText.addModifyListener(e -> validate());

		createLabel(container, Messages.XMLReferencesEntryDialog_edit_expression_to);
		toText = createText(container);
		toText.addModifyListener(e -> validate());

		createLabel(container, Messages.XMLReferencesEntryDialog_edit_expression_prefix);
		prefixText = createText(container);

		new Label(container, SWT.NONE); // spacer
		multipleCheck = new Button(container, SWT.CHECK);
		multipleCheck.setText(Messages.XMLReferencesEntryDialog_edit_expression_multiple);

		if (initialExpression != null) {
			fromText.setText(initialExpression.getFrom() != null ? initialExpression.getFrom() : "");
			toText.setText(initialExpression.getTo() != null ? initialExpression.getTo() : "");
			prefixText.setText(initialExpression.getPrefix() != null ? initialExpression.getPrefix() : "");
			multipleCheck.setSelection(initialExpression.getMultiple() != null && initialExpression.getMultiple());
		}

		return area;
	}

	private static Label createLabel(Composite parent, String text) {
		Label label = new Label(parent, SWT.NONE);
		label.setText(text);
		label.setLayoutData(new GridData(SWT.RIGHT, SWT.CENTER, false, false));
		return label;
	}

	private static Text createText(Composite parent) {
		Text text = new Text(parent, SWT.BORDER | SWT.SINGLE);
		text.setLayoutData(new GridData(SWT.FILL, SWT.CENTER, true, false));
		return text;
	}

	private void validate() {
		String error = null;
		if (fromText.getText().trim().isEmpty()) {
			error = Messages.XMLReferencesEntryDialog_error_from_required;
		} else if (toText.getText().trim().isEmpty()) {
			error = Messages.XMLReferencesEntryDialog_error_to_required;
		}
		setErrorMessage(error);
		Button ok = getButton(IDialogConstants.OK_ID);
		if (ok != null)
			ok.setEnabled(error == null);
	}

	@Override
	protected void okPressed() {
		result = new XMLReferenceExpression();
		result.setFrom(fromText.getText().trim());
		result.setTo(toText.getText().trim());
		String prefix = prefixText.getText().trim();
		if (!prefix.isEmpty()) {
			result.setPrefix(prefix);
		}
		if (multipleCheck.getSelection()) {
			result.setMultiple(true);
		}
		super.okPressed();
	}

	public XMLReferenceExpression getResult() {
		return result;
	}
}
