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
import org.eclipse.jface.dialogs.TitleAreaDialog;
import org.eclipse.jface.viewers.ArrayContentProvider;
import org.eclipse.jface.viewers.ColumnLabelProvider;
import org.eclipse.jface.viewers.ColumnWeightData;
import org.eclipse.jface.viewers.IStructuredSelection;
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
 * Dialog to add or edit a single xml.references entry (DocumentMatcher + reference expressions).
 */
public class XMLReferencesEntryDialog extends TitleAreaDialog {

	private final JsonObject initialEntry;
	private JsonObject result;

	private DocumentMatcherWidget matcherWidget;
	private TableViewer expressionsViewer;
	private final List<JsonObject> expressions = new ArrayList<>();

	private Button editButton;
	private Button removeButton;

	public XMLReferencesEntryDialog(Shell parentShell, JsonObject entry) {
		super(parentShell);
		this.initialEntry = entry;
		setShellStyle(getShellStyle() | SWT.RESIZE);
	}

	@Override
	public void create() {
		super.create();
		String title = initialEntry == null
				? Messages.XMLReferencesEntryDialog_title_add
				: Messages.XMLReferencesEntryDialog_title_edit;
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
		matcherGroup.setText(Messages.XMLReferencesEntryDialog_matcher_group);
		matcherGroup.setLayoutData(new GridData(SWT.FILL, SWT.TOP, true, false));
		matcherGroup.setLayout(new GridLayout(1, false));

		matcherWidget = new DocumentMatcherWidget(matcherGroup, SWT.NONE);
		matcherWidget.setLayoutData(new GridData(SWT.FILL, SWT.TOP, true, false));
		matcherWidget.getPatternText().addModifyListener(e -> validate());

		// Expressions group
		Group expressionsGroup = new Group(container, SWT.NONE);
		expressionsGroup.setText(Messages.XMLReferencesEntryDialog_expressions_group);
		expressionsGroup.setLayoutData(new GridData(SWT.FILL, SWT.FILL, true, true));
		expressionsGroup.setLayout(new GridLayout(2, false));

		expressionsViewer = new TableViewer(expressionsGroup,
				SWT.BORDER | SWT.FULL_SELECTION | SWT.H_SCROLL | SWT.V_SCROLL);
		expressionsViewer.getTable().setLayoutData(new GridData(SWT.FILL, SWT.FILL, true, true));
		expressionsViewer.getTable().setHeaderVisible(true);
		expressionsViewer.getTable().setLinesVisible(true);

		TableLayout tableLayout = new TableLayout();
		expressionsViewer.getTable().setLayout(tableLayout);

		TableViewerColumn fromCol = new TableViewerColumn(expressionsViewer, SWT.NONE);
		fromCol.getColumn().setText(Messages.XMLReferencesEntryDialog_column_from);
		tableLayout.addColumnData(new ColumnWeightData(30, 80, true));
		fromCol.setLabelProvider(new ColumnLabelProvider() {
			@Override
			public String getText(Object element) {
				JsonObject expr = (JsonObject) element;
				return expr.has("from") ? expr.get("from").getAsString() : ""; //$NON-NLS-1$ //$NON-NLS-2$
			}
		});

		TableViewerColumn toCol = new TableViewerColumn(expressionsViewer, SWT.NONE);
		toCol.getColumn().setText(Messages.XMLReferencesEntryDialog_column_to);
		tableLayout.addColumnData(new ColumnWeightData(30, 80, true));
		toCol.setLabelProvider(new ColumnLabelProvider() {
			@Override
			public String getText(Object element) {
				JsonObject expr = (JsonObject) element;
				return expr.has("to") ? expr.get("to").getAsString() : ""; //$NON-NLS-1$ //$NON-NLS-2$
			}
		});

		TableViewerColumn prefixCol = new TableViewerColumn(expressionsViewer, SWT.NONE);
		prefixCol.getColumn().setText(Messages.XMLReferencesEntryDialog_column_prefix);
		tableLayout.addColumnData(new ColumnWeightData(20, 60, true));
		prefixCol.setLabelProvider(new ColumnLabelProvider() {
			@Override
			public String getText(Object element) {
				JsonObject expr = (JsonObject) element;
				return expr.has("prefix") ? expr.get("prefix").getAsString() : ""; //$NON-NLS-1$ //$NON-NLS-2$
			}
		});

		TableViewerColumn multipleCol = new TableViewerColumn(expressionsViewer, SWT.NONE);
		multipleCol.getColumn().setText(Messages.XMLReferencesEntryDialog_column_multiple);
		tableLayout.addColumnData(new ColumnWeightData(20, 60, true));
		multipleCol.setLabelProvider(new ColumnLabelProvider() {
			@Override
			public String getText(Object element) {
				JsonObject expr = (JsonObject) element;
				return (expr.has("multiple") && expr.get("multiple").getAsBoolean()) ? "true" : "false"; //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$ //$NON-NLS-4$
			}
		});

		expressionsViewer.setContentProvider(ArrayContentProvider.getInstance());
		expressionsViewer.setInput(expressions);
		expressionsViewer.addSelectionChangedListener(e -> updateButtons());
		expressionsViewer.addDoubleClickListener(e -> editExpression());

		// Buttons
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
			if (initialEntry.has("expressions")) { //$NON-NLS-1$
				for (var el : initialEntry.getAsJsonArray("expressions")) { //$NON-NLS-1$
					expressions.add(el.getAsJsonObject());
				}
				expressionsViewer.refresh();
			}
		}

		return area;
	}

	private void addExpression() {
		XMLReferenceExpressionDialog dialog = new XMLReferenceExpressionDialog(getShell(), null);
		if (dialog.open() == Window.OK) {
			expressions.add(dialog.getResult());
			expressionsViewer.refresh();
			validate();
		}
	}

	private void editExpression() {
		IStructuredSelection sel = expressionsViewer.getStructuredSelection();
		if (sel.isEmpty()) return;
		JsonObject current = (JsonObject) sel.getFirstElement();
		int idx = expressions.indexOf(current);
		XMLReferenceExpressionDialog dialog = new XMLReferenceExpressionDialog(getShell(), current);
		if (dialog.open() == Window.OK) {
			expressions.set(idx, dialog.getResult());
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

	private void updateButtons() {
		boolean hasSelection = !expressionsViewer.getStructuredSelection().isEmpty();
		editButton.setEnabled(hasSelection);
		removeButton.setEnabled(hasSelection);
	}

	private void validate() {
		String error = null;
		if (matcherWidget != null && matcherWidget.getPattern().isEmpty()) {
			error = Messages.XMLReferencesEntryDialog_error_pattern_required;
		} else if (expressions.isEmpty()) {
			error = Messages.XMLReferencesEntryDialog_error_expression_required;
		}
		setErrorMessage(error);
		Button ok = getButton(IDialogConstants.OK_ID);
		if (ok != null) ok.setEnabled(error == null);
	}

	@Override
	protected void okPressed() {
		result = new JsonObject();
		matcherWidget.saveToJson(result);
		JsonArray expArray = new JsonArray();
		expressions.forEach(expArray::add);
		result.add("expressions", expArray); //$NON-NLS-1$
		super.okPressed();
	}

	public JsonObject getResult() {
		return result;
	}
}
