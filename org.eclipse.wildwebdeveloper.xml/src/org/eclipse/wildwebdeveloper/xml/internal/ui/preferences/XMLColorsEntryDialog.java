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
package org.eclipse.wildwebdeveloper.xml.internal.ui.preferences;

import static org.eclipse.swt.events.SelectionListener.widgetSelectedAdapter;

import java.util.ArrayList;
import java.util.List;

import org.eclipse.jface.dialogs.IDialogConstants;
import org.eclipse.jface.dialogs.IInputValidator;
import org.eclipse.jface.dialogs.InputDialog;
import org.eclipse.jface.dialogs.TitleAreaDialog;
import org.eclipse.jface.viewers.ArrayContentProvider;
import org.eclipse.jface.viewers.ColumnWeightData;
import org.eclipse.jface.viewers.IStructuredSelection;
import org.eclipse.jface.viewers.LabelProvider;
import org.eclipse.jface.viewers.TableLayout;
import org.eclipse.jface.viewers.TableViewer;
import org.eclipse.jface.viewers.TableViewerColumn;
import org.eclipse.jface.window.Window;
import org.eclipse.swt.SWT;
import org.eclipse.swt.layout.GridData;
import org.eclipse.swt.layout.GridLayout;
import org.eclipse.swt.widgets.Button;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Control;
import org.eclipse.swt.widgets.Group;
import org.eclipse.swt.widgets.Shell;
import org.eclipse.wildwebdeveloper.xml.internal.ui.Messages;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;

/**
 * Dialog to add or edit a single xml.colors entry (DocumentMatcher + XPath expressions).
 */
public class XMLColorsEntryDialog extends TitleAreaDialog {

	private final JsonObject initialEntry;
	private JsonObject result;

	private DocumentMatcherWidget matcherWidget;
	private TableViewer expressionsViewer;
	private final List<String> expressions = new ArrayList<>();

	private Button editButton;
	private Button removeButton;

	public XMLColorsEntryDialog(Shell parentShell, JsonObject entry) {
		super(parentShell);
		this.initialEntry = entry;
		setShellStyle(getShellStyle() | SWT.RESIZE);
	}

	@Override
	public void create() {
		super.create();
		String title = initialEntry == null
				? Messages.XMLColorsEntryDialog_title_add
				: Messages.XMLColorsEntryDialog_title_edit;
		setTitle(title);
		getShell().setText(title);
		validate();
	}

	@Override
	protected Control createDialogArea(Composite parent) {
		Composite area = (Composite) super.createDialogArea(parent);
		Composite container = new Composite(area, SWT.NONE);
		container.setLayoutData(new GridData(SWT.FILL, SWT.FILL, true, true));
		container.setLayout(new GridLayout(1, false));

		// Document Matcher group
		Group matcherGroup = new Group(container, SWT.NONE);
		matcherGroup.setText(Messages.XMLColorsEntryDialog_matcher_group);
		matcherGroup.setLayoutData(new GridData(SWT.FILL, SWT.TOP, true, false));
		matcherGroup.setLayout(new GridLayout(1, false));

		matcherWidget = new DocumentMatcherWidget(matcherGroup, SWT.NONE);
		matcherWidget.setLayoutData(new GridData(SWT.FILL, SWT.TOP, true, false));
		matcherWidget.getPatternText().addModifyListener(e -> validate());

		// XPath Expressions group
		Group expressionsGroup = new Group(container, SWT.NONE);
		expressionsGroup.setText(Messages.XMLColorsEntryDialog_expressions_group);
		expressionsGroup.setLayoutData(new GridData(SWT.FILL, SWT.FILL, true, true));
		expressionsGroup.setLayout(new GridLayout(2, false));

		expressionsViewer = new TableViewer(expressionsGroup,
				SWT.BORDER | SWT.FULL_SELECTION | SWT.H_SCROLL | SWT.V_SCROLL);
		expressionsViewer.getTable().setLayoutData(new GridData(SWT.FILL, SWT.FILL, true, true));
		expressionsViewer.getTable().setHeaderVisible(true);
		expressionsViewer.getTable().setLinesVisible(true);

		TableLayout tableLayout = new TableLayout();
		expressionsViewer.getTable().setLayout(tableLayout);

		TableViewerColumn xpathCol = new TableViewerColumn(expressionsViewer, SWT.NONE);
		xpathCol.getColumn().setText(Messages.XMLColorsEntryDialog_column_xpath);
		tableLayout.addColumnData(new ColumnWeightData(100, 200, true));

		expressionsViewer.setContentProvider(ArrayContentProvider.getInstance());
		expressionsViewer.setLabelProvider(new LabelProvider());
		expressionsViewer.setInput(expressions);

		expressionsViewer.addSelectionChangedListener(e -> updateButtons());
		expressionsViewer.addDoubleClickListener(e -> editExpression());

		// Buttons for expressions
		Composite btnComposite = new Composite(expressionsGroup, SWT.NONE);
		btnComposite.setLayout(new GridLayout(1, false));
		btnComposite.setLayoutData(new GridData(SWT.FILL, SWT.TOP, false, false));

		Button addButton = new Button(btnComposite, SWT.PUSH);
		addButton.setText(Messages.Add_button);
		addButton.setLayoutData(new GridData(SWT.FILL, SWT.CENTER, true, false));
		addButton.addSelectionListener(widgetSelectedAdapter(e -> addExpression()));

		editButton = new Button(btnComposite, SWT.PUSH);
		editButton.setText(Messages.XMLColorsEntryDialog_edit_button);
		editButton.setLayoutData(new GridData(SWT.FILL, SWT.CENTER, true, false));
		editButton.setEnabled(false);
		editButton.addSelectionListener(widgetSelectedAdapter(e -> editExpression()));

		removeButton = new Button(btnComposite, SWT.PUSH);
		removeButton.setText(Messages.Remove_button);
		removeButton.setLayoutData(new GridData(SWT.FILL, SWT.CENTER, true, false));
		removeButton.setEnabled(false);
		removeButton.addSelectionListener(widgetSelectedAdapter(e -> removeExpression()));

		// Load initial data
		if (initialEntry != null) {
			matcherWidget.loadFromJson(initialEntry);
			if (initialEntry.has("expressions")) {
				for (var el : initialEntry.getAsJsonArray("expressions")) {
					JsonObject expr = el.getAsJsonObject();
					if (expr.has("xpath")) {
						expressions.add(expr.get("xpath").getAsString());
					}
				}
				expressionsViewer.refresh();
			}
		}

		return area;
	}

	private void addExpression() {
		InputDialog dialog = new InputDialog(getShell(),
				Messages.XMLColorsEntryDialog_input_xpath_title,
				Messages.XMLColorsEntryDialog_input_xpath_message,
				"", xpathValidator());
		if (dialog.open() == Window.OK) {
			expressions.add(dialog.getValue().trim());
			expressionsViewer.refresh();
			validate();
		}
	}

	private void editExpression() {
		IStructuredSelection sel = expressionsViewer.getStructuredSelection();
		if (sel.isEmpty()) return;
		String current = (String) sel.getFirstElement();
		int idx = expressions.indexOf(current);
		InputDialog dialog = new InputDialog(getShell(),
				Messages.XMLColorsEntryDialog_input_xpath_title,
				Messages.XMLColorsEntryDialog_input_xpath_message,
				current, xpathValidator());
		if (dialog.open() == Window.OK) {
			expressions.set(idx, dialog.getValue().trim());
			expressionsViewer.refresh();
		}
	}

	private void removeExpression() {
		IStructuredSelection sel = expressionsViewer.getStructuredSelection();
		if (!sel.isEmpty()) {
			expressions.remove(sel.getFirstElement());
			expressionsViewer.refresh();
			validate();
		}
	}

	private IInputValidator xpathValidator() {
		return value -> (value == null || value.trim().isEmpty())
				? Messages.XMLColorsEntryDialog_error_expression_required : null;
	}

	private void updateButtons() {
		boolean hasSelection = !expressionsViewer.getStructuredSelection().isEmpty();
		editButton.setEnabled(hasSelection);
		removeButton.setEnabled(hasSelection);
	}

	private void validate() {
		String error = null;
		if (matcherWidget != null && matcherWidget.getPattern().isEmpty()) {
			error = Messages.XMLColorsEntryDialog_error_pattern_required;
		} else if (expressions.isEmpty()) {
			error = Messages.XMLColorsEntryDialog_error_expression_required;
		}
		setErrorMessage(error);
		Button ok = getButton(IDialogConstants.OK_ID);
		if (ok != null) {
			ok.setEnabled(error == null);
		}
	}

	@Override
	protected void okPressed() {
		result = new JsonObject();
		matcherWidget.saveToJson(result);
		JsonArray expArray = new JsonArray();
		for (String xpath : expressions) {
			JsonObject expr = new JsonObject();
			expr.addProperty("xpath", xpath);
			expArray.add(expr);
		}
		result.add("expressions", expArray);
		super.okPressed();
	}

	public JsonObject getResult() {
		return result;
	}
}
